package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM player_profile WHERE uid = 'local_player' LIMIT 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE uid = 'local_player' LIMIT 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM token_ledger ORDER BY createdAtMillis DESC LIMIT 60")
    fun observeLedger(): Flow<List<TokenLedgerEntity>>

    @Insert
    suspend fun insertLedger(entry: TokenLedgerEntity)

    @Query("SELECT * FROM gift_records ORDER BY createdAtMillis DESC LIMIT 50")
    fun observeGifts(): Flow<List<GiftRecordEntity>>

    @Insert
    suspend fun insertGift(record: GiftRecordEntity)

    @Query("SELECT * FROM chat_messages WHERE channelId = :channelId ORDER BY createdAtMillis ASC")
    fun observeMessages(channelId: String): Flow<List<ChatMessageEntity>>

    @Insert
    suspend fun insertMessage(msg: ChatMessageEntity)

    @Query("UPDATE chat_messages SET hasBeenViewed = 1 WHERE id = :messageId")
    suspend fun markMediaViewed(messageId: Long)

    @Query("SELECT * FROM moderation_reports ORDER BY createdAtMillis DESC")
    fun observeReports(): Flow<List<ModerationReportEntity>>

    @Insert
    suspend fun insertReport(report: ModerationReportEntity)

    @Update
    suspend fun updateReport(report: ModerationReportEntity)

    @Query("SELECT * FROM ban_appeals ORDER BY createdAtMillis DESC")
    fun observeAppeals(): Flow<List<BanAppealEntity>>

    @Insert
    suspend fun insertAppeal(appeal: BanAppealEntity)

    @Update
    suspend fun updateAppeal(appeal: BanAppealEntity)

    @Query("SELECT * FROM admin_inbox ORDER BY createdAtMillis DESC")
    fun observeAdminInbox(): Flow<List<AdminInboxMessageEntity>>

    @Insert
    suspend fun insertAdminInbox(msg: AdminInboxMessageEntity)

    @Update
    suspend fun updateAdminInbox(msg: AdminInboxMessageEntity)

    @Query("SELECT * FROM admin_audit_log ORDER BY createdAtMillis DESC LIMIT 100")
    fun observeAuditLog(): Flow<List<AdminAuditLogEntity>>

    @Insert
    suspend fun insertAuditLog(log: AdminAuditLogEntity)

    @Query("SELECT * FROM assistant_admins ORDER BY assignedAtMillis DESC")
    fun observeAssistantAdmins(): Flow<List<AssistantAdminEntity>>

    @Insert
    suspend fun insertAssistantAdmin(admin: AssistantAdminEntity)

    @Query("DELETE FROM assistant_admins WHERE id = :id")
    suspend fun deleteAssistantAdmin(id: Long)

    @Query("SELECT * FROM match_history ORDER BY playedAtMillis DESC LIMIT 40")
    fun observeMatchHistory(): Flow<List<MatchHistoryEntity>>

    @Insert
    suspend fun insertMatchHistory(match: MatchHistoryEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAllChatMessages()

    @Query("DELETE FROM player_profile")
    suspend fun clearProfile()

    @Query("DELETE FROM token_ledger")
    suspend fun clearLedger()

    @Query("DELETE FROM gift_records")
    suspend fun clearGifts()

    @Query("DELETE FROM moderation_reports")
    suspend fun clearReports()

    @Query("DELETE FROM ban_appeals")
    suspend fun clearAppeals()

    @Query("DELETE FROM admin_inbox")
    suspend fun clearAdminInbox()

    @Query("DELETE FROM admin_audit_log")
    suspend fun clearAuditLog()

    @Query("DELETE FROM assistant_admins")
    suspend fun clearAssistantAdmins()

    @Query("DELETE FROM match_history")
    suspend fun clearMatchHistory()
}
