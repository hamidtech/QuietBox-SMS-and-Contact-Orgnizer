package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.data.sms.DeviceSms
import com.example.ui.components.requestOrOpenPermissionSettings
import com.example.domain.DeviceContact
import com.example.domain.normalizedSmsWords
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private data class ContactMatch(val first: DeviceContact, val second: DeviceContact, val reasons: Set<String>) {
    val key = "${minOf(first.id, second.id)}-${maxOf(first.id, second.id)}"
}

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
internal fun DuplicateContactsScreen(
    contacts: List<DeviceContact>,
    writable: Boolean,
    busy: Boolean,
    undoCount: Int,
    onPermissionResult: () -> Unit,
    onRequestRefresh: () -> Unit,
    onLink: (List<Pair<DeviceContact, DeviceContact>>) -> Unit,
    onUndo: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val hasReadAccess = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
        PackageManager.PERMISSION_GRANTED
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onPermissionResult() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onRequestRefresh() }
    val suggestions by produceState<List<ContactMatch>?>(null, contacts) {
        value = withContext(Dispatchers.Default) { matches(contacts) }
    }
    var selected by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var reviewing by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val rows = suggestions.orEmpty()
    val chosen = rows.filter { it.key in selected }
    val chosenContacts = chosen.flatMap { listOf(it.first.id, it.second.id) }.toSet()
    val pending = rows.filter { it.key in reviewing }
    val canLink = !busy && undoCount == 0

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text("Duplicate contacts", style = MaterialTheme.typography.headlineSmall)
        }
        HorizontalDivider()
        if (!hasReadAccess) {
            Text("Allow contacts access to review duplicate suggestions.", Modifier.padding(16.dp))
            return
        }
        if (undoCount > 0) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (undoCount == 1) "1 pair linked" else "$undoCount pairs linked")
                TextButton(enabled = !busy, onClick = onUndo) { Text("Undo") }
            }
        }
        if (chosen.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${chosen.size} selected", Modifier.weight(1f))
                TextButton(onClick = { selected = arrayListOf() }) { Text("Clear") }
                TextButton(enabled = canLink, onClick = { reviewing = ArrayList(chosen.map(ContactMatch::key)) }) {
                    Text("Review selected")
                }
            }
        }
        when {
            suggestions == null -> Text("Checking contacts…", Modifier.padding(16.dp))
            rows.isEmpty() -> Text("No duplicate contact suggestions.", Modifier.padding(16.dp))
            else -> LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(rows, key = ContactMatch::key) { match ->
                    val checked = match.key in selected
                    val canSelect = checked || (chosen.size < 50 &&
                        match.first.id !in chosenContacts && match.second.id !in chosenContacts)
                    val pairName = "${match.first.displayName} · ${match.second.displayName}"
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = checked,
                            enabled = canLink && canSelect,
                            onCheckedChange = { check ->
                                selected = ArrayList(if (check) selected + match.key else selected - match.key)
                            },
                            modifier = Modifier.semantics { contentDescription = "Select $pairName" }
                        )
                        TextButton(
                            onClick = { reviewing = arrayListOf(match.key) },
                            enabled = canLink,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(pairName)
                                Text(match.reasons.joinToString(), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    if (pending.isNotEmpty() && pending.size == reviewing.size) {
        AlertDialog(
            onDismissRequest = { reviewing = arrayListOf() },
            title = { Text(if (pending.size == 1) "Link these contacts?" else "Link ${pending.size} pairs?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Android links the records and keeps their source accounts. Undo is available for five seconds.")
                    LazyColumn(Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(pending, key = ContactMatch::key) { match ->
                            listOf(match.first, match.second).forEach { contact ->
                                Text(contact.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    (listOf(contact.sourceDisplayLabel) + contact.phones + contact.emails).joinToString("\n"),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = canLink, onClick = {
                    if (writable) {
                        onLink(pending.map { it.first to it.second })
                        reviewing = arrayListOf()
                        selected = arrayListOf()
                    } else {
                        requestOrOpenPermissionSettings(context, Manifest.permission.WRITE_CONTACTS) {
                            permission.launch(Manifest.permission.WRITE_CONTACTS)
                        }
                    }
                }) { Text(if (writable) "Link contacts" else "Allow editing") }
            },
            dismissButton = { TextButton(onClick = { reviewing = arrayListOf() }) { Text("Cancel") } }
        )
    }
}
