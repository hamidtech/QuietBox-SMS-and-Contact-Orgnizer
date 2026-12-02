package com.example.ui.screens

import com.example.ui.components.QuietBoxSearch
import androidx.compose.ui.res.stringResource
import com.example.BuildConfig
import com.example.R
import com.example.data.local.ChipPalette
import com.example.domain.CategoryColor
import com.example.ui.components.InboxChip
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.FocusAndPrivacyPrefs
import com.example.data.local.Accent
import com.example.data.local.AppFont
import com.example.data.local.ThemeMode
import com.example.data.sms.ScheduledSms
import com.example.data.sms.ScheduledSmsStatus
import com.example.data.sms.SmsSchedule
import com.example.ui.components.scheduledSmsLabel
import com.example.ui.components.SmsNotificationAccess
import android.provider.Settings
import android.text.format.DateFormat
import java.util.Date
import com.example.data.local.SwipeDelete
import com.example.data.updates.QuietBoxRelease
import com.example.data.updates.QuietBoxUpdates
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow

enum class SettingsSection(val title: Int, val detail: Int) {
    BACKUP(R.string.qb_section_backup, R.string.qb_section_backup_detail),
    INBOX(R.string.qb_section_inbox, R.string.qb_section_inbox_detail),
    APPEARANCE(R.string.qb_section_appearance, R.string.qb_section_appearance_detail),
    CONVERSATIONS(R.string.qb_section_conversations, R.string.qb_section_conversations_detail),
    FILTER_UPDATES(R.string.qb_section_filter_updates, R.string.qb_section_filter_updates_detail),
    TRASH(R.string.qb_section_trash, R.string.qb_section_trash_detail),
    CLEANUP(R.string.qb_section_cleanup, R.string.qb_section_cleanup_detail),
    CATEGORIES(R.string.qb_section_categories, R.string.qb_section_categories_detail),
    SCHEDULED(R.string.qb_section_scheduled, R.string.qb_section_scheduled_detail),
    FOCUS(R.string.qb_section_focus, R.string.qb_section_focus_detail),
    NOTIFICATIONS(R.string.qb_section_notifications, R.string.qb_section_notifications_detail),
    PRIVACY(R.string.qb_section_privacy, R.string.qb_section_privacy_detail),
    ABOUT(R.string.qb_section_about, R.string.qb_section_about_detail)
}

@Composable
fun SettingsHome(onOpen: (SettingsSection) -> Unit, onBack: () -> Unit, onWelcome: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    SettingsPage(
        stringResource(R.string.qb_settings), onBack,
        footer = {
            QuietBoxSearch(query, { query = it }, "Search settings",
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp))
            Text(
                "With love ❤️ Hamid",
                Modifier.padding(vertical = 12.dp),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    ) {
        var matched = false
        SettingsSection.entries.forEach { section ->
            val title = stringResource(section.title)
            val subtitle = stringResource(section.detail)
            val keywords = when (section) {
                SettingsSection.CONVERSATIONS -> "reply quote reaction chat wallpaper"
                SettingsSection.APPEARANCE -> "color background wallpaper theme"
                SettingsSection.NOTIFICATIONS -> "banner heads-up vibration mark read popup"
                SettingsSection.TRASH -> "otp verification restore undo delete"
                SettingsSection.INBOX, SettingsSection.CLEANUP -> "swipe search inbox bulk filter sender"
                else -> ""
            }
            if (listOf(title, subtitle, keywords).any { it.contains(query.trim(), ignoreCase = true) }) {
                matched = true
                val featureIcon = when (section) {
                    SettingsSection.INBOX, SettingsSection.CONVERSATIONS -> R.drawable.qb_feature_conversations
                    SettingsSection.FILTER_UPDATES -> R.drawable.qb_feature_smart_filters
                    SettingsSection.CLEANUP -> R.drawable.qb_feature_cleanup
                    SettingsSection.CATEGORIES -> R.drawable.qb_feature_categories
                    SettingsSection.FOCUS -> R.drawable.qb_feature_focus
                    else -> null
                }
                SettingsLink(title, subtitle, featureIcon) { onOpen(section) }
            }
        }
        if ("welcome onboarding introduction راهنما شروع".contains(query.trim(), ignoreCase = true)) {
            matched = true
            SettingsLink("Replay welcome") { onWelcome() }
        }
        if (!matched) Text("No matching settings", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun SettingsPage(
    title: String,
    onBack: () -> Unit,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(end = 12.dp).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(title, style = MaterialTheme.typography.headlineSmall)
        }
        HorizontalDivider()
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
        if (footer != null) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { footer() }
        }
    }
}

@Composable
fun SettingsLink(
    title: String,
    subtitle: String? = null,
    @DrawableRes icon: Int? = null,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null,
                modifier = Modifier.padding(end = 12.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
}

@Composable
fun AppearanceSettings(
    prefs: FocusAndPrivacyPrefs,
    onTheme: (ThemeMode) -> Unit,
    onAccent: (Accent) -> Unit,
    onFont: (AppFont) -> Unit,
    onChipPalette: (ChipPalette) -> Unit
) {
    SettingChoice("Theme", prefs.appearance.mode, ThemeMode.entries, ThemeMode::label, onTheme)
    SettingChoice("Accent color", prefs.appearance.accent, Accent.entries, Accent::label, onAccent)
    SettingChoice("Font", prefs.appearance.font, AppFont.entries, AppFont::label, onFont)
    SettingChoice("Inbox chip palette", prefs.chipPalette, ChipPalette.entries, ChipPalette::label, onChipPalette)
    var previewUnread by rememberSaveable { mutableStateOf(false) }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Appearance preview", style = MaterialTheme.typography.titleMedium)
            Text("سلام! فردا می‌بینمت. See you tomorrow!", style = MaterialTheme.typography.bodyLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InboxChip("All", !previewUnread, prefs.chipPalette, CategoryColor.BLUE, { previewUnread = false })
                InboxChip("Unread", previewUnread, prefs.chipPalette, CategoryColor.BLUE, { previewUnread = true }, 2)
                InboxChip("Banks", false, prefs.chipPalette, CategoryColor.GREEN, { previewUnread = false }, 1)
            }
        }
    }
}

@Composable
fun <T> SettingChoice(title: String, selected: T, choices: List<T>, label: (T) -> String, onSelect: (T) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        SettingsLink(title, label(selected)) { expanded = true }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            choices.forEach { option ->
                DropdownMenuItem(
                    text = { Text(label(option)) },
                    onClick = { expanded = false; onSelect(option) },
                    leadingIcon = { RadioButton(selected = option == selected, onClick = null) }
                )
            }
        }
    }
}

@Composable
fun CleanupSettings(prefs: FocusAndPrivacyPrefs, onSwipeDelete: (SwipeDelete) -> Unit, onPersianSpam: (Boolean) -> Unit) {
    SettingChoice("Swipe to delete in Cleanup", prefs.swipeDelete, SwipeDelete.entries, SwipeDelete::label, onSwipeDelete)
    SettingToggle("Persian spam detection", "Adapts to your Spam and Clean labels on this device.",
        prefs.persianSpamEnabled, onPersianSpam)
}

@Composable
fun NotificationSettings(enabled: Boolean, hasPermission: Boolean, onToggle: (Boolean) -> Unit) {
    val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), onToggle)
    SmsNotificationAccess(showEnabled = true)
    SettingToggle("QuietBox alerts", "Show reminders when a Focus session ends.", enabled && hasPermission) { on ->
        if (on && !hasPermission && Build.VERSION.SDK_INT >= 33) notify.launch(Manifest.permission.POST_NOTIFICATIONS)
        else onToggle(on)
    }
}

@Composable
fun PrivacySettings(redact: Boolean, onToggle: (Boolean) -> Unit, onWipe: () -> Unit) {
    var showWipe by rememberSaveable { mutableStateOf(false) }
    SettingToggle("Hide screen contents", "Block screenshots and previews in Recent apps.", redact, onToggle)
    TextButton(onClick = { showWipe = true }) {
        Text("Clear QuietBox history", color = MaterialTheme.colorScheme.error)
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
fun ScheduledSettings(items: List<ScheduledSms>, contacts: List<com.example.domain.DeviceContact>, onCancel: (String) -> Unit) {
    val byNumber = remember(contacts) {
        buildMap {
            contacts.sortedByDescending { it.isStarred }.forEach { contact ->
                contact.phones.forEach { putIfAbsent(com.example.data.sms.DeviceSms.numberKey(it), contact.displayName) }
            }
        }
    }
    val context = LocalContext.current
    var exact by remember { mutableStateOf(SmsSchedule.exactAvailable(context)) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        exact = SmsSchedule.exactAvailable(context)
    }
    if (Build.VERSION.SDK_INT >= 31 && !exact) {
        SettingsLink("Allow exact alarms", "Without this permission, Android may send later than the selected time.") {
            permission.launch(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
        }
    }
    if (items.isEmpty()) Text("No scheduled messages", style = MaterialTheme.typography.bodyMedium)
    items.forEach { item ->
        val date = Date(item.sendAt)
        val status = scheduledSmsLabel(item, DateFormat.getDateFormat(context).format(date), DateFormat.getTimeFormat(context).format(date))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val contactName = byNumber[com.example.data.sms.DeviceSms.numberKey(item.recipient)]
                Text(contactName?.takeIf(String::isNotBlank) ?: item.recipient, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    style = if (contactName.isNullOrBlank()) MaterialTheme.typography.titleMedium
                        else MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, lineHeight = 15.sp,
                            textDirection = com.example.ui.components.contactTextDirection(contactName)))
                if (!contactName.isNullOrBlank()) Text(
                    android.text.BidiFormatter.getInstance().unicodeWrap(item.recipient), maxLines = 1,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 9.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(item.body, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text(status, style = MaterialTheme.typography.bodySmall)
            }
            if (item.status != ScheduledSmsStatus.SUBMITTING) TextButton(onClick = { onCancel(item.id) }) {
                Text(if (item.status == ScheduledSmsStatus.PENDING) "Cancel" else "Dismiss")
            }
        }
        HorizontalDivider()
    }
}

@Composable
fun SettingToggle(title: String, description: String, checked: Boolean, update: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked, onCheckedChange = update)
    }
}

@Composable
fun UpdateSection() {
    val context = LocalContext.current
    TextButton(onClick = {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(
            "${QuietBoxUpdates.REPOSITORY}/blob/main/Docs/privacy-policy.md"
        )))
    }) { Text(stringResource(R.string.qb_privacy_policy)) }
    if (BuildConfig.PLAY_DISTRIBUTION) {
        @Suppress("DEPRECATION")
        val installedVersion = remember(context) {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        }
        Text("Version $installedVersion")
        TextButton(onClick = {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(
                "https://play.google.com/store/apps/details?id=${context.packageName}"
            )))
        }) { Text(stringResource(R.string.qb_check_on_google_play)) }
        return
    }
    val updater = remember(context) { QuietBoxUpdates(context) }
    val scope = rememberCoroutineScope()
    val progress = remember { MutableStateFlow(0f) }
    val downloadProgress by progress.collectAsState()
    var release by remember { mutableStateOf<QuietBoxRelease?>(null) }
    var verifiedApk by remember { mutableStateOf<File?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }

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
