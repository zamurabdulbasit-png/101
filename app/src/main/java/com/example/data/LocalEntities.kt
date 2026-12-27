package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val uid: String = "local_player",
    val displayName: String = "Usta Oyuncu",
    val bio: String = "Siyah-altın masalarda Full Cezalı 101 tutkunu.",
    val avatarUri: String? = null,
    val role: String = AdminRole.PLAYER.name,
    val baseTokens: Long = 50_000L,
    val giftTokens: Long = 25_000L,
    val unlimitedAdminTokens: Boolean = false,
    val gamesPlayed: Int = 0,
    val gamesWon: Int = 0,
    val totalTableSeconds: Long = 0L,
    val weeklyWinsUnassisted: Int = 0,
    val weeklyWinsAssisted: Int = 0,
    val weeklyWinsUnassistedFullKatlamali: Int = 0,
    val championshipsTotal: Int = 0,
    val consecutiveChampionships: Int = 0,
    val selectedThemeId: String = "obsidian_gold",
    val friendRequestsEnabled: Boolean = true,
    val lastFreeBonusEpochDay: Long = 0L,
    val banViolationCount: Int = 0,
    val activeBanUntilMillis: Long = 0L,
    val activeChatMuteUntilMillis: Long = 0L,
    val giftsSentCount: Int = 0,
    val giftsReceivedCount: Int = 0,
    val privacyPolicyAcceptedAtMillis: Long = 0L
) {
    val totalTokens: Long get() = baseTokens + giftTokens
    val adminRole: AdminRole get() = AdminRole.fromString(role)
}

@Entity(tableName = "token_ledger")
data class TokenLedgerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountDelta: Long,
    val category: String,
    val description: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "gift_records")
data class GiftRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val giftId: String,
    val giftName: String,
    val costTokens: Long,
    val counterpartyName: String,
    val direction: String, // SENT or RECEIVED
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channelId: String, // "table_chat" or "personal_notes"
    val senderName: String,
    val senderRole: String,
    val messageText: String,
    val mediaUri: String? = null,
    val isViewOnceMedia: Boolean = false,
    val hasBeenViewed: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "moderation_reports")
data class ModerationReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reportedPlayer: String,
    val reporterName: String,
    val category: String,
    val description: String,
    val contextMessagesJson: String,
    val status: String = "OPEN", // OPEN, REVIEWED, ACTION_TAKEN, DISMISSED
    val resolutionNote: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "ban_appeals")
data class BanAppealEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playerName: String,
    val violationLevel: Int,
    val appealText: String,
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val adminReply: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "admin_inbox")
data class AdminInboxMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val senderName: String,
    val subject: String,
    val body: String,
    val adminReply: String = "",
    val isResolved: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "admin_audit_log")
data class AdminAuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actorName: String,
    val actorRole: String,
    val action: String,
    val target: String,
    val details: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "assistant_admins")
data class AssistantAdminEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val displayName: String,
    val assignedBy: String,
    val assignedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "match_history")
data class MatchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String,
    val foldingRule: String,
    val assistMode: String,
    val finalPenaltyScore: Int,
    val won: Boolean,
    val entryFee: Int,
    val durationSeconds: Long,
    val playedAtMillis: Long = System.currentTimeMillis()
)
