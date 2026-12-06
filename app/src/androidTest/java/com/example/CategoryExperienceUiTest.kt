package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.data.local.CategoryNavigationState
import com.example.domain.CategoryHierarchy
import com.example.domain.CategoryNode
import com.example.ui.screens.CategoryExplorer
import com.example.ui.screens.CategoryPicker
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CategoryExperienceUiTest {
    @get:Rule val compose = createComposeRule()

    private val hierarchy = CategoryHierarchy(
        (0..5).map { index ->
            CategoryNode(
                id = "node-$index",
                parentId = if (index == 0) null else "node-${index - 1}",
                displayName = if (index == 5) "Deep services" else "Level $index"
            )
        }
    )

    @Test
    fun pickerFindsADeepNodeAndRestoresSelectionInRtl() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            var selection by rememberSaveable { mutableStateOf<String?>(null) }
            MaterialTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    CategoryPicker(hierarchy, CategoryNavigationState(), selection, emptyMap(),
                        onDismiss = {}, onChoose = { selection = it })
                }
            }
        }

        compose.onNode(hasSetTextAction()).performTextReplacement("Deep services")
        val selectableResult = hasText("Deep services") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)
        compose.onNode(selectableResult).performClick().assertIsSelected()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNode(selectableResult).assertIsSelected()
    }

    @Test
    fun explorerCanPinHideAndResetWithoutDeletingTheCategory() {
        var state by mutableStateOf(CategoryNavigationState())
        compose.setContent {
            MaterialTheme {
                CategoryExplorer(hierarchy, state, emptyMap(), parent = "node-5",
                    onParent = {}, onBack = {}, onChoose = {}, onSmartViews = {}, onManage = {}, onPolicy = {},
                    update = { state = it(state) })
            }
        }
        compose.onNodeWithText("Options for this category").performClick()
        compose.onNodeWithText("Pin", substring = false).performClick()
        compose.onNodeWithText("Hide from navigation").performClick()
        compose.runOnIdle {
            assertEquals(listOf("node-5"), state.preferences.pinned)
            assertEquals(setOf("node-5"), state.preferences.hidden)
        }
        compose.onNodeWithText("Reset category display").performClick()
        compose.runOnIdle {
            assertEquals(CategoryNavigationState(), state)
            assertEquals("Deep services", hierarchy.node("node-5")?.displayName)
        }
    }
}
