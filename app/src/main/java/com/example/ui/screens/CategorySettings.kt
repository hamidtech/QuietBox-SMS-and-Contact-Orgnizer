package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.domain.CategoryColor
import com.example.domain.SmsCategory
import java.util.UUID

@Composable
fun CategorySettings(
    categories: List<SmsCategory>,
    onSave: (SmsCategory) -> Unit,
    onRemove: (String) -> Unit,
    onRestore: () -> Unit
) {
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var restore by rememberSaveable { mutableStateOf(false) }
    Button(onClick = { editingId = "" }) { Text("Add category") }
    categories.forEach { category ->
        val summary = if (category.senderOnly) "Sender only · ${category.senders.size} senders · ${category.color.label}"
            else "${category.keywords.size} keywords · ${category.senders.size} senders · ${category.color.label}"
        SettingsLink(category.name, summary) {
            editingId = category.id
        }
    }
    HorizontalDivider()
    TextButton(onClick = { restore = true }) { Text("Restore defaults") }
    val id = editingId
    if (id != null) CategoryEditor(
        category = categories.firstOrNull { it.id == id },
        onDismiss = { editingId = null },
        onSave = { onSave(it); editingId = null },
        onDelete = { onRemove(it); editingId = null }
    )
    if (restore) AlertDialog(
        onDismissRequest = { restore = false },
        title = { Text("Restore default categories?") },
        text = { Text("Your custom categories and edits will be replaced with QuietBox’s defaults.") },
        confirmButton = { TextButton(onClick = { restore = false; onRestore() }) { Text("Restore") } },
        dismissButton = { TextButton(onClick = { restore = false }) { Text("Cancel") } }
    )
}

@Composable
private fun CategoryEditor(
    category: SmsCategory?,
    onDismiss: () -> Unit,
    onSave: (SmsCategory) -> Unit,
    onDelete: (String) -> Unit
) {
    val senderOnly = category?.senderOnly == true
    var name by rememberSaveable(category?.id) { mutableStateOf(category?.name.orEmpty()) }
    var keywords by rememberSaveable(category?.id) { mutableStateOf(category?.keywords?.joinToString("\n").orEmpty()) }
    var senders by rememberSaveable(category?.id) { mutableStateOf(category?.senders?.joinToString("\n").orEmpty()) }
    var color by rememberSaveable(category?.id) { mutableStateOf(category?.color ?: CategoryColor.BLUE) }
    var colors by rememberSaveable { mutableStateOf(false) }
    fun entries(text: String) = text.split(',', '،', '\n').map(String::trim).filter(String::isNotBlank).distinct()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (category == null) "New category" else "Edit category") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                if (!senderOnly) OutlinedTextField(keywords, { keywords = it }, label = { Text("Keywords") }, minLines = 2, maxLines = 4)
                OutlinedTextField(senders, { senders = it }, label = { Text("Sender numbers or IDs") }, minLines = 2, maxLines = 4)
                Text(
                    if (senderOnly) "This category uses the exact sender shown on the SMS. Separate entries by comma or new line."
                    else "Separate entries by comma or new line. Sender numbers and IDs are matched as a whole.",
                    style = MaterialTheme.typography.bodySmall)
                Box {
                    SettingsLink("Color", color.label) { colors = true }
                    DropdownMenu(colors, onDismissRequest = { colors = false }) {
                        CategoryColor.entries.forEach { option ->
                            DropdownMenuItem(text = { Text(option.label) }, onClick = { color = option; colors = false })
                        }
                    }
                }
                if (category != null) TextButton(onClick = { onDelete(category.id) }) {
                    Text("Delete category", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && ((!senderOnly && entries(keywords).isNotEmpty()) || entries(senders).isNotEmpty()),
                onClick = {
                    onSave(SmsCategory(category?.id ?: UUID.randomUUID().toString(), name.trim(), color, if (senderOnly) emptyList() else entries(keywords), entries(senders)))
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun categoryChipColors(color: CategoryColor): SelectableChipColors {
    val dark = MaterialTheme.colorScheme.surface.luminance() < .3f
    val container = Color(if (dark) color.dark else color.light)
    val ink = if (dark) Color(0xFFF5F2F7) else Color(0xFF1B2028)
    return FilterChipDefaults.filterChipColors(
        containerColor = container,
        labelColor = ink,
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
    )
}
