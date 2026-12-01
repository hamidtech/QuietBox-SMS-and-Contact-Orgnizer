package com.example

import com.example.domain.SmsReply
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SmsReplyTest {
    @Test
    fun `single matching excerpt links to the original`() {
        val quote = requireNotNull(SmsReply.parse(SmsReply.prefix("آدرس  را\nمی‌فرستی؟") + "بله"))
        assertEquals("آدرس را می‌فرستی؟", quote.excerpt)
        assertEquals("بله", quote.message)
        assertEquals("آدرس  را\nمی‌فرستی؟", SmsReply.target(quote, listOf("سلام", "آدرس  را\nمی‌فرستی؟")) { it })
    }

    @Test
    fun `duplicate quotes and plain text do not link to a guessed message`() {
        val quote = requireNotNull(SmsReply.parse("> Hello\nThanks"))
        assertNull(SmsReply.target(quote, listOf("Hello", " Hello ")) { it })
        assertNull(SmsReply.parse("> Hello\n"))
        assertEquals("a".repeat(47), SmsReply.excerpt("a".repeat(47) + "🙂"))
    }
}
