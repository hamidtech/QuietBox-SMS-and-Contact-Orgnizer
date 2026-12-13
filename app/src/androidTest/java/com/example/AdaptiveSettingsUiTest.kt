package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.ui.screens.SettingsHome
import com.example.ui.screens.SettingsSection
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AdaptiveSettingsUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun compactPhoneAtLargeText() = verifyLayout(320, 640, 1.5f)
    @Test fun largePhone() = verifyLayout(480, 900, 1f)
    @Test fun landscapePhone() = verifyLayout(700, 360, 1f)
    @Test fun tablet() = verifyLayout(800, 1100, 1f)

    @Test
    fun settingsSearchSurvivesRestoration() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MaterialTheme { SettingsHome(onOpen = {}, onBack = {}, onWelcome = {}) }
        }

        compose.onNodeWithText("Search settings").performTextInput("backup")
        compose.onNodeWithText("Local backup").assertIsDisplayed()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("backup").assertIsDisplayed()
        compose.onNodeWithText("Local backup").assertIsDisplayed()
        compose.onNodeWithText("QA checklist").assertDoesNotExist()
    }

    private fun verifyLayout(width: Int, height: Int, fontScale: Float) {
        var opened: SettingsSection? = null
        compose.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(width.dp, height.dp)) then
                    DeviceConfigurationOverride.FontScale(fontScale)
            ) {
                MaterialTheme { SettingsHome(onOpen = { opened = it }, onBack = {}, onWelcome = {}) }
            }
        }

        compose.onNodeWithText("Settings").assertIsDisplayed()
        compose.onNodeWithText("Local backup").performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(SettingsSection.BACKUP, opened) }
        compose.onNodeWithText("Search settings").assertIsDisplayed()
    }
}
