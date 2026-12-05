package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.domain.ChatOptions
import com.example.domain.ChatWallpaper
import com.example.ui.components.ChatWallpaperSettings
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChatWallpaperSettingsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun heartDoodlesCanBeSelectedAndChangedBack() {
        var options by mutableStateOf(ChatOptions())
        compose.setContent {
            MaterialTheme {
                Column { ChatWallpaperSettings(options) { options = it } }
            }
        }

        compose.onNodeWithText("Chat background").performClick()
        compose.onNodeWithText("Heart doodles").performClick()
        compose.onNodeWithText("Heart doodles").assertIsDisplayed()
        compose.onNodeWithText("Wallpaper preview").assertIsDisplayed()
        compose.runOnIdle { assertEquals(ChatWallpaper.HEART_DOODLES, options.wallpaper) }

        compose.onNodeWithText("Chat background").performClick()
        compose.onNodeWithText("None").performClick()
        compose.runOnIdle { assertEquals(ChatWallpaper.NONE, options.wallpaper) }
    }
}
