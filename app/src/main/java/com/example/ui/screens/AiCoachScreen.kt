package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiChatBubble
import com.example.ai.AiCoachStatus
import com.example.ai.AiCoachUiState
import com.example.engine.AssistMode
import com.example.engine.TableState
import com.example.ui.components.GoldBorderCard
import com.example.ui.theme.*

@Composable
fun AiCoachScreen(
    coachState: AiCoachUiState,
    activeTable: TableState?,
    onBack: () -> Unit,
    onReturnToTable: () -> Unit,
    onSendQuestion: (String) -> Unit,
    onAnalyzeActiveTable: (TableState) -> Unit,
    onRetry: () -> Unit,
    onClearChat: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isBusy = coachState.status is AiCoachStatus.Loading || coachState.status is AiCoachStatus.Streaming

    LaunchedEffect(coachState.messages.size, coachState.status) {
        val targetIndex = coachState.messages.size + if (coachState.status is AiCoachStatus.Streaming) 1 else 0
        if (targetIndex > 0) {
            listState.animateScrollToItem((targetIndex - 1).coerceAtLeast(0))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .widthIn(max = 720.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("ai_coach_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Geri",
                        tint = BrightGold
                    )
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = BrightGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "AI STRATEJİ KOÇU",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrightGold
                        )
                    }
                    Text(
                        text = "Full Cezalı 101 kural ve taktik asistanı",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSand
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (activeTable != null) {
                    FilledTonalButton(
                        onClick = onReturnToTable,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = DeepGold.copy(alpha = 0.35f),
                            contentColor = BrightGold
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ai_coach_return_table_button")
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Masaya Dön", style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (coachState.messages.isNotEmpty()) {
                    IconButton(
                        onClick = onClearChat,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("ai_coach_clear_button")
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Sohbeti Temizle",
                            tint = MutedSand
                        )
                    }
                }
            }
        }

        // Quick Action Prompts (including Active Table Hand Analysis!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (activeTable != null) {
                val analyzeLabel = if (activeTable.config.assistMode == AssistMode.YARDIMLI) {
                    "Elimdeki Taşları Analiz Et"
                } else {
                    "Tur Stratejisi Öner"
                }
                Button(
                    onClick = { onAnalyzeActiveTable(activeTable) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalGold,
                        contentColor = ObsidianBlack
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ai_coach_analyze_table_button")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(analyzeLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }

            val quickPrompts = listOf(
                "153 ve 7 çift cezası nasıl işler?",
                "Katlamalı masada ne zaman çift gitmeliyim?",
                "Eşli 101'de takım arkadaşımla nasıl oynamalıyım?",
                "Hatalı açılış +101 cezasından nasıl kaçınırım?"
            )
            quickPrompts.forEachIndexed { idx, prompt ->
                OutlinedButton(
                    onClick = { onSendQuestion(prompt) },
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, WarmGoldMuted),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ai_quick_prompt_$idx")
                ) {
                    Text(prompt, style = MaterialTheme.typography.labelSmall, color = ChampagneWhite)
                }
            }
        }

        // Conversation Feed
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (coachState.messages.isEmpty() && coachState.status is AiCoachStatus.Idle) {
                GoldBorderCard(
                    modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
                    containerColor = ObsidianSurface
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = BrightGold,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "Full Cezalı 101 Strateji Koçu Hazır",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrightGold
                        )
                        Text(
                            text = "Katlamalı açılış eşikleri, 153 ve 7 çift özel cezaları, işlek taş kararları veya aktif masanızdaki el stratejisi hakkında istediğiniz soruyu sorabilirsiniz.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSand
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(coachState.messages, key = { it.id }) { bubble ->
                        CoachBubbleRow(bubble = bubble)
                    }

                    when (val status = coachState.status) {
                        AiCoachStatus.Loading -> {
                            item(key = "loading_indicator") {
                                Surface(
                                    color = ObsidianCard,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, WarmGoldMuted)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = BrightGold,
                                            strokeWidth = 2.dp
                                        )
                                        Text(
                                            text = "Strateji hesaplanıyor...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = BrightGold
                                        )
                                    }
                                }
                            }
                        }

                        is AiCoachStatus.Streaming -> {
                            item(key = "streaming_bubble") {
                                CoachBubbleRow(
                                    bubble = AiChatBubble(
                                        id = -1L,
                                        isUser = false,
                                        text = status.partialText
                                    ),
                                    isStreaming = true
                                )
                            }
                        }

                        is AiCoachStatus.Error -> {
                            item(key = "error_card") {
                                Surface(
                                    color = PenaltyCrimson.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, PenaltyCrimson),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = status.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ChampagneWhite,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Button(
                                            onClick = onRetry,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PenaltyCrimson,
                                                contentColor = ChampagneWhite
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("ai_coach_retry_button")
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Tekrar")
                                        }
                                    }
                                }
                            }
                        }

                        AiCoachStatus.Idle -> Unit
                    }
                }
            }
        }

        // Input Composer Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("101 stratejisi veya kural sor...", color = MutedSand) },
                singleLine = false,
                maxLines = 3,
                enabled = !isBusy,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrightGold,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedTextColor = ChampagneWhite,
                    unfocusedTextColor = ChampagneWhite,
                    focusedContainerColor = ObsidianCard,
                    unfocusedContainerColor = ObsidianCard
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_coach_input")
            )

            FilledIconButton(
                onClick = {
                    val prompt = inputText.trim()
                    if (prompt.isNotEmpty()) {
                        inputText = ""
                        onSendQuestion(prompt)
                    }
                },
                enabled = !isBusy && inputText.isNotBlank(),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = RoyalGold,
                    contentColor = ObsidianBlack,
                    disabledContainerColor = ObsidianElevated,
                    disabledContentColor = MutedSand
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("ai_coach_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Soruyu Gönder")
            }
        }
    }
}

@Composable
private fun CoachBubbleRow(
    bubble: AiChatBubble,
    isStreaming: Boolean = false
) {
    val alignment = if (bubble.isUser) Alignment.End else Alignment.Start
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Surface(
            color = if (bubble.isUser) DeepGold.copy(alpha = 0.28f) else ObsidianCard,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (bubble.isUser) BrightGold.copy(alpha = 0.7f) else WarmGoldMuted.copy(alpha = 0.65f)
            ),
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (bubble.isUser) "Sen" else if (isStreaming) "AI Koç yazıyor..." else "AI Strateji Koçu",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (bubble.isUser) BrightGold else RoyalGold
                )
                Text(
                    text = bubble.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ChampagneWhite
                )
            }
        }
    }
}
