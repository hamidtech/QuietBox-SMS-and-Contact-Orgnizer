package com.example

import com.example.domain.MessageSearch
import com.example.domain.SearchMatch
import org.junit.Assert.*
import org.junit.Test

class MessageSearchHighlightTest {
    @Test fun normalizedPersianLettersKeepSourceOffsets() {
        val source = "پیام بانك ملی"
        val ranges = MessageSearch("بانک", SearchMatch.CONTAINS).highlightRanges(source)
        assertEquals(listOf("بانك"), ranges.map { source.substring(it) })
    }

    @Test fun safeRegexMatchesOnlyNonemptySpans() {
        val source = "OTP: 123456"
        assertEquals(listOf("123456"), MessageSearch("[0-9]{6}", SearchMatch.REGEX)
            .highlightRanges(source).map { source.substring(it) })
        assertTrue(MessageSearch("[", SearchMatch.REGEX).highlightRanges(source).isEmpty())
    }
}
