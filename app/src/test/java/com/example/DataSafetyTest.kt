package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.provider.Telephony
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.QuietBoxDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.sms.SmsSendParts
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DataSafetyTest {
    @Test
    fun selectedRecipientDeterminesReplyCapabilityAndNetworkAddress() {
        val sms = com.example.data.sms.DeviceSms
        val storedNumbers = listOf("MCI", "3000", "۰۹۱۲-۳۴۵-۶۷۸۹", "+98 (912) 345 6780")
        assertEquals(null, sms.replyAddress(storedNumbers[0]))
        assertEquals(null, sms.replyAddress(storedNumbers[1]))
        assertEquals("09123456789", sms.replyAddress(storedNumbers[2]))
        assertEquals("+989123456780", sms.replyAddress(storedNumbers[3]))
        assertEquals("+989123456789", sms.replyAddress("۰۰۹۸۹۱۲۳۴۵۶۷۸۹"))
        assertEquals(true, sms.numberKey(storedNumbers[2]) != sms.numberKey(storedNumbers[3]))
    }

    @Test
    fun multipartPartResultsAreUniqueAndFailureIsTerminal() {
        val one = SmsSendParts(3).record(2, true)
        assertNull(one.record(2, true).record(0, true).terminalType)
        val failed = one.record(1, false)
        val restored = SmsSendParts.decode(failed.encode())!!
        assertEquals(Telephony.Sms.MESSAGE_TYPE_FAILED, restored.record(0, true).terminalType)
        assertEquals(setOf(0, 2), restored.record(0, true).acknowledged)
        assertEquals(setOf(1), restored.record(1, true).failedParts)
        assertEquals(Telephony.Sms.MESSAGE_TYPE_SENT, one.record(0, true).record(1, true).terminalType)
    }

    @Test
    fun draftsRemainBoundToTheirAddressAcrossHandoffs() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = UserPreferencesRepository(context)
        val before = preferences.inboxDrafts.first()
        val previousHandoff = preferences.getDraftForChat("handoff", "handoff")
        val expected = mapOf("15551234567" to "first number", "15557654321" to "شماره دوم")
        try {
            expected.forEach { (key, body) -> preferences.saveDraft(key, body) }
            preferences.saveDraft("handoff", "forwarded text")
            expected.forEach { (key, body) -> assertEquals(body, preferences.getDraftForChat(key, key)) }
            assertEquals(before + expected, preferences.inboxDrafts.first())
        } finally {
            expected.keys.forEach { key -> preferences.saveDraft(key, before[key].orEmpty()) }
            preferences.saveDraft("handoff", previousHandoff)
        }
    }

    @Test
    fun focusCompletionDoesNotLogOrFinishAnotherSessionTwice() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, QuietBoxDatabase::class.java).build()
        try {
            val dao = database.quietBoxDao()
            val prefs = UserPreferencesRepository(context)
            val repository = com.example.data.local.QuietBoxRepository(
                dao, prefs, com.example.util.LocalNotificationHelper(context), context
            )
            prefs.startFocusSession("Study", 30)
            val end = prefs.prefsFlow.first().focusEndTimeMillis
            assertEquals(false, repository.finishFocusSession(true, end - 1))
            assertEquals(false, repository.finishFocusSession(true, end))
            assertEquals(true, repository.finishFocusSession(false))
            assertEquals(false, repository.finishFocusSession(false))
            assertEquals(listOf("Study"), dao.observeFocusSessions().first().map { it.label })
        } finally {
            database.close()
        }
    }

    @Test
    fun ruleRegexRejectsUnsupportedSyntaxAndPreservesPersianMatching() {
        val rules = com.example.domain.FilterEngine
        assertEquals(false, rules.supportsRuleRegex("(?<=word) suffix"))
        assertEquals(false, rules.supportsRuleRegex("a".repeat(513)))
        assertEquals(true, rules.supportsRuleRegex("رمز [۰-۹]{6}"))
    }

    @Test
    fun ambiguousReactionsStayVisibleAndUniqueLongQuotesAreAttached() {
        val body = "A message with a long body that is long enough for the quoted reaction to be clipped"
        val quote = com.example.domain.SmsReaction.LOVE.legacySms(body)
        val number = "15551234567"
        val sent = com.example.data.sms.DeviceSmsMessage(1, body, 5,
            Telephony.Sms.MESSAGE_TYPE_SENT, number, true)
        val received = com.example.data.sms.DeviceSmsMessage(3, quote, 10,
            Telephony.Sms.MESSAGE_TYPE_INBOX, number, true)
        val (messages, reactions, unread) = com.example.ui.components.indexChatReactions(listOf(received.copy(isRead = false), sent))
        assertEquals(listOf(1L), messages.map { it.id })
        assertEquals(3L, reactions[1L]?.id)
        assertEquals(mapOf(1L to listOf(3L)), unread)
        val duplicate = sent.copy(id = 2, dateMillis = 7)
        assertEquals(listOf(3L, 2L, 1L),
            com.example.ui.components.indexChatReactions(listOf(received, duplicate, sent)).messages.map { it.id })
    }

    @Test
    fun iosTapbacksPreserveCustomEmojiAndMatchMultilineReplies() {
        val body = "> سلام\nپاسخ به سلام\n\nیک خط دیگر"
        val address = "15551234567"
        val sent = com.example.data.sms.DeviceSmsMessage(1, body, 5,
            Telephony.Sms.MESSAGE_TYPE_SENT, address, true)
        val received = sent.copy(id = 4, body = "Reacted 🎀 to “$body”", dateMillis = 10,
            type = Telephony.Sms.MESSAGE_TYPE_INBOX)
        val unrelated = sent.copy(id = 2, address = "15559876543")
        val nested = received.copy(id = 6, body = "Loved “${received.body}”", dateMillis = 15)
        val links = com.example.data.sms.SmsTapbacks.links(listOf(nested, received, unrelated, sent))
        assertEquals(mapOf(4L to sent), links)
        assertEquals("🎀", com.example.domain.SmsReaction.preview(received.body)?.first)
        assertEquals("Liked “$body”", com.example.domain.SmsReaction.LIKE.toSms(body))
        assertEquals("Reacted 🎀 to “$body”", com.example.domain.SmsReaction.BOW.toSms(body))
        assertEquals(emptyMap<Long, com.example.data.sms.DeviceSmsMessage>(),
            com.example.data.sms.SmsTapbacks.links(listOf(received, sent, sent.copy(id = 3))))
    }

    @Test
    fun catalogRulesRollBackWhenSettingsWriteFails() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, QuietBoxDatabase::class.java).build()
        try {
            val dao = database.quietBoxDao()
            val original = com.example.data.local.FilterRuleEntity(
                name = "Sample rule", target = "KEYWORD", pattern = "old value", action = "MARK_SPAM"
            )
            val ruleId = dao.insertRule(original)
            val added = original.copy(name = "Added rule")
            val result = runCatching {
                dao.installCatalogRules(listOf(original.copy(pattern = "new value"), added),
                    mapOf(original.name to original), preserve = true) {
                    throw java.io.IOException("Synthetic settings write failure")
                }
            }
            assertTrue(result.exceptionOrNull() is java.io.IOException)
            assertEquals(listOf(original.copy(id = ruleId)), dao.getAllFilterRulesOnce())
        } finally {
            database.close()
        }
    }

    @Test
    fun importedRulesRollBackWhenBackupSettingsWriteFails() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, QuietBoxDatabase::class.java).build()
        try {
            val dao = database.quietBoxDao()
            val original = com.example.data.local.FilterRuleEntity(
                name = "Example", target = "KEYWORD", pattern = "demo", action = "MARK_SPAM"
            )
            val ruleId = dao.insertRule(original)
            val incoming = listOf(original.copy(isEnabled = false), original.copy(name = "New rule"))
            val failure = runCatching {
                dao.mergeBackupRules(incoming) { throw java.io.IOException("Synthetic settings write failure") }
            }
            assertTrue(failure.exceptionOrNull() is java.io.IOException)
            assertEquals(listOf(original.copy(id = ruleId)), dao.getAllFilterRulesOnce())

            dao.mergeBackupRules(incoming) { }
            assertEquals(setOf("Example", "New rule"), dao.getAllFilterRulesOnce().map { it.name }.toSet())
            assertFalse(dao.getRule(ruleId)!!.isEnabled)
        } finally {
            database.close()
        }
    }

    @Test
    fun backupMatchesOccurrencesPastTheExportLimitAndIgnoresUnrequestedMessages() {
        val first = com.example.data.local.SmsIdentity("+12025550140", "Example", 100L,
            Telephony.Sms.MESSAGE_TYPE_INBOX)
        val second = first.copy(body = "Another example")
        val stored = sequence {
            for (index in 1..100_001) yield(first.copy(date = 1_000L + index))
            yield(first)
            yield(first)
            yield(first)
            yield(second.copy(type = Telephony.Sms.MESSAGE_TYPE_SENT))
            yield(second)
        }
        assertEquals(mapOf(first to 2, second to 1),
            com.example.data.local.countRestoreMatches(mapOf(first to 2, second to 2), stored))
    }

    @Test
    fun catalogReclassificationPreservesRowsChangedAfterEvaluation() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, QuietBoxDatabase::class.java).build()
        try {
            val dao = database.quietBoxDao()
            val fixture = com.example.data.local.InboxMessageEntity(
                sender = "Sample", senderHandle = "2025550145", platform = "GOOGLE_MESSAGES", subject = "",
                body = "Synthetic message", priority = "NORMAL", matchedRuleId = null, matchedRuleName = null,
                filterReason = "Original reason", externalSmsId = 41L
            )
            val first = fixture.copy(id = dao.insertMessage(fixture))
            val neighbor = fixture.copy(externalSmsId = 42L)
            val second = neighbor.copy(id = dao.insertMessage(neighbor))
            val thirdFixture = fixture.copy(externalSmsId = 43L)
            val third = thirdFixture.copy(id = dao.insertMessage(thirdFixture))
            val matching = com.example.domain.FilterEvaluationResult(
                priority = com.example.domain.MessagePriority.SPAM, matchedRuleId = 4L,
                matchedRuleName = "Sample rule", reason = "Catalog match", blockedDuringFocus = false
            )
            dao.categorizeSmsMessages(listOf(second.id), "NORMAL", "Changed manually")
            dao.categorizeSmsMessages(listOf(third.id), "NORMAL", "New evidence")
            dao.applyCatalogClassifications(listOf(first, second, third).map {
                com.example.data.local.CatalogClassificationUpdate(it, matching)
            })
            assertEquals("Catalog match", dao.findIndexedMessage(41L)?.filterReason)
            assertEquals("Changed manually", dao.findIndexedMessage(42L)?.filterReason)
            assertEquals("New evidence", dao.findIndexedMessage(43L)?.filterReason)
        } finally {
            database.close()
        }
    }

    @Test
    fun blockingAnSmsTracksOneExactRuleAndKeepsTheMessageRecoverable() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, QuietBoxDatabase::class.java).build()
        try {
            val dao = database.quietBoxDao()
            val repository = com.example.data.local.QuietBoxRepository(
                dao, UserPreferencesRepository(context), com.example.util.LocalNotificationHelper(context), context
            )
            val fixture = com.example.data.local.InboxMessageEntity(
                sender = "Example", senderHandle = "2040", platform = "GOOGLE_MESSAGES", subject = "",
                body = "Fictional SMS", priority = "NORMAL", matchedRuleId = null, matchedRuleName = null,
                filterReason = "Original", externalSmsId = 41L
            )
            val selected = fixture.copy(id = dao.insertMessage(fixture))
            val other = fixture.copy(senderHandle = "12040", externalSmsId = 42L)
            dao.insertMessage(other)

            assertFalse(repository.blockSenderAndMarkBlocked(selected.copy(receivedAtMillis = selected.receivedAtMillis - 1)))
            assertTrue(repository.blockSenderAndMarkBlocked(selected))
            assertTrue(repository.blockSenderAndMarkBlocked(selected))
            val rule = dao.getAllFilterRulesOnce().single()
            assertEquals("EXACT_SENDER", rule.target)
            assertEquals(rule.id, dao.observeRuleChanges().first().single().ruleId)
            assertEquals(rule.id, dao.findIndexedMessage(41L)?.matchedRuleId)
            assertEquals("BLOCKED", dao.findIndexedMessage(41L)?.priority)
            assertEquals("NORMAL", dao.findIndexedMessage(42L)?.priority)
            val platform = com.example.domain.MessagePlatform.GOOGLE_MESSAGES
            val engine = com.example.domain.FilterEngine
            assertTrue(engine.matchesRule(rule, "Example", "۲۰۴۰", "", platform))
            assertFalse(engine.matchesRule(rule, "Example 2040", "12040", "", platform))
            repository.setRuleEnabled(rule.id, false)
            repository.categorizeSmsMessages(listOf(selected.id), com.example.domain.MessagePriority.NORMAL)
            assertEquals("NORMAL", dao.findIndexedMessage(41L)?.priority)
            assertNull(dao.findIndexedMessage(41L)?.matchedRuleId)
            assertEquals(fixture.body, dao.findIndexedMessage(41L)?.body)
        } finally {
            database.close()
        }
    }

    @Test
    fun ruleHistoryOnlyRollsBackTheCurrentRevision() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, QuietBoxDatabase::class.java).build()
        try {
            val dao = database.quietBoxDao()
            val id = dao.saveTrackedRule(com.example.data.local.FilterRuleEntity(name = "Sample rule",
                target = "KEYWORD", pattern = "synthetic example", action = "MARK_SPAM"))
            val added = checkNotNull(dao.latestRuleChange(id))
            dao.setTrackedRuleEnabled(id, false)
            assertFalse(dao.rollbackRuleChange(added))
            assertTrue(dao.rollbackRuleChange(checkNotNull(dao.latestRuleChange(id))))
            assertTrue(checkNotNull(dao.getRule(id)).isEnabled)
        } finally {
            database.close()
        }
    }

    @Test
    fun releaseV2MigrationPreservesMessagesRulesAndSessions() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "quietbox-v2-test.db"
        val path = context.getDatabasePath(name)
        path.parentFile?.mkdirs()
        val fixture = checkNotNull(javaClass.getResourceAsStream("/quietbox-v2.sql")).bufferedReader().use { it.readText() }
        SQLiteDatabase.openOrCreateDatabase(path, null).use { db ->
            fixture.split(';').map(String::trim).filter(String::isNotBlank).forEach(db::execSQL)
            db.version = 2
        }
        val database = Room.databaseBuilder(context, QuietBoxDatabase::class.java, name)
            .addMigrations(QuietBoxDatabase.MIGRATION_2_3, QuietBoxDatabase.MIGRATION_3_4, QuietBoxDatabase.MIGRATION_4_5).build()
        try {
            val dao = database.quietBoxDao()
            assertEquals("Persian SMS", dao.observeActiveMessages().first().single().body)
            assertEquals("old match", dao.getAllFilterRulesOnce().single { it.name == "My existing rule" }.pattern)
            assertEquals("Study", dao.observeFocusSessions().first().single().label)
        } finally {
            database.close()
            context.deleteDatabase(name)
        }
    }
}
