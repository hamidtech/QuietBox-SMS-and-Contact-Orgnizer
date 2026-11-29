package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.local.FocusAndPrivacyPrefs
import com.example.data.local.SwipeDelete
import com.example.data.updates.QuietBoxRelease
import com.example.data.updates.QuietBoxUpdates
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
fun SettingsScreen(
    prefs: FocusAndPrivacyPrefs,
    hasNotificationPermission: Boolean,
    onToggleRedact: (Boolean) -> Unit,
    onToggleAlerts: (Boolean) -> Unit,
    onSwipeDelete: (SwipeDelete) -> Unit,
    onPersianSpam: (Boolean) -> Unit,
    onWipe: () -> Unit,
    onBack: () -> Unit
) {
    var showWipe by remember { mutableStateOf(false) }
    var swipeMenu by remember { mutableStateOf(false) }
    val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), onToggleAlerts)

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Settings", style = MaterialTheme.typography.headlineSmall)
        }
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Messages", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Swipe to delete in Cleanup", Modifier.weight(1f))
                Box {
                    TextButton(onClick = { swipeMenu = true }) { Text(prefs.swipeDelete.label) }
                    DropdownMenu(swipeMenu, onDismissRequest = { swipeMenu = false }) {
                        SwipeDelete.entries.forEach { direction ->
                            DropdownMenuItem(text = { Text(direction.label) }, onClick = {
                                swipeMenu = false
                                onSwipeDelete(direction)
                            })
                        }
                    }
                }
            }
            SettingToggle("Persian spam detection", "Adapts to your Spam and Clean labels on this device.",
                prefs.persianSpamEnabled, onPersianSpam)
            HorizontalDivider()
            Text("Notifications", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            SettingToggle("QuietBox alerts", "Show alerts for eligible SMS and Focus sessions.",
                prefs.localAlertsEnabled && hasNotificationPermission) { enabled ->
                if (enabled && !hasNotificationPermission && Build.VERSION.SDK_INT >= 33) {
                    notify.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else onToggleAlerts(enabled)
            }
            HorizontalDivider()
            Text("Privacy", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            SettingToggle("Hide screen contents", "Block screenshots and previews in Recent apps.",
                prefs.privacyRedactOverview, onToggleRedact)
            TextButton(onClick = { showWipe = true }) {
                Text("Clear QuietBox history", color = MaterialTheme.colorScheme.error)
            }
            HorizontalDivider()
            UpdateSection()
        }
    }
    if (showWipe) {
        AlertDialog(
            onDismissRequest = { showWipe = false },
            title = { Text("Clear QuietBox history?") },
            text = { Text("This clears local labels, model feedback, and Focus logs. Android keeps your SMS.") },
            confirmButton = { TextButton(onClick = { showWipe = false; onWipe() }) { Text("Clear") } },
            dismissButton = { TextButton(onClick = { showWipe = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SettingToggle(title: String, description: String, checked: Boolean, update: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked, onCheckedChange = update)
    }
}

@Composable
private fun UpdateSection() {
    val context = LocalContext.current
    val updater = remember(context) { QuietBoxUpdates(context) }
    val scope = rememberCoroutineScope()
    val progress = remember { MutableStateFlow(0f) }
    val downloadProgress by progress.collectAsState()
    var release by remember { mutableStateOf<QuietBoxRelease?>(null) }
    var verifiedApk by remember { mutableStateOf<File?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }

    Text("About QuietBox", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    Text("Version ${updater.installedVersion}")
    Text("Text SMS and spam cleanup. Messages and model feedback stay on your device.",
        style = MaterialTheme.typography.bodySmall)
    TextButton(onClick = {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(QuietBoxUpdates.REPOSITORY)))
    }) { Text("View source on GitHub") }
    Button(enabled = !busy, onClick = {
        scope.launch {
            busy = true
            release = null
            verifiedApk = null
            status = "Checking GitHub…"
            try {
                release = updater.check()
                status = release?.let { "QuietBox ${it.tag} is available." } ?: "QuietBox is up to date."
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                status = error.message ?: "Could not check for updates."
            } finally {
                busy = false
            }
        }
    }) { Text("Check for updates") }
    status?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    if (downloading) LinearProgressIndicator(progress = { downloadProgress }, modifier = Modifier.fillMaxWidth())
    val update = release
    if (update != null && verifiedApk == null) {
        OutlinedButton(enabled = !busy, onClick = {
            scope.launch {
                busy = true
                downloading = true
                progress.value = 0f
                status = "Downloading ${update.tag}…"
                try {
                    verifiedApk = updater.download(update) { progress.value = it }
                    status = "Update verified. Continue to Android’s installer."
                } catch (error: Exception) {
                    if (error is CancellationException) throw error
                    status = error.message ?: "Could not download the update."
                } finally {
                    downloading = false
                    busy = false
                }
            }
        }) { Text("Download update") }
    }
    verifiedApk?.let { file ->
        Button(onClick = {
            try {
                updater.install(file)
            } catch (error: Exception) {
                status = error.message ?: "Could not open Android’s installer."
            }
        }) { Text("Install update") }
        Text("If prompted, allow installs from QuietBox, then return and tap Install update.",
            style = MaterialTheme.typography.bodySmall)
    }
}
