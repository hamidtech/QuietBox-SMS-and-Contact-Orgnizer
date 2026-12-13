package com.example

import android.content.Intent
import com.example.ui.components.smsBodyLinks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SmsBodyLinksTest {
    @Test
    fun `routes message links using type-specific implicit intents`() {
        val body = "Email test@example.com or call +1 415-555-2671. Visit https://example.org/help."
        val links = smsBodyLinks(body)
        val email = links.single { it.uri.scheme == "mailto" }
        val call = links.single { it.uri.scheme == "tel" }
        val web = links.single { it.uri.scheme == "https" }
        assertEquals("test@example.com", body.substring(email.start, email.end))
        assertEquals(Intent.ACTION_SENDTO, email.intent().action)
        assertEquals(Intent.ACTION_DIAL, call.intent().action)
        assertEquals(Intent.ACTION_VIEW, web.intent().action)
        assertEquals("https://example.org/help", web.uri.toString())
    }

    @Test
    fun `links coordinates and avoids linking a location fragment inside a web URL`() {
        val links = smsBodyLinks("Meet at 35.7001, 51.4001. See geo:0,0?q=Example or https://example.org/35.7,51.4")
        assertEquals(2, links.count { it.uri.scheme == "geo" })
        assertEquals(1, links.count { it.uri.scheme == "https" })
        assertTrue(links.filter { it.uri.scheme == "geo" }.all { it.intent().action == Intent.ACTION_VIEW })
        assertFalse(smsBodyLinks("No point: 99.1234, 190.4321").any { it.uri.scheme == "geo" })
    }
}
