package com.example

import com.example.domain.ChatOptions
import com.example.domain.ChatWallpaper
import com.example.domain.MessageMetadata
import com.example.domain.MessageSearch
import com.example.domain.SearchMatch
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchAndMetadataTest {
    @Test
    fun searchesPersianEnglishAndMultipleDigitScripts() {
        val sms = "INVOICE كد پرداخت ۱۲۳"
        assertTrue(MessageSearch("invoice کد", SearchMatch.CONTAINS).matches(sms))
        assertTrue(MessageSearch("پرداخت ١٢٣", SearchMatch.CONTAINS).matches(sms))
        assertTrue(MessageSearch("123 invoice", SearchMatch.ALL_WORDS).matches(sms))
        assertFalse(MessageSearch("۱۲۴", SearchMatch.CONTAINS).matches(sms))
        assertTrue(MessageSearch("INVOICE", SearchMatch.REGEX).matches(sms))
        assertFalse(MessageSearch("(", SearchMatch.REGEX).valid)
    }

    @Test
    fun oldChatSettingsRetainWallpaperAndDefaultToOperator() {
        val old = Json.decodeFromString<ChatOptions>("""{"wallpaper":"GRADIENT","swipeReply":false}""")
        assertEquals(ChatWallpaper.GRADIENT, old.wallpaper)
        assertEquals(false, old.swipeReply)
        assertEquals(MessageMetadata.OPERATOR, old.messageMetadata)
        assertEquals("Irancell", old.messageMetadata.displayAddress("+98 935 345 6789"))
        assertEquals("MCI", old.messageMetadata.displayAddress("۰۹۱۲۳۴۵۶۷۸۹"))
        assertEquals("ExampleBank", old.messageMetadata.displayAddress("ExampleBank"))
        val changed = old.copy(messageMetadata = MessageMetadata.NUMBER)
        val reloaded = Json.decodeFromString<ChatOptions>(Json.encodeToString(changed))
        assertEquals("+98 935 345 6789", reloaded.messageMetadata.displayAddress("+98 935 345 6789"))
    }
}
