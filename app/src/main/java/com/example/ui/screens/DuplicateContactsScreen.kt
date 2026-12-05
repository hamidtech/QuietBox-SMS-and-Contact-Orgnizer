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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.R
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

private enum class MatchReason(val label: Int) {
    PHONE(R.string.qb_duplicate_phone), EMAIL(R.string.qb_duplicate_email), NAME(R.string.qb_duplicate_name)
}

private data class ContactMatch(val first: DeviceContact, val second: DeviceContact, val reasons: Set<MatchReason>) {
    val key = "${minOf(first.id, second.id)}-${maxOf(first.id, second.id)}"
}

private fun matches(contacts: List<DeviceContact>): List<ContactMatch> {
    val groups = mutableMapOf<Pair<MatchReason, String>, MutableList<DeviceContact>>()
    contacts.filter { it.primaryRawContactId != null }.forEach { contact ->
        fun add(reason: MatchReason, values: List<String>) {
            values.filter(String::isNotBlank).distinct().forEach { value ->
                groups.getOrPut(reason to value, ::ArrayList).add(contact)
            }
        }
        add(MatchReason.PHONE, contact.phones.filter(DeviceSms::canSendTo).map(DeviceSms::numberKey))
        add(MatchReason.EMAIL, contact.emails.map { it.trim().lowercase(Locale.ROOT) })
        add(MatchReason.NAME, listOf(normalizedSmsWords(contact.displayName).takeIf { it.any(Char::isLetter) }.orEmpty()))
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
    return results.values.sortedBy { MatchReason.PHONE !in it.reasons && MatchReason.EMAIL !in it.reasons }
}

@Composable
internal fun DuplicateContactsScreen(
    contacts: List<DeviceContact>,
    writable: Boolean,
    loading: Boolean,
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
        value = null
        value = withContext(Dispatchers.Default) { matches(contacts) }
    }
    var selected by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var reviewing by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val rows = suggestions.orEmpty()
    val chosen = rows.filter { it.key in selected }
    val chosenContacts = chosen.flatMap { listOf(it.first.id, it.second.id) }.toSet()
    val pending = rows.filter { it.key in reviewing }
    val canLink = !loading && !busy && undoCount == 0

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.qbc_back)) }
            Text(stringResource(R.string.qb_duplicate_title), style = MaterialTheme.typography.headlineSmall)
        }
        HorizontalDivider()
        if (!hasReadAccess) {
            Text(stringResource(R.string.qb_duplicate_access), Modifier.padding(16.dp))
        } else {
            if (undoCount > 0) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(pluralStringResource(R.plurals.qb_duplicate_linked, undoCount, undoCount))
                    TextButton(enabled = !busy, onClick = onUndo) { Text(stringResource(R.string.qb_duplicate_undo)) }
                }
            }
            if (chosen.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.qb_duplicate_selected, chosen.size), Modifier.weight(1f))
                    TextButton(onClick = { selected = arrayListOf() }) { Text(stringResource(R.string.qb_duplicate_clear)) }
                    TextButton(enabled = canLink, onClick = { reviewing = ArrayList(chosen.map(ContactMatch::key)) }) {
                        Text(stringResource(R.string.qb_duplicate_review_selected))
                    }
                }
            }
            when {
                loading || suggestions == null -> Text(stringResource(R.string.qb_duplicate_checking), Modifier.padding(16.dp))
                rows.isEmpty() -> Text(stringResource(R.string.qb_duplicate_empty), Modifier.padding(16.dp))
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
                        val selectPair = stringResource(R.string.qb_duplicate_select_pair, pairName)
                        val reasons = match.reasons.map { stringResource(it.label) }.joinToString()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = checked,
                                enabled = canLink && canSelect,
                                onCheckedChange = { check ->
                                    selected = ArrayList(if (check) selected + match.key else selected - match.key)
                                },
                                modifier = Modifier.semantics { contentDescription = selectPair }
                            )
                            TextButton(
                                onClick = { reviewing = arrayListOf(match.key) },
                                enabled = canLink,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(pairName)
                                    Text(reasons, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    if (hasReadAccess && pending.isNotEmpty() && pending.size == reviewing.size) {
        AlertDialog(
            onDismissRequest = { reviewing = arrayListOf() },
            title = { Text(pluralStringResource(R.plurals.qb_duplicate_review_title, pending.size, pending.size)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.qb_duplicate_confirmation))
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
                }) { Text(stringResource(if (writable) R.string.qb_duplicate_link else R.string.qb_duplicate_write)) }
            },
            dismissButton = { TextButton(onClick = { reviewing = arrayListOf() }) { Text(stringResource(R.string.qb_duplicate_cancel)) } }
        )
    }
}
