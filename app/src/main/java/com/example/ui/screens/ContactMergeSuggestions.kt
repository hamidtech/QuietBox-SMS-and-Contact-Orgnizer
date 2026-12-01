package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.sms.DeviceSms
import com.example.domain.DeviceContact
import com.example.domain.normalizedSmsWords
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private data class ContactMatch(val first: DeviceContact, val second: DeviceContact, val reasons: Set<String>)

private fun matches(contacts: List<DeviceContact>): List<ContactMatch> {
    val groups = mutableMapOf<Pair<String, String>, MutableList<DeviceContact>>()
    contacts.filter { it.primaryRawContactId != null }.forEach { contact ->
        fun add(reason: String, values: List<String>) {
            values.filter(String::isNotBlank).distinct().forEach { value ->
                groups.getOrPut(reason to value, ::ArrayList).add(contact)
            }
        }
        add("Phone", contact.phones.filter(DeviceSms::canSendTo).map(DeviceSms::numberKey))
        add("Email", contact.emails.map { it.trim().lowercase(Locale.ROOT) })
        add("Name", listOf(normalizedSmsWords(contact.displayName).takeIf { it.any(Char::isLetter) }.orEmpty()))
    }
    val results = linkedMapOf<Pair<Long, Long>, ContactMatch>()
    groups.entries.forEach { (key, contacts) ->
        // A very common name shouldn't generate a quadratic suggestion list.
        contacts.zipWithNext().forEach { (first, second) ->
            val id = minOf(first.id, second.id) to maxOf(first.id, second.id)
            val previous = results[id]
            results[id] = ContactMatch(first, second, previous?.reasons.orEmpty() + key.first)
        }
    }
    return results.values.sortedBy { "Phone" !in it.reasons && "Email" !in it.reasons }
}

@Composable
internal fun ContactMergeSuggestions(
    contacts: List<DeviceContact>, writable: Boolean, onRequestWrite: () -> Unit,
    onLink: (DeviceContact, DeviceContact) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    var review by remember { mutableStateOf<ContactMatch?>(null) }
    TextButton(onClick = { open = true }) { Text("Review duplicate contacts") }
    if (!open) return
    val suggestions by produceState<List<ContactMatch>?>(null, contacts) {
        value = withContext(Dispatchers.Default) { matches(contacts) }
    }
    val pair = review
    AlertDialog(
        onDismissRequest = { if (pair == null) open = false else review = null },
        title = { Text(if (pair == null) "Duplicate suggestions" else "Link these contacts?") },
        text = {
            if (pair == null) {
                val list = suggestions
                when {
                    list == null -> Text("Checking contacts…")
                    list.isEmpty() -> Text("No duplicate contact suggestions.")
                    else -> LazyColumn(Modifier.heightIn(max = 380.dp)) {
                        items(list, key = { "${it.first.id}-${it.second.id}" }) { match ->
                            TextButton(onClick = { review = match }) {
                                Text("${match.first.displayName} · ${match.second.displayName}\n${match.reasons.joinToString()}")
                            }
                        }
                    }
                }
            } else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(pair.first, pair.second).forEach { contact ->
                    Text(contact.displayName, style = MaterialTheme.typography.titleSmall)
                    Text((listOf(contact.sourceDisplayLabel) + contact.phones + contact.emails).joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall)
                }
                Text("Android links the underlying records and preserves their source accounts.")
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (pair == null) open = false
                else if (!writable) onRequestWrite()
                else { onLink(pair.first, pair.second); review = null; open = false }
            }) { Text(if (pair == null) "Done" else if (writable) "Link contacts" else "Allow editing") }
        },
        dismissButton = { if (pair != null) TextButton(onClick = { review = null }) { Text("Back") } }
    )
}
