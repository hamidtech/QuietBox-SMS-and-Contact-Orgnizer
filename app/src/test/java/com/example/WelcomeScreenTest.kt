package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.airbnb.lottie.LottieCompositionFactory
import com.example.data.local.UserPreferencesRepository
import com.example.ui.screens.WelcomeFeature
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WelcomeScreenTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `fresh installation is offered the introduction once`() = runBlocking {
        val repository = UserPreferencesRepository(context)
        assertFalse(repository.welcomeCompleted.first())

        // Both Skip and Get started use the same persisted completion state.
        repository.completeWelcome()
        assertTrue(UserPreferencesRepository(context).welcomeCompleted.first())
    }

    @Test
    fun `an existing user does not see the introduction after updating`() = runBlocking {
        val repository = UserPreferencesRepository(context)
        repository.rememberLastTab("INBOX")
        assertTrue(UserPreferencesRepository(context).welcomeCompleted.first())
    }

    @Test
    fun `feature registry has stable unique identities and decodable bundled animations`() {
        val features = WelcomeFeature.entries
        assertEquals(listOf("conversations", "cleanup", "contacts", "categories", "smart-inbox", "privacy"), features.map { it.id })
        assertEquals(3, features.count { it.animation != null })
        for (feature in features) {
            assertTrue(context.getString(feature.title).isNotBlank())
            assertTrue(context.getString(feature.description).isNotBlank())
            val animation = feature.animation ?: continue
            val parsed = LottieCompositionFactory.fromRawResSync(context, animation)
            assertTrue("Animation ${feature.id}: ${parsed.exception}", parsed.value != null)
        }
    }
}
