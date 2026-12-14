package com.example
import com.example.data.local.FilterRuleEntity
import com.example.data.local.InboxMessageEntity
import com.example.domain.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
class RuleSimulatorTest {
    @Test fun overlapIsReportedWithoutChangingRulePrecedence() = runBlocking {
        val candidate = FilterRuleEntity(name = "Block promo", target = RuleTarget.KEYWORD.name,
            pattern = "promo", action = RuleAction.BLOCK_DROP.name)
        val urgent = candidate.copy(id = 1, name = "Urgent", action = RuleAction.PRIORITIZE_URGENT.name)
        val disabled = urgent.copy(id = 2, name = "Disabled", isEnabled = false)
        val sms = InboxMessageEntity(sender = "A", senderHandle = "123", platform = MessagePlatform.GOOGLE_MESSAGES.name,
            subject = "", body = "promo", priority = MessagePriority.NORMAL.name,
            matchedRuleId = null, matchedRuleName = null, filterReason = "")
        val result = RuleSimulator.simulate(candidate, listOf(sms, sms.copy(body = "Hello")), listOf(urgent, disabled))
        assertEquals(1, result.matched)
        assertEquals(listOf("Urgent"), result.conflicts.map { it.name })
        assertEquals(RuleSimulationChanges(disposition = 1, category = 0, urgency = 1), result.changes)
        assertEquals(MessagePriority.NORMAL.name, sms.priority)
    }
}
