package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.util.LocalNotificationHelper

@Composable
fun SmsNotificationAccess(modifier: Modifier = Modifier, showEnabled: Boolean = false) {
    val context = LocalContext.current
    val notifications = remember(context) { LocalNotificationHelper(context) }
    var available by remember { mutableStateOf(notifications.smsNotificationsAvailable()) }
    var headsUp by remember { mutableStateOf(notifications.smsHeadsUpAvailable()) }
    var canRequest by remember { mutableStateOf(!notifications.hasNotificationPermission()) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        available = notifications.smsNotificationsAvailable()
        headsUp = notifications.smsHeadsUpAvailable()
        canRequest = !notifications.hasNotificationPermission()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        available = notifications.smsNotificationsAvailable()
        headsUp = notifications.smsHeadsUpAvailable()
        canRequest = !notifications.hasNotificationPermission()
    }
    if (available && !showEnabled) return

    fun openSettings() {
        val intent = if (Build.VERSION.SDK_INT >= 26) {
            Intent(if (notifications.hasNotificationPermission()) Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS
                else Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, LocalNotificationHelper.CHANNEL_SMS)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
        }
        context.startActivity(intent)
    }

    Surface(
        modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(if (available) "SMS notifications are on" else "Turn on SMS notifications",
                style = MaterialTheme.typography.titleSmall)
            if (!available) {
                Text("See incoming messages and reply from the notification shade.",
                    style = MaterialTheme.typography.bodySmall)
            }
            if (available && !headsUp) {
                Text("To show a banner for incoming SMS, open Android settings and enable pop-up alerts for the SMS channel.",
                    style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!available && canRequest && Build.VERSION.SDK_INT >= 33) {
                    TextButton(onClick = { request.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                        Text("Allow notifications")
                    }
                }
                TextButton(onClick = ::openSettings) { Text("Android settings") }
            }
        }
    }
}
