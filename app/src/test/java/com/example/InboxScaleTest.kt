package com.example

import com.example.data.local.InboxMessageEntity
import com.example.domain.CategoryColor
import com.example.domain.SmsCategory
import com.example.ui.ConversationIndex
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.system.measureNanoTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InboxScaleTest {
    @Test
    fun indexAndSearchWithLargeSyntheticHistory() = runBlocking {
        val senders = List(1_000) { "1555" + (1000000 + it) }
        val contacts = List(2_000) { index ->
            com.example.domain.DeviceContact(
                id = index.toLong(), primaryRawContactId = null, displayName = "Contact $index",
                phones = listOf(if (index < senders.size) senders[index] else "1555" + (1000000 + index)),
                emails = emptyList(), organization = "",
                sourceCategory = com.example.domain.ContactSourceCategory.DEVICE_LOCAL,
                sourceAccountName = "Fixture", sourceAccountType = ""
            )
        }
        val messages = List(25_000) { index ->
            val sender = senders[index % senders.size]
            InboxMessageEntity(sender = sender, senderHandle = sender, platform = "GOOGLE_MESSAGES",
                subject = "", body = "پیام Inbox $index", priority = "NORMAL", matchedRuleId = null,
                matchedRuleName = null, filterReason = "", isRead = index % 2 == 0,
                receivedAtMillis = index.toLong(), externalSmsId = index.toLong())
        }
        val bank = SmsCategory("bench", "Fixture category", CategoryColor.BLUE, senders = senders.take(50))
        val samples = List(7) {
            measureNanoTime {
                val result = ConversationIndex.build(messages, emptyList(), contacts, listOf(bank))
                assertEquals(1000, result.previews(null).size)
                assertEquals(50, result.search(bank.id, "پیام").size)
            } / 1_000_000
        }.sorted()
        println("Inbox host baseline 25000 SMS/2000 contacts: median=${samples[3]}ms p95=${samples.last()}ms")
    }
}
