package com.example

import com.example.data.sms.SmsSchedule
import org.junit.Assert.*
import org.junit.Test

class ScheduledDeadlineTest {
    @Test fun ordinaryDispatchToleranceDoesNotAuthorizeLateSend() {
        val due = 100000L
        assertFalse(SmsSchedule.missedDeadline(due, due - 1))
        assertFalse(SmsSchedule.missedDeadline(due, due + SmsSchedule.DISPATCH_TOLERANCE_MILLIS))
        assertTrue(SmsSchedule.missedDeadline(due, due + SmsSchedule.DISPATCH_TOLERANCE_MILLIS + 1))
    }

    @Test fun missedAtBootRequiresExplicitAction() {
        assertTrue(SmsSchedule.missedDeadline(1000L, 1000L, afterBoot = true))
        assertFalse(SmsSchedule.missedDeadline(1001L, 1000L, afterBoot = true))
    }
}
