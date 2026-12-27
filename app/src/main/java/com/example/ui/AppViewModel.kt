package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.engine.*
import com.example.ui.theme.TableThemeId
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppDestination {
    LOBBY,
    TABLE,
    CHAMPIONSHIP,
    SOCIAL_CHAT,
    PROFILE,
    ADMIN_PANEL,
    PRIVACY_POLICY,
    AI_COACH
}

data class GameUiState(
    val destination: AppDestination = AppDestination.LOBBY,
    val previousDestination: AppDestination = AppDestination.LOBBY,
    val lobbyConfig: GameConfig = GameConfig(),
    val tableState: TableState? = null,
    val selectedTileIds: List<Int> = emptyList(),
    val stagedGroups: List<List<Int>> = emptyList(),
    val snackbarMessage: String? = null,
    val showWalkingCatAnimation: Boolean = false,
    val walkingCatSender: String = ""
)

class AppViewModel(private val repository: FullCezaliRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    val profile: StateFlow<PlayerProfileEntity> = repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerProfileEntity())

    val ledger: StateFlow<List<TokenLedgerEntity>> = repository.ledgerFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gifts: StateFlow<List<GiftRecordEntity>> = repository.giftsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tableChat: StateFlow<List<ChatMessageEntity>> = repository.observeChat("table_chat")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val personalChat: StateFlow<List<ChatMessageEntity>> = repository.observeChat("personal_chat")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reports: StateFlow<List<ModerationReportEntity>> = repository.reportsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appeals: StateFlow<List<BanAppealEntity>> = repository.appealsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminInbox: StateFlow<List<AdminInboxMessageEntity>> = repository.adminInboxFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLog: StateFlow<List<AdminAuditLogEntity>> = repository.auditLogFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val assistantAdmins: StateFlow<List<AssistantAdminEntity>> = repository.assistantAdminsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val matchHistory: StateFlow<List<MatchHistoryEntity>> = repository.matchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var turnLoopJob: Job? = null
    private var matchStartMillis: Long = 0L

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    fun navigateTo(dest: AppDestination) {
        _uiState.update { state ->
            state.copy(
                previousDestination = if (state.destination != dest) state.destination else state.previousDestination,
                destination = dest
            )
        }
    }

    fun navigateBack(): Boolean {
        val current = _uiState.value.destination
        return when (current) {
            AppDestination.LOBBY -> false
            AppDestination.SOCIAL_CHAT, AppDestination.AI_COACH -> {
                val prev = _uiState.value.previousDestination
                val target = if (prev == AppDestination.TABLE && _uiState.value.tableState != null) {
                    AppDestination.TABLE
                } else {
                    AppDestination.LOBBY
                }
                _uiState.update { it.copy(destination = target) }
                true
            }
            AppDestination.TABLE -> {
                _uiState.update { it.copy(destination = AppDestination.LOBBY) }
                true
            }
            else -> {
                _uiState.update { it.copy(destination = AppDestination.LOBBY) }
                true
            }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    // --- Lobby Config ---

    fun updateLobbyMode(mode: GameMode) {
        _uiState.update { it.copy(lobbyConfig = it.lobbyConfig.copy(mode = mode)) }
    }

    fun updateLobbyFolding(folding: FoldingRule) {
        _uiState.update { it.copy(lobbyConfig = it.lobbyConfig.copy(foldingRule = folding)) }
    }

    fun updateLobbyAssist(assist: AssistMode) {
        _uiState.update { it.copy(lobbyConfig = it.lobbyConfig.copy(assistMode = assist)) }
    }

    fun updateLobbyEntryFee(fee: Int) {
        val clamped = fee.coerceIn(5_000, 50_000)
        _uiState.update { it.copy(lobbyConfig = it.lobbyConfig.copy(entryFee = clamped)) }
    }

    fun startLocalTable() {
        val config = _uiState.value.lobbyConfig
        val playerName = profile.value.displayName
        viewModelScope.launch {
            val feeRes = repository.deductEntryFee(config.entryFee)
            if (feeRes.isFailure) {
                showMessage(feeRes.exceptionOrNull()?.message ?: "Masaya girilemedi.")
                return@launch
            }
            matchStartMillis = System.currentTimeMillis()
            val table = FullCezaliEngine.startNewMatch(config, playerName)
            _uiState.update {
                it.copy(
                    tableState = table,
                    selectedTileIds = emptyList(),
                    stagedGroups = emptyList(),
                    destination = AppDestination.TABLE
                )
            }
            startTurnOrchestrator()
        }
    }

    fun resumeActiveTable() {
        if (_uiState.value.tableState != null) {
            navigateTo(AppDestination.TABLE)
        }
    }

    fun leaveTableToLobby() {
        turnLoopJob?.cancel()
        _uiState.update {
            it.copy(
                tableState = null,
                selectedTileIds = emptyList(),
                stagedGroups = emptyList(),
                destination = AppDestination.LOBBY
            )
        }
    }

    // --- Table Interactions ---

    private fun startTurnOrchestrator() {
        turnLoopJob?.cancel()
        turnLoopJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val state = _uiState.value.tableState ?: break
                if (state.turnPhase == TurnPhase.ROUND_OVER || state.turnPhase == TurnPhase.MATCH_OVER) {
                    continue
                }
                val active = state.seats[state.activeSeat] ?: continue
                if (!active.isHumanSeat || active.isTemporaryAutoControl) {
                    // Brief natural pacing for temporary computer seats
                    delay(450L)
                    val latest = _uiState.value.tableState ?: break
                    if (latest.activeSeat != active.seat) continue
                    val next = AutoPlayController.executeFullTurn(latest, active.seat)
                    applyNewTableState(next)
                } else {
                    // Human 60-second countdown
                    val remaining = state.turnSecondsRemaining - 1
                    if (remaining <= 0) {
                        // Timer expired: temporary computer takeover protects hand & completes move
                        val markedSeats = state.seats.toMutableMap()
                        markedSeats[SeatPosition.BOTTOM] = active.copy(isTemporaryAutoControl = true)
                        val takenOver = state.copy(seats = markedSeats)
                        val played = AutoPlayController.executeFullTurn(takenOver, SeatPosition.BOTTOM)
                        applyNewTableState(played)
                        showMessage("60 saniye doldu — geçici bilgisayar kontrolü hamlenizi tamamladı. Tekrar kontrolü devralabilirsiniz.")
                    } else {
                        _uiState.update { current ->
                            current.copy(tableState = current.tableState?.copy(turnSecondsRemaining = remaining))
                        }
                    }
                }
            }
        }
    }

    private fun applyNewTableState(next: TableState) {
        val prevPhase = _uiState.value.tableState?.turnPhase
        _uiState.update {
            it.copy(
                tableState = next,
                selectedTileIds = emptyList(),
                stagedGroups = emptyList()
            )
        }
        if (prevPhase != TurnPhase.MATCH_OVER && next.turnPhase == TurnPhase.MATCH_OVER) {
            val elapsed = ((System.currentTimeMillis() - matchStartMillis) / 1000L).coerceAtLeast(10L)
            val humanScore = next.seats[SeatPosition.BOTTOM]?.totalMatchPenalty ?: 0
            viewModelScope.launch {
                repository.recordMatchCompleted(
                    config = next.config,
                    finalPenaltyScore = humanScore,
                    won = next.humanWonMatch,
                    durationSeconds = elapsed
                )
            }
        }
    }

    fun reclaimHumanControl() {
        val state = _uiState.value.tableState ?: return
        val human = state.seats[SeatPosition.BOTTOM] ?: return
        val updated = state.seats.toMutableMap()
        updated[SeatPosition.BOTTOM] = human.copy(isTemporaryAutoControl = false)
        _uiState.update { it.copy(tableState = state.copy(seats = updated)) }
        showMessage("Kontrol tekrar size verildi.")
    }

    fun toggleTemporaryAutoControl() {
        val state = _uiState.value.tableState ?: return
        val human = state.seats[SeatPosition.BOTTOM] ?: return
        val newMode = !human.isTemporaryAutoControl
        val updated = state.seats.toMutableMap()
        updated[SeatPosition.BOTTOM] = human.copy(isTemporaryAutoControl = newMode)
        _uiState.update { it.copy(tableState = state.copy(seats = updated)) }
        showMessage(
            if (newMode) "Geçici bilgisayar kontrolü açıldı (bağlantı kopması simülasyonu)."
            else "Kontrol tekrar size verildi."
        )
    }

    fun drawFromDeck() {
        val state = _uiState.value.tableState ?: return
        if (state.activeSeat != SeatPosition.BOTTOM || state.turnPhase != TurnPhase.DRAW) return
        reclaimIfNeededAndRun { s -> FullCezaliEngine.drawFromDeck(s, SeatPosition.BOTTOM) }
    }

    fun drawFromDiscard() {
        val state = _uiState.value.tableState ?: return
        if (state.activeSeat != SeatPosition.BOTTOM || state.turnPhase != TurnPhase.DRAW) return
        reclaimIfNeededAndRun { s -> FullCezaliEngine.drawFromDiscard(s, SeatPosition.BOTTOM) }
    }

    fun toggleTileSelection(tileId: Int) {
        _uiState.update { state ->
            val next = if (tileId in state.selectedTileIds) {
                state.selectedTileIds - tileId
            } else {
                state.selectedTileIds + tileId
            }
            state.copy(selectedTileIds = next)
        }
    }

    fun addSelectedAsStagedGroup() {
        val current = _uiState.value
        val selected = current.selectedTileIds
        if (selected.size < 2) {
            showMessage("Grup eklemek için en az 2 (çift) veya 3 (seri/per) taş seçin.")
            return
        }
        val alreadyStaged = current.stagedGroups.flatten().toSet()
        val fresh = selected.filterNot { it in alreadyStaged }
        if (fresh.isEmpty()) return
        _uiState.update {
            it.copy(
                stagedGroups = it.stagedGroups + listOf(fresh),
                selectedTileIds = emptyList()
            )
        }
    }

    fun clearStagedGroups() {
        _uiState.update { it.copy(stagedGroups = emptyList(), selectedTileIds = emptyList()) }
    }

    fun sortHumanHandByColor() {
        val state = _uiState.value.tableState ?: return
        val human = state.seats[SeatPosition.BOTTOM] ?: return
        val sorted = FullCezaliEngine.sortHandDefault(human.hand, state.okeyNumber, state.okeyColor)
        val seats = state.seats.toMutableMap()
        seats[SeatPosition.BOTTOM] = human.copy(hand = sorted)
        _uiState.update { it.copy(tableState = state.copy(seats = seats)) }
    }

    fun sortHumanHandByNumber() {
        val state = _uiState.value.tableState ?: return
        val human = state.seats[SeatPosition.BOTTOM] ?: return
        val sorted = human.hand.sortedWith(
            compareBy<Tile>(
                { it.isWildOkey(state.okeyNumber, state.okeyColor) },
                { it.effectiveNumber(state.okeyNumber) },
                { it.effectiveColor(state.okeyColor).ordinal },
                { it.id }
            )
        )
        val seats = state.seats.toMutableMap()
        seats[SeatPosition.BOTTOM] = human.copy(hand = sorted)
        _uiState.update { it.copy(tableState = state.copy(seats = seats)) }
    }

    fun reorderHumanTile(fromIndex: Int, toIndex: Int) {
        val state = _uiState.value.tableState ?: return
        val human = state.seats[SeatPosition.BOTTOM] ?: return
        if (fromIndex !in human.hand.indices || toIndex !in human.hand.indices || fromIndex == toIndex) return
        val mutable = human.hand.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        val seats = state.seats.toMutableMap()
        seats[SeatPosition.BOTTOM] = human.copy(hand = mutable)
        _uiState.update { it.copy(tableState = state.copy(seats = seats)) }
    }

    fun attemptOpen(asPairs: Boolean) {
        val current = _uiState.value
        val state = current.tableState ?: return
        if (state.activeSeat != SeatPosition.BOTTOM || state.turnPhase != TurnPhase.PLAY_OR_DISCARD) {
            showMessage("Açılış yapabilmek için sıranızın gelmiş ve taş çekmiş olmanız gerekir.")
            return
        }
        val human = state.seats[SeatPosition.BOTTOM] ?: return
        val handById = human.hand.associateBy { it.id }
        val rawGroupIds = buildList {
            addAll(current.stagedGroups)
            if (current.selectedTileIds.isNotEmpty()) {
                val used = current.stagedGroups.flatten().toSet()
                val extra = current.selectedTileIds.filterNot { it in used }
                if (extra.isNotEmpty()) add(extra)
            }
        }
        val groups = rawGroupIds.map { ids -> ids.mapNotNull { handById[it] } }.filter { it.isNotEmpty() }
        reclaimIfNeededAndRun { s ->
            FullCezaliEngine.attemptOpenMelds(
                state = s,
                seat = SeatPosition.BOTTOM,
                proposal = OpeningProposal(groups = groups, asPairs = asPairs)
            )
        }
    }

    /**
     * Only available in YARDIMLI mode: loads engine-suggested valid series or pairs and opens immediately.
     */
    fun openWithAssistedSuggestion(asPairs: Boolean) {
        val state = _uiState.value.tableState ?: return
        if (state.config.assistMode != AssistMode.YARDIMLI) return
        val suggestion = FullCezaliEngine.computeAssistedSuggestion(state, SeatPosition.BOTTOM)
        val groups = if (asPairs) suggestion.pairGroups else suggestion.seriesGroups
        if (groups.isEmpty()) {
            showMessage("Şu an açılış şartını sağlayan grup bulunamadı.")
            return
        }
        reclaimIfNeededAndRun { s ->
            FullCezaliEngine.attemptOpenMelds(
                state = s,
                seat = SeatPosition.BOTTOM,
                proposal = OpeningProposal(groups = groups, asPairs = asPairs)
            )
        }
    }

    fun layOffTileToMeld(tileId: Int, targetMeldId: String) {
        val state = _uiState.value.tableState ?: return
        if (state.activeSeat != SeatPosition.BOTTOM || state.turnPhase != TurnPhase.PLAY_OR_DISCARD) {
            showMessage("İşlek taş bırakmak için sıranızda olmalısınız.")
            return
        }
        val next = FullCezaliEngine.layOffTile(state, SeatPosition.BOTTOM, tileId, targetMeldId)
        if (next == state) {
            showMessage("Bu taş seçilen gruba işlenemez (önce el açmış olmanız ve grubun geçerli kalması gerekir).")
        } else {
            applyNewTableState(next)
        }
    }

    fun layOffSelectedTileToMeld(targetMeldId: String) {
        val selected = _uiState.value.selectedTileIds
        if (selected.size != 1) {
            showMessage("İşlemek için tek bir taş seçin veya taşı doğrudan grubun üzerine sürükleyin.")
            return
        }
        layOffTileToMeld(selected.first(), targetMeldId)
    }

    fun discardSelectedTile() {
        val selected = _uiState.value.selectedTileIds
        if (selected.size != 1) {
            showMessage("Atmak için 1 taş seçin.")
            return
        }
        discardTile(selected.first())
    }

    fun discardTile(tileId: Int) {
        val state = _uiState.value.tableState ?: return
        if (state.activeSeat != SeatPosition.BOTTOM || state.turnPhase != TurnPhase.PLAY_OR_DISCARD) {
            showMessage("Taş atmak için sıranızda olmalı ve önce taş çekmelisiniz.")
            return
        }
        reclaimIfNeededAndRun { s -> FullCezaliEngine.discardTile(s, SeatPosition.BOTTOM, tileId) }
    }

    fun advanceToNextHand() {
        val state = _uiState.value.tableState ?: return
        if (state.turnPhase != TurnPhase.ROUND_OVER) return
        val next = FullCezaliEngine.startNextHand(state)
        applyNewTableState(next)
    }

    private fun reclaimIfNeededAndRun(transform: (TableState) -> TableState) {
        val state = _uiState.value.tableState ?: return
        val human = state.seats[SeatPosition.BOTTOM] ?: return
        val base = if (human.isTemporaryAutoControl) {
            val updated = state.seats.toMutableMap()
            updated[SeatPosition.BOTTOM] = human.copy(isTemporaryAutoControl = false)
            state.copy(seats = updated)
        } else state
        applyNewTableState(transform(base))
    }

    // --- Profile, Themes, Tokens & Gifts ---

    fun saveProfile(name: String, bio: String) {
        viewModelScope.launch {
            repository.updateProfile(name, bio)
            showMessage("Profil güncellendi.")
        }
    }

    fun updateAvatar(uri: String) {
        viewModelScope.launch {
            repository.setAvatarUri(uri)
            showMessage("Profil fotoğrafı güncellendi.")
        }
    }

    fun setFriendRequestsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setFriendRequestsEnabled(enabled)
            showMessage(if (enabled) "Arkadaşlık istekleri açık." else "Arkadaşlık istekleri kapatıldı.")
        }
    }

    fun selectTheme(theme: TableThemeId) {
        viewModelScope.launch {
            repository.selectTheme(theme)
                .onSuccess { showMessage("${theme.title} teması etkinleştirildi.") }
                .onFailure { showMessage(it.message ?: "Tema henüz kilitli.") }
        }
    }

    fun claimDailyBonus() {
        viewModelScope.launch {
            repository.claimDailyFreeBonus()
                .onSuccess { showMessage("Günlük +10.000 jeton hesabınıza eklendi!") }
                .onFailure { showMessage(it.message ?: "Bonus alınamadı.") }
        }
    }

    fun sendGift(gift: GiftItem, recipientName: String) {
        viewModelScope.launch {
            repository.sendGift(gift, recipientName)
                .onSuccess {
                    if (gift == GiftItem.YURUYEN_KEDI) {
                        triggerWalkingCatEffect(profile.value.displayName)
                    }
                    showMessage("${gift.title} hediyesi $recipientName için gönderildi!")
                }
                .onFailure { showMessage(it.message ?: "Hediye gönderilemedi.") }
        }
    }

    fun triggerWalkingCatEffect(sender: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(showWalkingCatAnimation = true, walkingCatSender = sender) }
            delay(4200L)
            _uiState.update { it.copy(showWalkingCatAnimation = false) }
        }
    }

    // --- Chat, Reports, Write to Admin ---

    fun sendChatMessage(channelId: String, text: String, mediaUri: String? = null, isViewOnce: Boolean = false) {
        viewModelScope.launch {
            repository.sendSafeChatMessage(channelId, text, mediaUri, isViewOnce)
                .onFailure { showMessage(it.message ?: "Mesaj gönderilemedi.") }
        }
    }

    fun markViewOnceMediaOpened(messageId: Long) {
        viewModelScope.launch { repository.markViewOnceOpened(messageId) }
    }

    fun submitReport(reportedPlayer: String, category: String, description: String, contextSnippet: String) {
        viewModelScope.launch {
            repository.submitReport(reportedPlayer, category, description, contextSnippet)
                .onSuccess { showMessage("Şikâyetiniz alındı ve yetkili yönetici paneline iletildi.") }
                .onFailure { showMessage(it.message ?: "Şikâyet gönderilemedi.") }
        }
    }

    fun sendWriteToAdmin(subject: String, body: String) {
        viewModelScope.launch {
            repository.sendWriteToAdmin(subject, body)
                .onSuccess { showMessage("Mesajınız yönetici gelen kutusuna iletildi.") }
                .onFailure { showMessage(it.message ?: "Mesaj gönderilemedi.") }
        }
    }

    fun submitBanAppeal(text: String) {
        viewModelScope.launch {
            repository.submitBanAppeal(text)
                .onSuccess { showMessage("Ban itirazınız Ana Yönetici incelemesine gönderildi.") }
                .onFailure { showMessage(it.message ?: "İtiraz gönderilemedi.") }
        }
    }

    // --- Admin Panel Actions ---

    fun switchLocalDemoRole(role: AdminRole) {
        viewModelScope.launch {
            repository.switchLocalDemoRole(role)
            showMessage("Yerel görünüm rolü: ${role.label}")
        }
    }

    fun toggleUnlimitedAdminTokens(enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleUnlimitedAdminTokens(enabled)
                .onSuccess { showMessage(if (enabled) "Ana Yönetici sınırsız jeton aktif." else "Sınırsız jeton kapatıldı.") }
                .onFailure { showMessage(it.message ?: "Yetki hatası.") }
        }
    }

    fun issueProgressiveBan(targetName: String, reason: String) {
        viewModelScope.launch {
            repository.issueProgressiveBan(targetName, reason)
                .onSuccess { esc -> showMessage("Uygulandı: ${esc.label}") }
                .onFailure { showMessage(it.message ?: "Yetki hatası.") }
        }
    }

    fun liftBan(targetName: String) {
        viewModelScope.launch {
            repository.liftBan(targetName)
                .onSuccess { showMessage("Yasaklama Ana Yönetici tarafından kaldırıldı.") }
                .onFailure { showMessage(it.message ?: "Yetki hatası.") }
        }
    }

    fun changeBanDuration(targetName: String, hours: Int) {
        viewModelScope.launch {
            repository.changeBanDurationHours(targetName, hours)
                .onSuccess { showMessage("Ban süresi $hours saat olarak güncellendi.") }
                .onFailure { showMessage(it.message ?: "Yetki hatası.") }
        }
    }

    fun toggleChatMute(hours: Int) {
        viewModelScope.launch {
            repository.toggleChatMute(hours)
                .onSuccess { showMessage(if (hours > 0) "Sohbet kısıtlaması uygulandı ($hours saat)." else "Sohbet kısıtlaması kaldırıldı.") }
                .onFailure { showMessage(it.message ?: "Yetki hatası.") }
        }
    }

    fun resolveReport(report: ModerationReportEntity, status: String, note: String) {
        viewModelScope.launch {
            repository.resolveReport(report, status, note)
                .onSuccess { showMessage("Şikâyet sonuçlandırıldı ve oyuncuya bildirildi.") }
                .onFailure { showMessage(it.message ?: "Yetki hatası.") }
        }
    }

    fun resolveAppeal(appeal: BanAppealEntity, approved: Boolean, reply: String) {
        viewModelScope.launch {
            repository.resolveAppeal(appeal, approved, reply)
                .onSuccess { showMessage(if (approved) "İtiraz onaylandı, yasaklama kaldırıldı." else "İtiraz reddedildi.") }
                .onFailure { showMessage(it.message ?: "Yetki hatası.") }
        }
    }

    fun replyAdminInbox(msg: AdminInboxMessageEntity, reply: String) {
        viewModelScope.launch {
            repository.replyAdminInbox(msg, reply)
                .onSuccess { showMessage("Oyuncuya oyun içi yanıt gönderildi.") }
                .onFailure { showMessage(it.message ?: "Yetki hatası.") }
        }
    }

    fun appointAssistantAdmin(name: String) {
        viewModelScope.launch {
            repository.appointAssistantAdmin(name)
                .onSuccess { showMessage("$name yardımcı yönetici olarak atandı.") }
                .onFailure { showMessage(it.message ?: "Yetki hatası.") }
        }
    }

    fun removeAssistantAdmin(assistant: AssistantAdminEntity) {
        viewModelScope.launch {
            repository.removeAssistantAdmin(assistant)
                .onSuccess { showMessage("${assistant.displayName} görevden alındı.") }
                .onFailure { showMessage(it.message ?: "Yetki hatası.") }
        }
    }

    // --- Privacy Policy & Data Controls ---

    fun acceptPrivacyPolicy() {
        viewModelScope.launch {
            repository.acceptPrivacyPolicy()
            showMessage("Gizlilik politikası onayınız kaydedildi.")
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearAllChatHistory()
            showMessage("Yerel sohbet geçmişiniz kalıcı olarak temizlendi.")
        }
    }

    fun resetAllLocalData() {
        turnLoopJob?.cancel()
        viewModelScope.launch {
            repository.resetAllLocalData()
            _uiState.update {
                it.copy(
                    tableState = null,
                    selectedTileIds = emptyList(),
                    stagedGroups = emptyList(),
                    snackbarMessage = "Tüm yerel verileriniz silindi ve başlangıç profiliyle sıfırlandı."
                )
            }
        }
    }

    class Factory(private val repository: FullCezaliRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppViewModel(repository) as T
        }
    }
}
