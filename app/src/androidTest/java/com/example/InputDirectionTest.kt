package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.ui.components.QuietBoxFormInput
import com.example.ui.components.QuietBoxMessageInput
import com.example.ui.components.QuietBoxSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InputDirectionTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun englishUiUsesPersianDirectionForSearchAndMultilineInput() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                MaterialTheme {
                    Column {
                        var query by remember { mutableStateOf("") }
                        var message by remember { mutableStateOf("") }
                        QuietBoxSearch(query, { query = it }, "Search", Modifier.fillMaxWidth())
                        QuietBoxMessageInput(message, { message = it }, "Message", "Compose", Modifier.fillMaxWidth())
                    }
                }
            }
        }

        val persian = "سلام SMS ۱۲۳"
        val english = "Hello پیام 123"
        editAndCheck("Search", persian, ResolvedTextDirection.Rtl)
        editAndCheck("Search", english, ResolvedTextDirection.Ltr)
        val layout = editAndCheck("Compose", "$persian\n$english", ResolvedTextDirection.Rtl)
        assertEquals(ResolvedTextDirection.Ltr, layout.getParagraphDirection(persian.length + 1))
        assertTrue(layout.getLineLeft(1) < 2f)
    }

    @Test
    fun persianUiUsesContentDirectionForNamesAndLtrForPhoneNumbers() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme {
                    Column {
                        var name by remember { mutableStateOf("") }
                        var phone by remember { mutableStateOf("") }
                        QuietBoxFormInput(name, { name = it }, "Name", Modifier.fillMaxWidth())
                        QuietBoxFormInput(phone, { phone = it }, "Phone", Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
                    }
                }
            }
        }

        editAndCheck("Name", "Name فارسی", ResolvedTextDirection.Ltr)
        editAndCheck("Name", "نام Persian", ResolvedTextDirection.Rtl)
        editAndCheck("Phone", "+۹۸۹۱۲۰۰۰۰۰۰۰", ResolvedTextDirection.Ltr)
    }

    private fun editAndCheck(label: String, text: String, direction: ResolvedTextDirection): TextLayoutResult {
        val input = compose.onNode(hasContentDescription(label) and hasSetTextAction())
        input.performTextReplacement(text)
        input.assertTextEquals(text)
        val results = mutableListOf<TextLayoutResult>()
        input.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        val layout = results.single()
        assertEquals(direction, layout.getParagraphDirection(0))
        if (direction == ResolvedTextDirection.Rtl) {
            assertTrue(layout.size.width - layout.getLineRight(0) < 2f)
        } else {
            assertTrue(layout.getLineLeft(0) < 2f)
        }
        return layout
    }
}
