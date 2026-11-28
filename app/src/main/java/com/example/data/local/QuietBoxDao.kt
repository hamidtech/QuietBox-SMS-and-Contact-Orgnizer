package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface QuietBoxDao {

    @Query("SELECT * FROM inbox_messages WHERE isArchived = 0 ORDER BY receivedAtMillis DESC")
    fun observeActiveMessages(): Flow<List<InboxMessageEntity>>

    @Query("SELECT * FROM inbox_messages ORDER BY receivedAtMillis DESC")
    fun observeAllMessages(): Flow<List<InboxMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: InboxMessageEntity): Long

    @Query("SELECT externalSmsId FROM inbox_messages WHERE externalSmsId IS NOT NULL")
    suspend fun getSyncedExternalSmsIds(): List<Long>

    @Query("SELECT EXISTS(SELECT 1 FROM inbox_messages WHERE externalSmsId = :smsId)")
    suspend fun existsByExternalSmsId(smsId: Long): Boolean

    @Query("SELECT * FROM inbox_messages WHERE id = :id LIMIT 1")
    suspend fun getMessageById(id: Long): InboxMessageEntity?

    @Update
    suspend fun updateMessage(message: InboxMessageEntity)

    @Query("UPDATE inbox_messages SET priority = :priority, filterReason = :reason WHERE id = :id")
    suspend fun updateMessagePriority(id: Long, priority: String, reason: String)

    @Query("UPDATE inbox_messages SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: Long)

    @Query("UPDATE inbox_messages SET isArchived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Query("DELETE FROM inbox_messages WHERE id = :id")
    suspend fun deleteMessageById(id: Long)

    @Query("DELETE FROM inbox_messages WHERE priority IN ('BLOCKED', 'SPAM') AND receivedAtMillis < :cutoffMillis")
    suspend fun purgeOldFilteredMessages(cutoffMillis: Long): Int

    @Query("DELETE FROM inbox_messages")
    suspend fun deleteAllMessages()

    // Filter Rules
    @Query("SELECT * FROM filter_rules ORDER BY createdAtMillis DESC")
    fun observeFilterRules(): Flow<List<FilterRuleEntity>>

    @Query("SELECT * FROM filter_rules ORDER BY createdAtMillis DESC")
    suspend fun getAllFilterRulesOnce(): List<FilterRuleEntity>

    @Query("SELECT COUNT(*) FROM filter_rules")
    suspend fun countFilterRules(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: FilterRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRules(rules: List<FilterRuleEntity>)

    @Update
    suspend fun updateRule(rule: FilterRuleEntity)

    @Query("UPDATE filter_rules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setRuleEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE filter_rules SET hitCount = hitCount + 1 WHERE id = :id")
    suspend fun incrementRuleHitCount(id: Long)

    @Query("DELETE FROM filter_rules WHERE id = :id")
    suspend fun deleteRuleById(id: Long)

    // Focus Sessions
    @Query("SELECT * FROM focus_sessions ORDER BY completedAtMillis DESC")
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity): Long

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAllFocusSessions()
}
