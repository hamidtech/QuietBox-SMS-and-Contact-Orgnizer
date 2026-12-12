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

}
