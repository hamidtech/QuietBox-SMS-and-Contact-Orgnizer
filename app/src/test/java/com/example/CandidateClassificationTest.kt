package com.example

import com.example.data.local.FilterRuleEntity
import com.example.data.local.InboxMessageEntity
import com.example.data.local.SpamFeedback
import com.example.domain.CandidateClassification
import com.example.domain.CategoryColor
import com.example.domain.FilterEngine
import com.example.domain.MessagePlatform
import com.example.domain.MessagePriority
import com.example.domain.PersianSpamModel
import com.example.domain.RuleAction
import com.example.domain.RuleTarget
import com.example.domain.SmsCategory
import com.example.ui.ConversationIndex
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CandidateClassificationTest {
    @Test
    fun keywordReviewRequiresSpecificTermsAndMatchesWholeWords() {
        val body = "برای شما تخفیف ویژه پوشاک"
        assertFalse(CandidateClassification.validKeywords(listOf("برای"), body))
        assertFalse(CandidateClassification.validKeywords(listOf("صندوق ویژه"), body))
        assertTrue(CandidateClassification.validKeywords(listOf("تخفیف", "پوشاک"), body))
        assertTrue(CandidateClassification.matchesKeywords("تخفیف|پوشاک", body))
        assertFalse(CandidateClassification.matchesKeywords("تخفیف|پوش", body))
    }

    @Test
    fun senderRulesRespectIranianNumberVariantsAndUndoWindow() {
        val rule = FilterRuleEntity(name = CandidateClassification.categoryRule("spam", "test"),
            target = RuleTarget.EXACT_SENDER.name, pattern = "09121234567",
            action = RuleAction.MARK_SPAM.name, createdAtMillis = System.currentTimeMillis() + 60_000)
        fun evaluate(address: String, rule: FilterRuleEntity) = FilterEngine.evaluate(
            address, address, "", "Offer", MessagePlatform.GOOGLE_MESSAGES, listOf(rule), false, false, true, emptySet()
        ).priority
        assertEquals(MessagePriority.NORMAL, evaluate("+989121234567", rule))
        val active = rule.copy(createdAtMillis = 1L)
        assertEquals(MessagePriority.SPAM, evaluate("+989121234567", active))
        assertEquals(MessagePriority.NORMAL, evaluate("00989121234568", active))
    }

    @Test
    fun mixedThreadsKeepValidMessagesAndExcludeConfirmedSpamFromInboxSearchAndCounts() = runBlocking {
        val category = SmsCategory("service", "Services", CategoryColor.BLUE, senders = listOf("300123"))
        fun sms(id: Long, address: String, body: String, priority: MessagePriority, reason: String) = InboxMessageEntity(
            sender = address, senderHandle = address, platform = MessagePlatform.GOOGLE_MESSAGES.name, subject = "",
            body = body, priority = priority.name, matchedRuleId = null, matchedRuleName = null, filterReason = reason,
            externalSmsId = id, receivedAtMillis = id
        )
        val legitimate = sms(1, "300123", "Scheduled appointment", MessagePriority.NORMAL, "")
        val spam = sms(2, "300123", "Confirmed advertising", MessagePriority.SPAM, "User rule")
        val spamOnly = sms(3, "500456", "Unsolicited offer", MessagePriority.SPAM, "User rule")
        val suspect = sms(4, "100789", "Uncertain message", MessagePriority.SPAM, PersianSpamModel.FLAG_REASON)
        val index = ConversationIndex.build(listOf(legitimate, spam, spamOnly, suspect), emptyList(), emptyList(), listOf(category))
        assertEquals(setOf("300123", "100789"), index.previews(null).map { it.address }.toSet())
        assertEquals(listOf("Scheduled appointment"), index.previews("service").map { it.body })
        assertEquals(1, index.previews(null).first { it.address == "300123" }.unreadCount)
        assertTrue(index.search(null, "advertising").isEmpty())
        assertEquals(setOf("300123", "500456"), index.previews("spam").map { it.address }.toSet())
        assertTrue(index.previews("spam").none { it.unread })
    }

    @Test
    fun savedReviewRulesDistinguishSpamFromInboxCategories() {
        val sender = FilterRuleEntity(
            name = CandidateClassification.categoryRule("spam", "review"), target = RuleTarget.EXACT_SENDER.name,
            pattern = "300123", action = RuleAction.MARK_SPAM.name
        )
        assertEquals(listOf("300123"), CandidateClassification.savedRule(sender)?.terms)
        assertNull(CandidateClassification.savedRule(sender)?.categoryId)
        val category = sender.copy(
            name = CandidateClassification.categoryRule("service", "review"), target = RuleTarget.KEYWORDS_ALL.name,
            pattern = "appointment|reminder", action = RuleAction.ASSIGN_CATEGORY.name
        )
        assertEquals("service", CandidateClassification.savedRule(category)?.categoryId)
        assertEquals(listOf("appointment", "reminder"), CandidateClassification.savedRule(category)?.terms)
        assertNull(CandidateClassification.savedRule(sender.copy(name = "Custom sender rule")))
        assertNull(CandidateClassification.savedRule(category.copy(action = RuleAction.MARK_SPAM.name)))
    }

    @Test
    fun recordedFeedbackCountsAndCanChangeAnEligibleModelDecision() = runBlocking {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val database = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.QuietBoxDatabase::class.java).build()
        try {
            val dao = database.quietBoxDao()
            val body = "مهلت استفاده از جشنواره تنها تا امشب؛ برای خرید به لینک برو"
            val model = requireNotNull(PersianSpamModel.load(context))
            val features = model.feedbackFeatures(body)
            assertTrue(features.isNotBlank())
            assertTrue(model.isSpam(body, dao.getSpamFeedback()))
            repeat(20) { id -> dao.updateSpamFeedback(SpamFeedback(id.toLong(), features, false, id.toLong())) }
            val feedback = dao.getSpamFeedback()
            assertFalse(model.isSpam(body, feedback))
            assertEquals(20, dao.observeSpamFeedbackCounts().first().clean)
            dao.updateSpamFeedback(SpamFeedback(0L, features, true, 21L))
            val counts = dao.observeSpamFeedbackCounts().first()
            assertEquals(19, counts.clean)
            assertEquals(1, counts.spam)
        } finally {
            database.close()
        }
    }

    @Test
    fun undoRemovesOnlyTheUnmodifiedRuleCreatedForThatMessage() = runBlocking {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val database = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.local.QuietBoxDatabase::class.java).build()
        try {
            val dao = database.quietBoxDao()
            val message = InboxMessageEntity(sender = "Test", senderHandle = "300123",
                platform = MessagePlatform.GOOGLE_MESSAGES.name, subject = "", body = "Specific offer",
                priority = MessagePriority.NORMAL.name, matchedRuleId = null, matchedRuleName = null,
                filterReason = "Original", externalSmsId = 1L)
            dao.insertMessage(message)
            dao.insertMessage(message.copy(externalSmsId = 2L))
            val rule = FilterRuleEntity(name = CandidateClassification.categoryRule("spam", "transaction"),
                target = RuleTarget.EXACT_SENDER.name, pattern = "300123",
                action = RuleAction.MARK_SPAM.name, createdAtMillis = 12L)
            val operationRuleId = dao.insertRule(rule)
            val independentRuleId = dao.insertRule(rule.copy(name = "Independent existing rule"))
            val reason = "${CandidateClassification.MANUAL_PREFIX}spam:transaction"
            assertEquals(1, dao.applyCandidateReview(1L, "Original", MessagePriority.SPAM.name,
                reason, true, operationRuleId, rule.name))
            assertTrue(requireNotNull(dao.findIndexedMessage(1L)).isRead)
            assertFalse(requireNotNull(dao.findIndexedMessage(2L)).isRead)
            assertEquals(0, dao.applyCandidateReview(2L, reason, MessagePriority.NORMAL.name,
                "Original", false, null, null))
            assertEquals(1, dao.removeCandidateRule(rule.name, rule.target, rule.pattern, rule.action, rule.createdAtMillis))
            assertEquals(listOf(independentRuleId), dao.getAllFilterRulesOnce().map { it.id })
            assertEquals(1, dao.applyCandidateReview(1L, reason, MessagePriority.NORMAL.name,
                "Original", false, null, null))
            assertFalse(requireNotNull(dao.findIndexedMessage(1L)).isRead)
        } finally {
            database.close()
        }
    }
}
