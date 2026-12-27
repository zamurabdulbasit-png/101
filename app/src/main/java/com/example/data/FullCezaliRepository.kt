package com.example.data

import com.example.engine.AssistMode
import com.example.engine.FoldingRule
import com.example.engine.GameConfig
import com.example.ui.theme.TableThemeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FullCezaliRepository(private val dao: AppDao) {

    val profileFlow: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }
    val ledgerFlow: Flow<List<TokenLedgerEntity>> = dao.observeLedger()
    val giftsFlow: Flow<List<GiftRecordEntity>> = dao.observeGifts()
    val reportsFlow: Flow<List<ModerationReportEntity>> = dao.observeReports()
    val appealsFlow: Flow<List<BanAppealEntity>> = dao.observeAppeals()
    val adminInboxFlow: Flow<List<AdminInboxMessageEntity>> = dao.observeAdminInbox()
    val auditLogFlow: Flow<List<AdminAuditLogEntity>> = dao.observeAuditLog()
    val assistantAdminsFlow: Flow<List<AssistantAdminEntity>> = dao.observeAssistantAdmins()
    val matchHistoryFlow: Flow<List<MatchHistoryEntity>> = dao.observeMatchHistory()

    fun observeChat(channelId: String): Flow<List<ChatMessageEntity>> = dao.observeMessages(channelId)

    suspend fun ensureInitialized() {
        if (dao.getProfileOnce() == null) {
            val initial = PlayerProfileEntity()
            dao.upsertProfile(initial)
            dao.insertLedger(
                TokenLedgerEntity(
                    amountDelta = 50_000L,
                    category = "HOSGELDIN",
                    description = "İlk giriş başlangıç jetonu (50.000)"
                )
            )
            dao.insertLedger(
                TokenLedgerEntity(
                    amountDelta = 25_000L,
                    category = "HEDIYE_HOSGELDIN",
                    description = "İlk giriş hediye jetonu (25.000 — Toplam 75.000)"
                )
            )
        }
    }

    suspend fun updateProfile(displayName: String, bio: String, avatarUri: String? = null) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            current.copy(
                displayName = displayName.trim().ifBlank { current.displayName }.take(28),
                bio = bio.trim().take(160),
                avatarUri = avatarUri ?: current.avatarUri
            )
        )
    }

    suspend fun setAvatarUri(uri: String) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(avatarUri = uri))
    }

    suspend fun setFriendRequestsEnabled(enabled: Boolean) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(friendRequestsEnabled = enabled))
    }

    suspend fun selectTheme(theme: TableThemeId): Result<Unit> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (current.gamesPlayed < theme.requiredCompletedGames) {
            return Result.failure(
                IllegalStateException("Bu tema ${theme.requiredCompletedGames} tamamlanmış oyunda açılır (Mevcut: ${current.gamesPlayed}).")
            )
        }
        dao.upsertProfile(current.copy(selectedThemeId = theme.id))
        return Result.success(Unit)
    }

    suspend fun claimDailyFreeBonus(): Result<Long> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val today = System.currentTimeMillis() / 86_400_000L
        if (current.lastFreeBonusEpochDay == today) {
            return Result.failure(IllegalStateException("Günlük 10.000 jeton bonusunuzu bugün zaten aldınız."))
        }
        val bonus = 10_000L
        dao.upsertProfile(
            current.copy(
                baseTokens = current.baseTokens + bonus,
                lastFreeBonusEpochDay = today
            )
        )
        dao.insertLedger(
            TokenLedgerEntity(
                amountDelta = bonus,
                category = "GUNLUK_BONUS",
                description = "Günlük ücretsiz jeton bonusu (+10.000)"
            )
        )
        return Result.success(bonus)
    }

    suspend fun deductEntryFee(entryFee: Int): Result<Unit> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val now = System.currentTimeMillis()
        if (current.activeBanUntilMillis > now) {
            return Result.failure(IllegalStateException("Hesabınızda aktif yasaklama bulunuyor. İtiraz bölümünden başvurabilirsiniz."))
        }
        if (current.adminRole == AdminRole.MAIN_ADMIN && current.unlimitedAdminTokens) {
            dao.insertLedger(
                TokenLedgerEntity(
                    amountDelta = 0L,
                    category = "MASA_GIRIS",
                    description = "Masa girişi (Ana Yönetici sınırsız jeton aktif)"
                )
            )
            return Result.success(Unit)
        }
        val cost = entryFee.toLong()
        if (current.totalTokens < cost) {
            return Result.failure(IllegalStateException("Yetersiz jeton! Masa giriş bedeli: $entryFee jeton."))
        }
        val (newGift, newBase) = spendTokens(current.giftTokens, current.baseTokens, cost)
        dao.upsertProfile(current.copy(giftTokens = newGift, baseTokens = newBase))
        dao.insertLedger(
            TokenLedgerEntity(
                amountDelta = -cost,
                category = "MASA_GIRIS",
                description = "Full Cezalı 101 masa giriş bedeli (-$entryFee)"
            )
        )
        return Result.success(Unit)
    }

    suspend fun recordMatchCompleted(
        config: GameConfig,
        finalPenaltyScore: Int,
        won: Boolean,
        durationSeconds: Long
    ) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val reward = if (won) config.entryFee.toLong() * 3L else 0L
        val incUnassisted = if (won && config.assistMode == AssistMode.YARDIMSIZ) 1 else 0
        val incAssisted = if (won && config.assistMode == AssistMode.YARDIMLI) 1 else 0
        val incUnassistedKatlamali =
            if (won && config.assistMode == AssistMode.YARDIMSIZ && config.foldingRule == FoldingRule.KATLAMALI) 1 else 0

        dao.upsertProfile(
            current.copy(
                baseTokens = current.baseTokens + reward,
                gamesPlayed = current.gamesPlayed + 1,
                gamesWon = current.gamesWon + if (won) 1 else 0,
                totalTableSeconds = current.totalTableSeconds + durationSeconds.coerceAtLeast(1L),
                weeklyWinsUnassisted = current.weeklyWinsUnassisted + incUnassisted,
                weeklyWinsAssisted = current.weeklyWinsAssisted + incAssisted,
                weeklyWinsUnassistedFullKatlamali = current.weeklyWinsUnassistedFullKatlamali + incUnassistedKatlamali
            )
        )
        dao.insertMatchHistory(
            MatchHistoryEntity(
                mode = config.mode.shortLabel,
                foldingRule = config.foldingRule.shortLabel,
                assistMode = config.assistMode.shortLabel,
                finalPenaltyScore = finalPenaltyScore,
                won = won,
                entryFee = config.entryFee,
                durationSeconds = durationSeconds
            )
        )
        if (reward > 0L) {
            dao.insertLedger(
                TokenLedgerEntity(
                    amountDelta = reward,
                    category = "MASA_ODUL",
                    description = "${config.mode.shortLabel} 7 el galibiyet ödülü (+$reward)"
                )
            )
        }
    }

    suspend fun sendGift(gift: GiftItem, recipientName: String): Result<Unit> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val isUnlimitedAdmin = current.adminRole == AdminRole.MAIN_ADMIN && current.unlimitedAdminTokens
        if (!isUnlimitedAdmin && current.totalTokens < gift.priceTokens) {
            return Result.failure(IllegalStateException("${gift.title} için yeterli jeton yok (${gift.priceTokens} jeton gerekli)."))
        }
        val (newGift, newBase) = if (isUnlimitedAdmin) {
            current.giftTokens to current.baseTokens
        } else {
            spendTokens(current.giftTokens, current.baseTokens, gift.priceTokens)
        }
        dao.upsertProfile(
            current.copy(
                giftTokens = newGift,
                baseTokens = newBase,
                giftsSentCount = current.giftsSentCount + 1
            )
        )
        dao.insertGift(
            GiftRecordEntity(
                giftId = gift.id,
                giftName = gift.title,
                costTokens = gift.priceTokens,
                counterpartyName = recipientName.ifBlank { "Masa Arkadaşı" },
                direction = "SENT"
            )
        )
        dao.insertLedger(
            TokenLedgerEntity(
                amountDelta = if (isUnlimitedAdmin) 0L else -gift.priceTokens,
                category = "HEDIYE",
                description = "${gift.title} hediyesi gönderildi -> $recipientName"
            )
        )
        return Result.success(Unit)
    }

    suspend fun sendSafeChatMessage(
        channelId: String,
        rawText: String,
        mediaUri: String? = null,
        isViewOnce: Boolean = false
    ): Result<Unit> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val now = System.currentTimeMillis()
        if (current.activeChatMuteUntilMillis > now) {
            return Result.failure(IllegalStateException("Sohbet kısıtlamanız aktif. Oyun oynamaya devam edebilirsiniz."))
        }
        if (rawText.isNotBlank()) {
            val check = ChatSafetyFilter.validateMessage(rawText)
            if (!check.allowed) {
                return Result.failure(IllegalArgumentException(check.reason ?: "Mesaj güvenlik kuralına aykırı."))
            }
        } else if (mediaUri == null) {
            return Result.failure(IllegalArgumentException("Mesaj veya fotoğraf seçin."))
        }
        dao.insertMessage(
            ChatMessageEntity(
                channelId = channelId,
                senderName = current.displayName,
                senderRole = current.role,
                messageText = rawText.trim(),
                mediaUri = mediaUri,
                isViewOnceMedia = isViewOnce && mediaUri != null
            )
        )
        return Result.success(Unit)
    }

    suspend fun markViewOnceOpened(messageId: Long) {
        dao.markMediaViewed(messageId)
    }

    suspend fun submitReport(
        reportedPlayer: String,
        category: String,
        description: String,
        contextSnippet: String
    ): Result<Unit> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (reportedPlayer.isBlank() || description.isBlank()) {
            return Result.failure(IllegalArgumentException("Şikâyet edilen oyuncu ve açıklama zorunludur."))
        }
        dao.insertReport(
            ModerationReportEntity(
                reportedPlayer = reportedPlayer.trim(),
                reporterName = current.displayName,
                category = category,
                description = description.trim(),
                contextMessagesJson = contextSnippet.take(600)
            )
        )
        return Result.success(Unit)
    }

    suspend fun sendWriteToAdmin(subject: String, body: String): Result<Unit> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (subject.isBlank() || body.isBlank()) {
            return Result.failure(IllegalArgumentException("Konu ve mesaj boş bırakılamaz."))
        }
        dao.insertAdminInbox(
            AdminInboxMessageEntity(
                senderName = current.displayName,
                subject = subject.trim(),
                body = body.trim()
            )
        )
        return Result.success(Unit)
    }

    suspend fun submitBanAppeal(appealText: String): Result<Unit> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (appealText.isBlank()) {
            return Result.failure(IllegalArgumentException("İtiraz açıklaması yazın."))
        }
        dao.insertAppeal(
            BanAppealEntity(
                playerName = current.displayName,
                violationLevel = current.banViolationCount.coerceAtLeast(1),
                appealText = appealText.trim()
            )
        )
        return Result.success(Unit)
    }

    // --- Admin & Role Controls (Strict RBAC between MAIN_ADMIN and ASSISTANT_ADMIN) ---

    suspend fun switchLocalDemoRole(newRole: AdminRole) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            current.copy(
                role = newRole.name,
                unlimitedAdminTokens = if (newRole == AdminRole.MAIN_ADMIN) current.unlimitedAdminTokens else false
            )
        )
    }

    suspend fun toggleUnlimitedAdminTokens(enabled: Boolean): Result<Unit> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (current.adminRole != AdminRole.MAIN_ADMIN) {
            return Result.failure(SecurityException("Sınırsız jeton yalnızca Ana Yönetici yetkisindedir."))
        }
        dao.upsertProfile(current.copy(unlimitedAdminTokens = enabled))
        dao.insertAuditLog(
            AdminAuditLogEntity(
                actorName = current.displayName,
                actorRole = current.role,
                action = "SINIRSIZ_JETON",
                target = current.displayName,
                details = if (enabled) "Ana yönetici sınırsız jeton açıldı" else "Ana yönetici sınırsız jeton kapatıldı"
            )
        )
        return Result.success(Unit)
    }

    suspend fun issueProgressiveBan(targetName: String, reason: String): Result<BanEscalation> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (current.adminRole == AdminRole.PLAYER) {
            return Result.failure(SecurityException("Yasaklama yetkiniz yok."))
        }
        val nextViolation = current.banViolationCount + 1
        val escalation = BanEscalation.forViolationCount(nextViolation)
        val until = System.currentTimeMillis() + escalation.durationMillis
        if (targetName.equals(current.displayName, ignoreCase = true) || targetName == "Yerel Hesap") {
            dao.upsertProfile(
                current.copy(
                    banViolationCount = nextViolation,
                    activeBanUntilMillis = until
                )
            )
        }
        dao.insertAuditLog(
            AdminAuditLogEntity(
                actorName = current.displayName,
                actorRole = current.role,
                action = "BAN_VERILDI",
                target = targetName,
                details = "${escalation.label} | Sebep: $reason"
            )
        )
        return Result.success(escalation)
    }

    suspend fun liftBan(targetName: String): Result<Unit> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (current.adminRole != AdminRole.MAIN_ADMIN) {
            return Result.failure(SecurityException("Yardımcı yöneticiler ban kaldıramaz. Yalnızca Ana Yönetici kaldırabilir."))
        }
        dao.upsertProfile(current.copy(activeBanUntilMillis = 0L))
        dao.insertAuditLog(
            AdminAuditLogEntity(
                actorName = current.displayName,
                actorRole = current.role,
                action = "BAN_KALDIRILDI",
                target = targetName,
                details = "Ana yönetici tarafından yasaklama kaldırıldı."
            )
        )
        return Result.success(Unit)
    }

    suspend fun changeBanDurationHours(targetName: String, hours: Int): Result<Unit> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (current.adminRole != AdminRole.MAIN_ADMIN) {
            return Result.failure(SecurityException("Yardımcı yöneticiler ban süresini değiştiremez."))
        }
        val newUntil = System.currentTimeMillis() + (hours.coerceIn(1, 720) * 3_600_000L)
        dao.upsertProfile(current.copy(activeBanUntilMillis = newUntil))
        dao.insertAuditLog(
            AdminAuditLogEntity(
                actorName = current.displayName,
                actorRole = current.role,
                action = "BAN_SURESI_GUNCELLEME",
                target = targetName,
                details = "Ban süresi $hours saat olarak güncellendi."
            )
        )
        return Result.success(Unit)
    }

    suspend fun toggleChatMute(muteHours: Int): Result<Unit> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (current.adminRole == AdminRole.PLAYER) {
            return Result.failure(SecurityException("Sohbet kısıtlama yetkiniz yok."))
        }
        val until = if (muteHours > 0) System.currentTimeMillis() + muteHours * 3_600_000L else 0L
        dao.upsertProfile(current.copy(activeChatMuteUntilMillis = until))
        dao.insertAuditLog(
            AdminAuditLogEntity(
                actorName = current.displayName,
                actorRole = current.role,
                action = if (muteHours > 0) "SOHBET_KISITLAMA" else "SOHBET_KISITLAMA_KALDIR",
                target = current.displayName,
                details = if (muteHours > 0) "$muteHours saat sohbet kısıtlaması (oyuna devam edebilir)" else "Sohbet kısıtlaması kaldırıldı"
            )
        )
        return Result.success(Unit)
    }

    suspend fun resolveReport(report: ModerationReportEntity, status: String, note: String): Result<Unit> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (current.adminRole == AdminRole.PLAYER) {
            return Result.failure(SecurityException("Şikâyet inceleme yetkiniz yok."))
        }
        dao.updateReport(report.copy(status = status, resolutionNote = note))
        dao.insertAuditLog(
            AdminAuditLogEntity(
                actorName = current.displayName,
                actorRole = current.role,
                action = "SIKAYET_SONUCLANDI",
                target = report.reportedPlayer,
                details = "Durum: $status | Not: $note"
            )
        )
        return Result.success(Unit)
    }

    suspend fun resolveAppeal(appeal: BanAppealEntity, approved: Boolean, reply: String): Result<Unit> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (current.adminRole != AdminRole.MAIN_ADMIN) {
            return Result.failure(SecurityException("İtiraz değerlendirme ve ban kaldırma yalnızca Ana Yönetici yetkisindedir."))
        }
        dao.updateAppeal(
            appeal.copy(
                status = if (approved) "APPROVED" else "REJECTED",
                adminReply = reply
            )
        )
        if (approved) {
            dao.upsertProfile(current.copy(activeBanUntilMillis = 0L))
        }
        dao.insertAuditLog(
            AdminAuditLogEntity(
                actorName = current.displayName,
                actorRole = current.role,
                action = if (approved) "ITIRAZ_ONAY" else "ITIRAZ_RED",
                target = appeal.playerName,
                details = reply
            )
        )
        return Result.success(Unit)
    }

    suspend fun replyAdminInbox(msg: AdminInboxMessageEntity, reply: String): Result<Unit> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (current.adminRole == AdminRole.PLAYER) {
            return Result.failure(SecurityException("Yönetici yanıt yetkiniz yok."))
        }
        dao.updateAdminInbox(msg.copy(adminReply = reply.trim(), isResolved = true))
        dao.insertAuditLog(
            AdminAuditLogEntity(
                actorName = current.displayName,
                actorRole = current.role,
                action = "GELEN_KUTUSU_YANIT",
                target = msg.senderName,
                details = "Konu: ${msg.subject}"
            )
        )
        return Result.success(Unit)
    }

    suspend fun appointAssistantAdmin(displayName: String): Result<Unit> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (current.adminRole != AdminRole.MAIN_ADMIN) {
            return Result.failure(SecurityException("Yardımcı yönetici atama yalnızca Ana Yönetici yetkisindedir."))
        }
        if (displayName.isBlank()) {
            return Result.failure(IllegalArgumentException("Oyuncu adı girin."))
        }
        dao.insertAssistantAdmin(
            AssistantAdminEntity(
                displayName = displayName.trim(),
                assignedBy = current.displayName
            )
        )
        dao.insertAuditLog(
            AdminAuditLogEntity(
                actorName = current.displayName,
                actorRole = current.role,
                action = "YARDIMCI_ATAMA",
                target = displayName.trim(),
                details = "Yardımcı yönetici olarak atandı."
            )
        )
        return Result.success(Unit)
    }

    suspend fun removeAssistantAdmin(assistant: AssistantAdminEntity): Result<Unit> {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (current.adminRole != AdminRole.MAIN_ADMIN) {
            return Result.failure(SecurityException("Görevden alma yalnızca Ana Yönetici yetkisindedir."))
        }
        dao.deleteAssistantAdmin(assistant.id)
        dao.insertAuditLog(
            AdminAuditLogEntity(
                actorName = current.displayName,
                actorRole = current.role,
                action = "YARDIMCI_GOREVDEN_ALMA",
                target = assistant.displayName,
                details = "Yardımcı yöneticilik görevi sonlandırıldı."
            )
        )
        return Result.success(Unit)
    }

    suspend fun acceptPrivacyPolicy() {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(privacyPolicyAcceptedAtMillis = System.currentTimeMillis()))
    }

    suspend fun clearAllChatHistory() {
        dao.clearAllChatMessages()
    }

    suspend fun resetAllLocalData() {
        dao.clearAllChatMessages()
        dao.clearGifts()
        dao.clearLedger()
        dao.clearReports()
        dao.clearAppeals()
        dao.clearAdminInbox()
        dao.clearAuditLog()
        dao.clearAssistantAdmins()
        dao.clearMatchHistory()
        dao.clearProfile()
        ensureInitialized()
    }

    private fun spendTokens(giftTokens: Long, baseTokens: Long, cost: Long): Pair<Long, Long> {
        return if (giftTokens >= cost) {
            (giftTokens - cost) to baseTokens
        } else {
            val remaining = cost - giftTokens
            0L to (baseTokens - remaining).coerceAtLeast(0L)
        }
    }
}
