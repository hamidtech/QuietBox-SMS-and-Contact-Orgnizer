package com.example

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.local.InboxMessageEntity
import com.example.data.local.PendingSmsDeletion
import com.example.data.local.QuietBoxDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InboxSummaryRoomTest {
    @Test
    fun summarySelectsLatestAndCountsOnlyEligibleHistory() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, QuietBoxDatabase::class.java).build()
        try {
            val dao = database.quietBoxDao()
            fun sms(id: Long, time: Long, read: Boolean = false, priority: String = "NORMAL",
                reason: String = "", archived: Boolean = false) = InboxMessageEntity(
                sender = "Fixture", senderHandle = "Fixture", platform = "GOOGLE_MESSAGES",
                subject = "", body = "synthetic $id", priority = priority, matchedRuleId = null,
                matchedRuleName = null, filterReason = reason, isRead = read, isArchived = archived,
                receivedAtMillis = time, externalSmsId = id
            )
            dao.insertMessage(sms(1, 1))
            dao.insertMessage(sms(2, 2, read = true))
            dao.insertMessage(sms(3, 3, priority = "SPAM", reason = "Confirmed"))
            dao.insertMessage(sms(4, 4, priority = "SPAM", reason = "Spam candidate from notification"))
            dao.insertMessage(sms(5, 5, archived = true))
            dao.insertMessage(sms(6, 6))
            dao.insertPendingSms(listOf(PendingSmsDeletion(6, "fixture", "Fixture", 6, 10)))
            val summary = dao.observeInboxSenderSummaries().first().single()
            assertEquals(4L, summary.message.externalSmsId ?: -1L)
            assertEquals(2, summary.unreadCount)
        } finally {
            database.close()
        }
    }
}
