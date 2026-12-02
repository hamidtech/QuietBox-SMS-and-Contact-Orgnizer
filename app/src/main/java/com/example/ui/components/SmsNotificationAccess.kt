package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.util.LocalNotificationHelper

@Composable
fun SmsNotificationAccess(modifier: Modifier = Modifier, showEnabled: Boolean = false) {
    val context = LocalContext.current
    val notifications = remember(context) { LocalNotificationHelper(context) }
    var settings by remember(notifications) { mutableStateOf(notifications.smsAlertSettings()) }
    var canRequest by remember(notifications) { mutableStateOf(!notifications.hasNotificationPermission()) }
    val manager = remember(context) { androidx.core.app.NotificationManagerCompat.from(context) }
    var appAlertsEnabled by remember(manager) { mutableStateOf(manager.areNotificationsEnabled()) }
    fun refresh() {
        settings = notifications.smsAlertSettings()
        canRequest = !notifications.hasNotificationPermission()
        appAlertsEnabled = !canRequest && manager.areNotificationsEnabled()
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh() }
    val incomplete = !settings.bannerSetting || !settings.vibrationSetting
    if (settings.available && !incomplete && !showEnabled) return

    fun openSettings(channel: String) {
        val appSettings = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
        val intent = if (Build.VERSION.SDK_INT >= 26) {
            Intent(if (canRequest || showEnabled) Settings.ACTION_APP_NOTIFICATION_SETTINGS else Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, channel)
        } else appSettings
        try {
            context.startActivity(intent)
        } catch (_: android.content.ActivityNotFoundException) {
            context.startActivity(appSettings)
        }
    }

    if (showEnabled) {
        val dark = MaterialTheme.colorScheme.surface.luminance() < .4f
        Surface(
            onClick = { openSettings(LocalNotificationHelper.CHANNEL_SMS) },
            modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
            color = if (appAlertsEnabled) {
                if (dark) Color(0xff233d30) else Color(0xffd9f1e2)
            } else MaterialTheme.colorScheme.errorContainer,
            contentColor = if (appAlertsEnabled) {
                if (dark) Color(0xffcef2dc) else Color(0xff183b29)
            } else MaterialTheme.colorScheme.onErrorContainer
        ) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (appAlertsEnabled) "Notifications allowed" else "Notifications blocked", style = MaterialTheme.typography.labelLarge)
                Text("Android settings", style = MaterialTheme.typography.labelMedium)
            }
        }
        return
    }

    Surface(
        modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(stringResource(if (settings.available) R.string.qb_sms_alerts else R.string.qb_sms_alert_turn_on),
                style = MaterialTheme.typography.titleSmall)
            if (!settings.available) {
                QuietBoxArtwork(R.drawable.ill_notification_permission, R.drawable.ill_notification_permission_dark,
                    Modifier.size(80.dp))
                Text(stringResource(R.string.qb_sms_alert_shade), style = MaterialTheme.typography.bodySmall)
            } else if (incomplete || showEnabled) {
                Text(stringResource(R.string.qb_sms_alert_help), style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (canRequest && Build.VERSION.SDK_INT >= 33) {
                    TextButton(onClick = { request.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                        Text(stringResource(R.string.qb_sms_alert_allow))
                    }
                }
                TextButton(onClick = { openSettings(LocalNotificationHelper.CHANNEL_SMS) }) {
                    Text(stringResource(R.string.qb_sms_alert_settings))
                }
            }
            if (showEnabled && !canRequest && Build.VERSION.SDK_INT >= 26) {
                TextButton(onClick = { openSettings(LocalNotificationHelper.CHANNEL_URGENT) }) {
                    Text(stringResource(R.string.qb_sms_alert_urgent_settings))
                }
            }
        }
    }
}
