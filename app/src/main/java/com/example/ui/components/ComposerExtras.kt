package com.example.ui.components

import com.example.R
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.provider.ContactsContract
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.data.updates.QuietBoxUpdates
import com.example.domain.DeviceContact
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

fun openContactEditor(context: Context, contact: DeviceContact?, phone: String) {
    val intent = if (contact == null) Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI)
        .putExtra(ContactsContract.Intents.Insert.PHONE, phone)
    else Intent(Intent.ACTION_EDIT, android.content.ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contact.id))
    try { context.startActivity(intent) } catch (_: android.content.ActivityNotFoundException) {
        android.widget.Toast.makeText(context, "No contact editor available.", android.widget.Toast.LENGTH_SHORT).show()
    }
}

internal fun viewDeviceContact(context: Context, contact: DeviceContact) {
    val uri = android.content.ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contact.id)
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: android.content.ActivityNotFoundException) {
        android.widget.Toast.makeText(context, R.string.qb_contact_unavailable, android.widget.Toast.LENGTH_SHORT).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComposerExtras(
    contacts: List<DeviceContact>,
    onContactsPermission: () -> Unit,
    onSchedule: () -> Unit,
    canSchedule: Boolean,
    onInsert: (String) -> Unit,
    composer: @Composable (() -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var panel by remember { mutableStateOf(false) }
    var showContacts by remember { mutableStateOf(false) }
    var showMap by remember { mutableStateOf(false) }
    var showMapConsentDialog by remember { mutableStateOf(false) }
    var finding by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    fun addCurrentLocation() {
        scope.launch {
            finding = true
            val location = try { withTimeoutOrNull(15_000) { currentLocation(context) } }
            catch (_: SecurityException) { null }
            finally { finding = false }
            if (location == null) notice = "Could not get your location. You can pick a point on the map."
            else {
                onInsert(mapLink(location.latitude, location.longitude))
                panel = false
            }
        }
    }

    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { allowed ->
        if (allowed.values.any { it }) addCurrentLocation() else notice = "Location access was not granted. You can change permissions in QuietBox App info."
    }
    val contactPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) { onContactsPermission(); showContacts = true }
        else notice = "Contacts access was not granted. You can change permissions in QuietBox App info."
    }
    BackHandler(enabled = panel && !showContacts && !showMap) { panel = false }
    composer { panel = !panel }
    if (panel) Column(Modifier.fillMaxWidth().padding(bottom = QuietBoxControls.gap)) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = QuietBoxControls.inset),
            horizontalArrangement = Arrangement.spacedBy(QuietBoxControls.gap)
        ) {
            item {
                AttachmentAction("Current location", Icons.Default.LocationOn, enabled = !finding) {
                    val permissions = arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
                    if (permissions.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }) addCurrentLocation()
                    else requestOrOpenPermissionSettings(context, Manifest.permission.ACCESS_COARSE_LOCATION) { locationPermission.launch(permissions) }
                }
            }
            item { AttachmentAction("Choose on map", Icons.Default.Map) { showMapConsentDialog = true } }
            item {
                AttachmentAction("Contact details", Icons.Default.Contacts) {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) showContacts = true
                    else requestOrOpenPermissionSettings(context, Manifest.permission.READ_CONTACTS) { contactPermission.launch(Manifest.permission.READ_CONTACTS) }
                }
            }
            item { AttachmentAction("Schedule SMS", Icons.Default.Schedule, enabled = canSchedule) { panel = false; onSchedule() } }
        }
        if (finding) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = QuietBoxControls.inset))
        notice?.let { Text(it, Modifier.padding(horizontal = QuietBoxControls.inset, vertical = 4.dp),
            style = MaterialTheme.typography.bodySmall) }
    }
    if (showMapConsentDialog) {
        AlertDialog(
            onDismissRequest = { showMapConsentDialog = false },
            title = { Text(stringResource(R.string.qb_map_disclosure_title)) },
            text = { Text(stringResource(R.string.qb_map_disclosure)) },
            confirmButton = {
                TextButton(onClick = {
                    showMapConsentDialog = false
                    panel = false
                    showMap = true
                }) { Text(stringResource(R.string.qb_disclosure_continue)) }
            },
            dismissButton = {
                TextButton(onClick = { showMapConsentDialog = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }
    if (showMap) MapPointPicker(onDismiss = { showMap = false }) {
        onInsert(it)
        showMap = false
    }
    if (showContacts) ContactTextPicker(contacts, onDismiss = { showContacts = false }) {
        onInsert(it)
        showContacts = false
        panel = false
    }
}

@Composable
private fun AttachmentAction(title: String, icon: ImageVector, enabled: Boolean = true, action: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = action, enabled = enabled, shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainerHigh, contentColor = colors.onSurface) {
        Row(Modifier.heightIn(min = QuietBoxControls.touch).padding(horizontal = 12.dp, vertical = QuietBoxControls.gap),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QuietBoxControls.gap)) {
            val color = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = .38f)
            Icon(icon, null, Modifier.size(20.dp), tint = color)
            Text(title, color = color, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun ContactTextPicker(contacts: List<DeviceContact>, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var choice by remember { mutableStateOf<DeviceContact?>(null) }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    val contact = choice
    val values = if (contact == null) emptyList() else (listOf(contact.displayName) + contact.phones + contact.emails).distinct()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(contact?.displayName ?: "Choose a contact") },
        text = {
            Column {
                if (contact == null) QuietBoxSearch(query, { query = it }, "Search contacts", Modifier.fillMaxWidth())
                LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    if (contact == null) items(contacts.filter { it.displayName.contains(query, true) }, key = { it.id }) {
                        TextButton(onClick = { choice = it; selected = setOf(it.displayName) }) { Text(it.displayName) }
                    } else items(values) { value ->
                        Row(Modifier.fillMaxWidth().toggleable(
                            value = value in selected, role = Role.Checkbox,
                            onValueChange = { selected = if (it) selected + value else selected - value }
                        )) {
                            Checkbox(value in selected, onCheckedChange = null)
                            Text(value, Modifier.padding(top = 13.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (contact != null) TextButton(enabled = selected.isNotEmpty(), onClick = { onPick(values.filter { it in selected }.joinToString("\n")) }) {
                Text("Add as text")
            }
        },
        dismissButton = {
            if (contact != null) BackIconButton(onClick = { choice = null })
            else TextButton(onClick = onDismiss) { Text(stringResource(R.string.tutorial_cancel)) }
        }
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun MapPointPicker(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val context = LocalContext.current
    val view = remember(context) {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.allowContentAccess = false
            settings.allowFileAccess = false
            val version = QuietBoxUpdates(context).installedVersion
            settings.userAgentString = "${settings.userAgentString} QuietBox/$version (${QuietBoxUpdates.REPOSITORY})"
            loadUrl("file:///android_asset/location_picker.html")
        }
    }
    DisposableEffect(view) { onDispose { view.destroy() } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose a map point") },
        text = { AndroidView(factory = { view }, modifier = Modifier.fillMaxWidth().height(320.dp)) },
        confirmButton = {
            TextButton(onClick = {
                view.evaluateJavascript("JSON.stringify(point())") { value ->
                    val pair = runCatching { org.json.JSONArray(org.json.JSONTokener(value).nextValue() as String) }.getOrNull()
                    if (pair != null && pair.length() == 2) onPick(mapLink(pair.getDouble(0), pair.getDouble(1)))
                }
            }) { Text("Add map link") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun mapLink(lat: Double, lon: Double): String =
    String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f", lat, lon)

@SuppressLint("MissingPermission")
private suspend fun currentLocation(context: Context): Location? = suspendCancellableCoroutine { continuation ->
    val manager = context.getSystemService(LocationManager::class.java)
    val precise = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val provider = listOfNotNull(
        if (precise) LocationManager.GPS_PROVIDER else null,
        LocationManager.NETWORK_PROVIDER
    ).firstOrNull { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
    if (provider == null) {
        continuation.resume(null)
        return@suspendCancellableCoroutine
    }
    val cancel = android.os.CancellationSignal()
    continuation.invokeOnCancellation { cancel.cancel() }
    LocationManagerCompat.getCurrentLocation(manager, provider, cancel, ContextCompat.getMainExecutor(context)) {
        if (continuation.isActive) continuation.resume(it)
    }
}
