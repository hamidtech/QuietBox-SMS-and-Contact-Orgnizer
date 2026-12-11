package com.example

import com.example.data.local.FilterRuleEntity
import com.example.data.sms.isKnownNotificationSender
import com.example.domain.CategoryColor
import com.example.domain.CategoryMove
import com.example.domain.ConversationOrganization
import com.example.domain.RuleAction
import com.example.domain.RuleTarget
import com.example.domain.SmsCategory
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KnownNotificationSenderTest {
    private val category = SmsCategory("custom", "Custom", CategoryColor.BLUE,
        keywords = listOf("payment"), senders = listOf("09120000000"),
        senderPrefixes = listOf("3000"))

    private fun known(
        sender: String,
        organization: ConversationOrganization = ConversationOrganization(),
        allowed: List<String> = emptyList(),
        rules: List<FilterRuleEntity> = emptyList(),
        directory: Boolean = false,
        receivedAt: Long = 100
    ) = isKnownNotificationSender(sender, receivedAt, organization, listOf(category),
        allowed, rules, directory, now = 200)

    private fun rule(target: RuleTarget, pattern: String, enabled: Boolean = true,
        regex: Boolean = false, time: Long = 0) = FilterRuleEntity(
        name = "Fixture", target = target.name, pattern = pattern,
        isEnabled = enabled, isRegex = regex,
        action = RuleAction.PRIORITIZE_URGENT.name, createdAtMillis = time
    )

    @Test
    fun exactIdentityAndAllowlistSuppressUnsolicitedSuggestion() {
        assertTrue(known("+989120000000"))
        assertTrue(known("SERVICE", directory = true))
        assertTrue(known("09120000001", allowed = listOf("+989120000001")))
    }

    @Test
    fun manualAssignmentUsesExistingCategoryAndScope() {
        assertTrue(known("09120000001", ConversationOrganization(
            categorySenderRules = mapOf("09120000001" to "custom"))))
        assertFalse(known("09120000001", ConversationOrganization(
            categorySenderRules = mapOf("09120000001" to "removed"))))
        val historical = ConversationOrganization(categoryMoves =
            mapOf("09120000001" to CategoryMove("custom", 100)))
        assertTrue(known("09120000001", historical, receivedAt = 100))
        assertFalse(known("09120000001", historical, receivedAt = 101))
    }

    @Test
    fun broadOrKeywordOnlyEvidenceDoesNotEstablishIdentity() {
        assertFalse(known("30001234"))
        assertFalse(known("09120000001", rules = listOf(
            rule(RuleTarget.KEYWORD, "09120000001"),
            rule(RuleTarget.SENDER, "0912"),
            rule(RuleTarget.SENDER, "09120000001", regex = true))))
    }

    @Test
    fun onlyActiveExactSenderRuleIsTrusted() {
        val sender = "09120000001"
        assertTrue(known(sender, rules = listOf(rule(RuleTarget.EXACT_SENDER, sender))))
        assertTrue(known(sender, rules = listOf(rule(RuleTarget.SENDER, "12345; $sender"))))
        assertFalse(known(sender, rules = listOf(
            rule(RuleTarget.EXACT_SENDER, sender, enabled = false),
            rule(RuleTarget.EXACT_SENDER, sender, time = 201))))
    }
}
