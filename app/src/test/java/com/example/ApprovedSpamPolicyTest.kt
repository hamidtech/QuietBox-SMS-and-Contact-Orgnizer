package com.example

import com.example.data.local.FilterRuleEntity
import com.example.data.sms.WeeklySpamReview
import com.example.domain.FilterEngine
import com.example.domain.MessagePlatform
import com.example.domain.MessagePriority
import com.example.domain.RuleAction
import com.example.domain.RuleTarget
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test

class ApprovedSpamPolicyTest {
    @Test fun explicitSpamWinsAgainstAllowAndUrgent() {
        val sender = "2025550145"
        val rule = FilterRuleEntity(id = 1, name = "Synthetic sender rule", target = RuleTarget.EXACT_SENDER.name,
            pattern = sender, action = RuleAction.MARK_SPAM.name)
        val urgent = rule.copy(id = 2, action = RuleAction.PRIORITIZE_URGENT.name)
        val allow = rule.copy(id = 3, action = RuleAction.ALLOW_SENDER.name)
        val result = FilterEngine.evaluate("Sample", sender, "", "Sample text", MessagePlatform.GOOGLE_MESSAGES,
            listOf(urgent, allow, rule), true, true, true, emptySet())
        assertEquals(MessagePriority.SPAM, result.priority)
        assertEquals(rule.id, result.matchedRuleId)
        assertFalse(result.urgentAlert)
    }

    @Test fun initialWeeklyReviewLooksBackThirtyDays() {
        val now = TimeUnit.DAYS.toMillis(100)
        assertEquals(TimeUnit.DAYS.toMillis(70), WeeklySpamReview.initialSince(now))
        assertEquals(0L, WeeklySpamReview.initialSince(TimeUnit.DAYS.toMillis(7)))
    }
}
