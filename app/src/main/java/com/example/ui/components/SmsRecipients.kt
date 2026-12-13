package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.sms.DeviceSms
import com.example.data.sms.DeviceSmsMessage
import com.example.data.sms.LocalGroupSms
import com.example.domain.DeviceContact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun RecipientPicker(
    contacts: List<DeviceContact>, recent: List<Pair<String, String>>, initial: List<String>,
    onPermission: () -> Unit, onDismiss: () -> Unit, onPick: (List<String>) -> Unit
) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        onPermission()
    }
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(initial.associateBy(DeviceSms::numberKey)) }
    val scope = rememberCoroutineScope()
    var pickerError by remember { mutableStateOf(false) }
    val nativePicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data
            scope.launch {
                val address = withContext(Dispatchers.IO) {
                    try {
                        uri?.let { context.contentResolver.query(it, arrayOf(Phone.NUMBER), null, null, null) }
                            ?.use { rows -> if (rows.moveToFirst()) rows.getString(0) else null }
                    } catch (_: SecurityException) {
                        null
                    } catch (_: IllegalArgumentException) {
                        null
                    }
                }
                pickerError = address == null || !DeviceSms.canSendTo(address)
                if (address != null && !pickerError) selected = selected + (DeviceSms.numberKey(address) to address)
            }
        }
    }
    val numbers = remember(contacts, recent) {
        val saved = contacts.flatMap { contact -> contact.phones.map { it to contact.displayName } }
        val byNumber = saved.filter { DeviceSms.canSendTo(it.first) }.associateBy { DeviceSms.numberKey(it.first) }
        (recent.map { byNumber[DeviceSms.numberKey(it.first)] ?: it } + saved)
            .filter { DeviceSms.canSendTo(it.first) }.distinctBy { DeviceSms.numberKey(it.first) }
    }
    val extra = query.trim().takeIf(DeviceSms::canSendTo)?.takeIf { manual ->
        numbers.none { DeviceSms.numberKey(it.first) == DeviceSms.numberKey(manual) }
    }
    val matches = numbers.filter { (number, name) -> name.contains(query.trim(), true) || number.contains(query.trim()) }
    val selectedNumbers = selected.map { (key, address) ->
        numbers.firstOrNull { DeviceSms.numberKey(it.first) == key } ?: (address to address)
    }
    val visible = (selectedNumbers + listOfNotNull(extra?.let { it to "Enter number" }) + matches)
        .distinctBy { DeviceSms.numberKey(it.first) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Recipients") },
        text = {
            Column {
                QuietBoxSearch(query, { query = it }, "Search contacts or enter a number", Modifier.fillMaxWidth())
                TextButton(onClick = {
                    pickerError = false
                    try {
                        nativePicker.launch(Intent(Intent.ACTION_PICK).setType(Phone.CONTENT_TYPE))
                    } catch (_: android.content.ActivityNotFoundException) {
                        pickerError = true
                    }
                }) { Text("Pick a phone number from Contacts") }
                if (pickerError) Text("Could not select a phone number. You can enter it manually.",
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                if (!granted) TextButton(onClick = {
                    requestOrOpenPermissionSettings(context, Manifest.permission.READ_CONTACTS) {
                        request.launch(Manifest.permission.READ_CONTACTS)
                    }
                }) { Text("Allow contacts") }
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    items(visible, key = { DeviceSms.numberKey(it.first) }) { (address, name) ->
                        val key = DeviceSms.numberKey(address)
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                                value = key in selected, role = Role.Checkbox,
                                onValueChange = { checked ->
                                    selected = if (checked) selected + (key to address) else selected - key
                                }
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = key in selected, onCheckedChange = null)
                            Column {
                                Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (name != address) Text(address, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onPick(selected.values.toList()) }) { Text("Use ${selected.size} selected") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun LocalGroupsDialog(
    timeline: List<LocalGroupSms>, outgoing: List<DeviceSmsMessage>, contacts: List<DeviceContact>,
    onClose: () -> Unit, onReuse: (List<String>) -> Unit, onOpen: (String) -> Unit
) {
    val groups = remember(timeline) {
        timeline.groupBy { sent -> sent.recipients.map { DeviceSms.numberKey(it.address) }.sorted() }
    }
    var key by remember { mutableStateOf<List<String>?>(null) }
    val thread = groups[key].orEmpty()
    val messages = remember(outgoing) { outgoing.associateBy { it.id } }
    fun label(address: String): String = contacts.firstOrNull { contact ->
        contact.phones.any { DeviceSms.numberKey(it) == DeviceSms.numberKey(address) }
    }?.displayName ?: address

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (key == null) "Local SMS groups" else "Group history") },
        text = {
            if (groups.isEmpty()) Text("Send to multiple recipients and keep a local group to see it here.")
            else LazyColumn(Modifier.heightIn(max = 400.dp)) {
                if (key == null) items(groups.keys.toList()) { group ->
                    val addresses = groups.getValue(group).first().recipients
                    TextButton(onClick = { key = group }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ContactAvatar(null, null, Modifier.size(32.dp), group = true)
                            Text(addresses.joinToString { label(it.address) }, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                } else items(thread) { sent ->
                    val body = sent.recipients.firstNotNullOfOrNull { messages[it.smsId]?.body }
                    Text(body ?: "Message text unavailable", style = MaterialTheme.typography.bodyMedium)
                    Text(android.text.format.DateUtils.getRelativeTimeSpanString(sent.timestamp).toString(),
                        style = MaterialTheme.typography.labelSmall)
                    sent.recipients.forEach { target ->
                        val sms = messages[target.smsId]
                        val status = when {
                            target.smsId == null || sms?.isFailed == true -> "Not sent"
                            sms?.isDelivered == true -> "Delivered"
                            sms?.type == android.provider.Telephony.Sms.MESSAGE_TYPE_SENT -> "Sent"
                            sms == null -> "Unavailable"
                            sms.isSendUnknown() -> stringResource(R.string.audit_group_status_unknown)
                            else -> "Queued"
                        }
                        TextButton(onClick = { onOpen(target.address) }) { Text("${label(target.address)} · $status") }
                    }
                    HorizontalDivider()
                }
            }
        },
        confirmButton = {
            if (thread.isNotEmpty()) TextButton(onClick = { onReuse(thread.first().recipients.map { it.address }) }) { Text("New SMS to group") }
            else TextButton(onClick = onClose) { Text("Done") }
        },
        dismissButton = { if (key != null) BackIconButton(onClick = { key = null }) }
    )
}
