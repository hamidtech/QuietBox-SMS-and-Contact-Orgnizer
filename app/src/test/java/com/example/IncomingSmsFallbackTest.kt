package com.example

import com.example.data.local.shouldNotifyIncomingSms
import com.example.data.sms.incomingNotificationDecision
import com.example.data.sms.optionalIncomingStep
import com.example.domain.FilterEvaluationResult
import com.example.domain.MessagePriority
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class IncomingSmsFallbackTest {
    @Test
    fun successfulStepPreservesClassification() = runBlocking {
        val known = FilterEvaluationResult(MessagePriority.BLOCKED, 1L, "Rule", "Explicit block", false)
        val actual = optionalIncomingStep(1000) { known }
        assertSame(known, actual)
        assertSame(known, incomingNotificationDecision(actual))
        assertFalse(shouldNotifyIncomingSms(incomingNotificationDecision(actual)))
    }

    @Test
    fun classifierExceptionUsesNormalNotificationDecision() = runBlocking {
        val actual = optionalIncomingStep<FilterEvaluationResult>(1000) {
            throw IllegalStateException("synthetic classifier failure")
        }
        assertNull(actual)
        val fallback = incomingNotificationDecision(actual)
        assertEquals(MessagePriority.NORMAL, fallback.priority)
        assertNull(fallback.matchedRuleId)
        assertTrue(shouldNotifyIncomingSms(fallback))
    }

    @Test
    fun classifierTimeoutUsesNormalNotificationDecision() = runBlocking {
        val actual = optionalIncomingStep(20) {
            delay(10_000)
            FilterEvaluationResult(MessagePriority.NORMAL, null, null, "Normal", false)
        }
        assertNull(actual)
        assertTrue(shouldNotifyIncomingSms(incomingNotificationDecision(actual)))
    }

    @Test
    fun knownQuietDecisionsAreIneligibleForNotificationFallback() {
        for (priority in listOf(MessagePriority.BLOCKED, MessagePriority.DIGEST, MessagePriority.SPAM)) {
            val decision = incomingNotificationDecision(FilterEvaluationResult(priority, 1L, "Explicit rule",
                "Matched explicit rule", false))
            assertFalse(shouldNotifyIncomingSms(decision))
        }
        assertTrue(shouldNotifyIncomingSms(incomingNotificationDecision(null)))
    }

    @Test
    fun cancellationIsNotConvertedToFallback() = runBlocking {
        val cancelled = CancellationException("synthetic parent cancellation")
        val caught = try {
            optionalIncomingStep<Unit>(1000) { throw cancelled }
            null
        } catch (error: CancellationException) {
            error
        }
        // Coroutine stack-trace recovery may copy the exception instance.
        assertEquals(cancelled.message, caught?.message)
    }
}
