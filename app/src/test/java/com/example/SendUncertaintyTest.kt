package com.example

import android.provider.Telephony
import com.example.data.sms.DeviceSmsMessage
import org.junit.Assert.*
import org.junit.Test

class SendUncertaintyTest {
    @Test fun outboxBecomesUnknownNotFailed() {
        val row = DeviceSmsMessage(1L, "Fixture", 1000L,
            Telephony.Sms.MESSAGE_TYPE_OUTBOX, "15550100101", true)
        assertFalse(row.isSendUnknown(120999L))
        assertTrue(row.isSendUnknown(121000L))
        assertFalse(row.isFailed)
        assertFalse(row.copy(type = Telephony.Sms.MESSAGE_TYPE_SENT).isSendUnknown(999999L))
        assertFalse(row.copy(type = Telephony.Sms.MESSAGE_TYPE_INBOX).isSendUnknown(999999L))
    }
}
