package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.*
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "AiCoachViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiChatBubble(
    val id: Long,
    val isUser: Boolean,
    val text: String
)

sealed interface AiCoachStatus {
    data object Idle : AiCoachStatus
    data object Loading : AiCoachStatus
    data class Streaming(val partialText: String) : AiCoachStatus
    data class Error(val message: String, val lastPrompt: String) : AiCoachStatus
}

data class AiCoachUiState(
    val messages: List<AiChatBubble> = emptyList(),
    val status: AiCoachStatus = AiCoachStatus.Idle
)

class AiCoachViewModel : ViewModel() {

    private val coachSystemInstruction: Content = content {
        text(
            """
            Sen "Full Cezalı 101" oyununun uzman Türkçe yapay zeka strateji ve kural koçusun.
            Yalnızca Full Cezalı 101 kurallarına (Tekli ve Eşli modlar) göre yanıt ver:
            - Her maç 7 el sürer, hamle süresi 60 saniyedir.
            - Katlamalı masada açılış eşiği 101 -> 102 ve 5 çift -> 6 çift olarak yükselir; eşli oyunda takım arkadaşı aynı eşikte açabilir, rakip takım bir üst eşikte açmalıdır.
            - 153+ seri veya 7+ çift açılışında açana ceza yazılmaz; teklide diğer 3 oyuncuya, eşlide karşı takıma +101 özel ceza yazılır.
            - Hatalı seri veya hatalı çift açılışı reddedilir ve açmaya çalışan oyuncuya +101 ceza uygulanır.
            - Gerçek parayla bahis veya kumar tavsiyesi kesinlikle verme; oyun tamamen ücretsiz strateji oyunudur.
            Yanıtların kısa, net, maddeli ve doğrudan oyunda uygulanabilir olsun.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = coachSystemInstruction
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency responsive.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val _uiState = MutableStateFlow(AiCoachUiState())
    val uiState: StateFlow<AiCoachUiState> = _uiState.asStateFlow()

    private val conversationHistory = mutableListOf<Content>()
    private var nextMessageId = 1L

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun sendQuestion(userPrompt: String) {
        val trimmed = userPrompt.trim()
        if (trimmed.isEmpty()) return
        if (_uiState.value.status is AiCoachStatus.Loading || _uiState.value.status is AiCoachStatus.Streaming) {
            return
        }

        val userBubble = AiChatBubble(id = nextMessageId++, isUser = true, text = trimmed)
        _uiState.update { state ->
            state.copy(
                messages = state.messages + userBubble,
                status = AiCoachStatus.Loading
            )
        }
        streamPrompt(displayPrompt = trimmed, modelPrompt = trimmed)
    }

    fun analyzeActiveTable(tableState: TableState) {
        if (_uiState.value.status is AiCoachStatus.Loading || _uiState.value.status is AiCoachStatus.Streaming) {
            return
        }

        val human = tableState.seats[SeatPosition.BOTTOM] ?: return
        val reqSeries = FullCezaliEngine.requiredSeriesThreshold(tableState, SeatPosition.BOTTOM)
        val reqPairs = FullCezaliEngine.requiredPairsThreshold(tableState, SeatPosition.BOTTOM)
        val isYardimli = tableState.config.assistMode == AssistMode.YARDIMLI

        val displayLabel = if (isYardimli) {
            "Aktif masadaki elimi analiz et (El ${tableState.currentHand}/${tableState.config.totalHands})"
        } else {
            "Yardımsız masada mevcut tur stratejisi öner (El ${tableState.currentHand}/${tableState.config.totalHands})"
        }

        val promptBuilder = StringBuilder().apply {
            appendLine("Full Cezalı 101 aktif masa özeti:")
            appendLine("- Mod: ${tableState.config.mode.label}, ${tableState.config.foldingRule.shortLabel}, ${tableState.config.assistMode.shortLabel}")
            appendLine("- El: ${tableState.currentHand}/${tableState.config.totalHands}, Destede kalan taş: ${tableState.deck.size}")
            appendLine("- Gerekli seri eşiği: $reqSeries puan, Gerekli çift eşiği: $reqPairs çift")
            appendLine("- Okey taşı: ${tableState.okeyColor.label} ${tableState.okeyNumber}")
            appendLine("- Oyuncu açtı mı: ${if (human.hasOpened) "Evet (${human.openingStyle.name})" else "Henüz açmadı"}")
            if (isYardimli) {
                val tilesSummary = human.hand.joinToString(", ") { tile ->
                    if (tile.isFakeOkey) "Sahte Okey"
                    else "${tile.color.label} ${tile.number}"
                }
                appendLine("- Oyuncunun elindeki taşlar (${human.hand.size} adet): $tilesSummary")
                appendLine("Bu el için en mantıklı seri/çift stratejisini, hangi taşları tutmanın güvenli olduğunu ve 101 ceza riskinden nasıl kaçınılacağını kısa maddelerle özetle.")
            } else {
                appendLine("- NOT: Bu masa YARDIMSIZ moddadır; otomatik taş toplama yapma, yalnızca el/eşik durumuna göre genel taktik ve risk yönetimi tavsiyesi ver.")
            }
        }

        val userBubble = AiChatBubble(id = nextMessageId++, isUser = true, text = displayLabel)
        _uiState.update { state ->
            state.copy(
                messages = state.messages + userBubble,
                status = AiCoachStatus.Loading
            )
        }
        streamPrompt(displayPrompt = displayLabel, modelPrompt = promptBuilder.toString())
    }

    fun retryLastError() {
        val currentStatus = _uiState.value.status
        if (currentStatus is AiCoachStatus.Error) {
            _uiState.update { it.copy(status = AiCoachStatus.Loading) }
            streamPrompt(displayPrompt = currentStatus.lastPrompt, modelPrompt = currentStatus.lastPrompt)
        }
    }

    fun clearConversation() {
        conversationHistory.clear()
        _uiState.value = AiCoachUiState()
    }

    private fun streamPrompt(displayPrompt: String, modelPrompt: String) {
        viewModelScope.launch {
            try {
                val replyText = runWithFallback { model ->
                    _uiState.update { it.copy(status = AiCoachStatus.Loading) }
                    val chat = model.startChat(history = conversationHistory.toList())
                    val accumulatedText = StringBuilder()
                    chat.sendMessageStream(modelPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulatedText.append(delta)
                            _uiState.update {
                                it.copy(status = AiCoachStatus.Streaming(accumulatedText.toString()))
                            }
                        }
                    }
                    accumulatedText.toString()
                }

                if (replyText.isNotBlank()) {
                    conversationHistory.add(content("user") { text(modelPrompt) })
                    conversationHistory.add(content("model") { text(replyText) })
                    val modelBubble = AiChatBubble(id = nextMessageId++, isUser = false, text = replyText)
                    _uiState.update { state ->
                        state.copy(
                            messages = state.messages + modelBubble,
                            status = AiCoachStatus.Idle
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            status = AiCoachStatus.Error(
                                message = "Yapay zeka boş yanıt döndürdü. Lütfen tekrar deneyin.",
                                lastPrompt = displayPrompt
                            )
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Coach streaming timed out after fallback attempt", e)
                _uiState.update {
                    it.copy(
                        status = AiCoachStatus.Error(
                            message = "Yanıt süresi doldu. İnternet bağlantınızı kontrol edip tekrar deneyin.",
                            lastPrompt = displayPrompt
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Coach generation failed", e)
                _uiState.update {
                    it.copy(
                        status = AiCoachStatus.Error(
                            message = e.localizedMessage ?: "Yapay zeka yanıtı alınamadı.",
                            lastPrompt = displayPrompt
                        )
                    )
                }
            }
        }
    }

}
