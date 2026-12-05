package com.example

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.then
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.ui.screens.QaChecklist
import org.junit.Rule
import org.junit.Test

class QaChecklistUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun compactPhoneAtLargeText() = verifyLayout(320, 640, 1.5f)
    @Test fun largePhone() = verifyLayout(480, 900, 1f)
    @Test fun landscapePhone() = verifyLayout(700, 360, 1f)
    @Test fun tablet() = verifyLayout(800, 1100, 1f)

    @Test
    fun resultsSurviveUiRestorationAndAreIsolatedByProfile() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) { QaChecklist() }
            }
        }

        fun result(label: String) =
            compose.onNode(hasText(label) and hasAnyAncestor(hasTestTag("qa-setup.welcome")))

        fun selectProfile(from: String, to: String) {
            compose.onNodeWithText(from, substring = false).performScrollTo().performClick()
            compose.onNodeWithText(to, substring = false).performClick()
        }

        selectProfile("This device", "Compact phone")
        result("Pass").performScrollTo().performClick().assertIsSelected()
        restoration.emulateSavedInstanceStateRestore()
        result("Pass").performScrollTo().assertIsSelected()

        selectProfile("Compact phone", "Large phone")
        result("Pending").performScrollTo().performClick().assertIsSelected()
        selectProfile("Large phone", "Compact phone")
        result("Pass").performScrollTo().assertIsSelected()
        result("Pending").performClick()
    }

    private fun verifyLayout(width: Int, height: Int, fontScale: Float) {
        compose.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(width.dp, height.dp)) then
                    DeviceConfigurationOverride.FontScale(fontScale)
            ) {
                MaterialTheme {
                    Column(Modifier.verticalScroll(rememberScrollState())) { QaChecklist() }
                }
            }
        }
        compose.onNodeWithText("UI and accessibility", substring = false).performScrollTo().performClick()
        compose.onNodeWithText("Repeat the main flows in Persian RTL", substring = true)
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("This device", substring = false).performScrollTo().performClick()
        compose.onNodeWithText("Large phone", substring = false).performClick()
        compose.onNodeWithText("Large phone", substring = false).assertIsDisplayed()
    }
}
