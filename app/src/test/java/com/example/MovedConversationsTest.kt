package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.privacy.MovedContact
import com.example.data.privacy.MovedConversations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MovedConversationsTest {
    @Test
    fun overlappingContactsKeepEveryNumberAndRestoreTogether() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = MovedConversations(context)
        assertTrue(store.add(MovedContact("Nima", listOf("09121234567", "09351234567"))))
        assertTrue(store.add(MovedContact("Nima", listOf("+989121234567", "09191234567"))))
        val reloaded = MovedConversations(context)
        assertEquals(3, reloaded.contacts().single().addresses.size)
        assertTrue(reloaded.contains("00989121234567"))
        assertTrue(reloaded.contains("09351234567"))
        assertTrue(reloaded.contains("09191234567"))
        assertFalse(reloaded.contains("09361234567"))
        assertTrue(reloaded.restore(reloaded.contacts().toSet()))
        assertTrue(MovedConversations(context).contacts().isEmpty())
    }
}
