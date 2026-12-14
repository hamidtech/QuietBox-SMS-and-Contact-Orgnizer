package com.example.ui.screens

import com.example.ui.components.BackIconButton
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.GppBad
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.FocusAndPrivacyPrefs
import com.example.data.local.Accent
import com.example.data.local.AppFont
import com.example.data.local.ThemeMode
import com.example.data.sms.ScheduledSms
import com.example.data.sms.ScheduledSmsStatus
import com.example.ui.components.scheduledSmsLabel
import com.example.ui.components.SmsNotificationAccess
import android.text.format.DateFormat
import kotlinx.coroutines.flow.first
import java.util.Date
import com.example.data.local.SwipeDelete
import com.example.data.updates.QuietBoxUpdates
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

enum class SettingsGroup(val title: Int) {
    MESSAGING(R.string.qb_settings_group_messaging),
    ORGANIZATION(R.string.qb_settings_group_organization),
    APP(R.string.qb_settings_group_app)
}

enum class SettingsSection(val title: Int, val detail: Int, val group: SettingsGroup, val icon: ImageVector) {
    INBOX(R.string.qb_section_inbox, R.string.qb_section_inbox_detail, SettingsGroup.MESSAGING, Icons.Outlined.Inbox),
    CONVERSATIONS(R.string.qb_section_conversations, R.string.qb_section_conversations_detail, SettingsGroup.MESSAGING, Icons.Outlined.ChatBubbleOutline),
    SCHEDULED(R.string.qb_section_scheduled, R.string.qb_section_scheduled_detail, SettingsGroup.MESSAGING, Icons.Outlined.Schedule),
    NOTIFICATIONS(R.string.qb_section_notifications, R.string.qb_section_notifications_detail, SettingsGroup.MESSAGING, Icons.Outlined.NotificationsNone),
    CATEGORIES(R.string.qb_section_categories, R.string.qb_section_categories_detail, SettingsGroup.ORGANIZATION, Icons.Outlined.Category),
    FILTER_UPDATES(R.string.qb_section_filter_updates, R.string.qb_section_filter_updates_detail, SettingsGroup.ORGANIZATION, Icons.Outlined.FilterAlt),
    CLEANUP(R.string.qb_section_cleanup, R.string.qb_section_cleanup_detail, SettingsGroup.ORGANIZATION, Icons.Outlined.CleaningServices),
    TRASH(R.string.qb_section_trash, R.string.qb_section_trash_detail, SettingsGroup.ORGANIZATION, Icons.Outlined.DeleteOutline),
    FOCUS(R.string.qb_section_focus, R.string.qb_section_focus_detail, SettingsGroup.ORGANIZATION, Icons.Outlined.Snooze),
    APPEARANCE(R.string.qb_section_appearance, R.string.qb_section_appearance_detail, SettingsGroup.APP, Icons.Outlined.DarkMode),
    PRIVACY(R.string.qb_section_privacy, R.string.qb_section_privacy_detail, SettingsGroup.APP, Icons.Outlined.Lock),
    BACKUP(R.string.qb_section_backup, R.string.qb_section_backup_detail, SettingsGroup.APP, Icons.Outlined.Backup),
    ABOUT(R.string.qb_section_about, R.string.qb_section_about_detail, SettingsGroup.APP, Icons.Outlined.Info)
}

@Composable
fun SettingsHome(
    onOpen: (SettingsSection) -> Unit,
    onBack: () -> Unit,
    onWelcome: () -> Unit,
    onTutorial: () -> Unit = {}
) {
    var query by rememberSaveable { mutableStateOf("") }
    SettingsPage(
        stringResource(R.string.qb_settings), onBack,
        footer = {
            QuietBoxSearch(query, { query = it }, stringResource(R.string.qb_search_settings),
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp))
            Text(
                "With love ❤️ Hamid",
                Modifier.padding(vertical = 12.dp),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    ) {
        val needle = query.trim()
        val welcome = stringResource(R.string.qb_replay_welcome)
        val showWelcome = welcome.contains(needle, ignoreCase = true) ||
            "welcome onboarding introduction راهنما شروع".contains(needle, ignoreCase = true)
        val tutorial = stringResource(R.string.tutorial_title)
        val showTutorial = listOf(tutorial, stringResource(R.string.tutorial_search_terms))
            .any { it.contains(needle, ignoreCase = true) }
        val matches = SettingsSection.entries.filterNot { it == SettingsSection.FILTER_UPDATES }.filter { section ->
            val keywords = when (section) {
                SettingsSection.CONVERSATIONS -> "reply quote reaction chat wallpaper"
                SettingsSection.APPEARANCE -> "color background wallpaper theme"
                SettingsSection.NOTIFICATIONS -> "banner heads-up vibration mark read popup"
                SettingsSection.TRASH -> "otp verification restore undo delete"
                SettingsSection.CATEGORIES -> "catalog update refresh filters github قواعد بروزرسانی کاتالوگ"
                SettingsSection.CLEANUP -> "swipe search bulk filter sender spam learning feedback block weekly review مرور هفتگی هرزنامه یادگیری مسدود"
                SettingsSection.INBOX -> "swipe search inbox"
                else -> ""
            }
            listOf(stringResource(section.title), stringResource(section.detail), keywords)
                .any { it.contains(needle, ignoreCase = true) }
        }
        if (matches.isEmpty() && !showWelcome && !showTutorial) {
            Text(stringResource(R.string.qb_settings_no_results), style = MaterialTheme.typography.bodyMedium)
        }
        SettingsGroup.entries.forEach { group ->
            val sections = matches.filter { it.group == group }
            val includeWelcome = group == SettingsGroup.APP && showWelcome
            val includeTutorial = group == SettingsGroup.APP && showTutorial
            if (sections.isNotEmpty() || includeWelcome || includeTutorial) {
                Text(
                    stringResource(group.title),
                    Modifier.padding(start = 8.dp, top = 8.dp),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge
                )
                Column {
                    sections.forEach { section ->
                        SettingsLink(
                            stringResource(section.title),
                            stringResource(section.detail),
                            vector = section.icon
                        ) { onOpen(section) }
                    }
                    if (includeWelcome) {
                        SettingsLink(welcome, vector = Icons.Outlined.HelpOutline, onClick = onWelcome)
                    }
                    if (includeTutorial) {
                        SettingsLink(tutorial, vector = Icons.Outlined.HelpOutline, onClick = onTutorial)
                    }
                }
            }
        }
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
            BackIconButton(onClick = onBack)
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
    vector: ImageVector? = null,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val tint = MaterialTheme.colorScheme.primary
        if (icon != null || vector != null) {
            if (icon != null) Icon(painterResource(icon), null, Modifier.size(24.dp), tint)
            else if (vector != null) Icon(vector, null, Modifier.size(24.dp), tint)
            Spacer(Modifier.width(12.dp))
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
    SettingChoice("Theme", prefs.appearance.mode, ThemeMode.entries, ThemeMode::label, Icons.Outlined.Contrast, onTheme)
    SettingChoice("Accent color", prefs.appearance.accent, Accent.entries, Accent::label, Icons.Outlined.ColorLens, onAccent)
    SettingChoice("Font", prefs.appearance.font, AppFont.entries, AppFont::label, Icons.Outlined.FormatSize, onFont)
    SettingChoice("Inbox chip palette", prefs.chipPalette, ChipPalette.entries, ChipPalette::label, Icons.Outlined.Style, onChipPalette)
    var previewUnread by rememberSaveable { mutableStateOf(false) }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.polish_appearance_preview), style = MaterialTheme.typography.titleMedium)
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
fun <T> SettingChoice(
    title: String,
    selected: T,
    choices: List<T>,
    label: (T) -> String,
    icon: ImageVector? = null,
    onSelect: (T) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        SettingsLink(title, label(selected), vector = icon) { expanded = true }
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
    SettingChoice("Swipe to delete in Cleanup", prefs.swipeDelete, SwipeDelete.entries, SwipeDelete::label, Icons.Outlined.Swipe, onSwipeDelete)
    SettingToggle(stringResource(R.string.qb_spam_detection), stringResource(R.string.qb_spam_detection_detail),
        prefs.persianSpamEnabled, Icons.Outlined.GppBad, onPersianSpam)
}

@Composable
fun NotificationSettings(enabled: Boolean, hasPermission: Boolean, onToggle: (Boolean) -> Unit) {
    val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), onToggle)
    SmsNotificationAccess(showEnabled = true)
    val context = LocalContext.current
    val repo = remember(context) { com.example.data.local.UserPreferencesRepository(context.applicationContext) }
    val policies by repo.notificationPolicies.collectAsState(initial = com.example.domain.CategoryNotificationPolicies())
    val scope = rememberCoroutineScope()
    fun updatePresentation(change: (com.example.domain.SmsNotificationPresentation) -> com.example.domain.SmsNotificationPresentation) {
        scope.launch {
            repo.updateNotificationPolicies { it.copy(presentation = change(it.presentation)) }
            val presentation = repo.notificationPolicies.first().presentation
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.example.util.LocalNotificationHelper(context.applicationContext).refreshPresentation(presentation)
            }
        }
    }
    SettingToggle(stringResource(R.string.qb_notification_lock_screen_sender),
        stringResource(R.string.qb_notification_lock_screen_sender_detail), policies.presentation.senderOnLockScreen,
        Icons.Outlined.Lock) { enabled -> updatePresentation { it.copy(senderOnLockScreen = enabled) } }
    SettingToggle(stringResource(R.string.qb_notification_hide_codes),
        stringResource(R.string.qb_notification_hide_codes_detail), policies.presentation.hideVerificationCodes,
        Icons.Outlined.VisibilityOff) { enabled -> updatePresentation { it.copy(hideVerificationCodes = enabled) } }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        SettingToggle(stringResource(R.string.qb_notification_bubbles),
            stringResource(R.string.qb_notification_bubbles_detail), policies.presentation.bubbles,
            Icons.Outlined.NotificationsActive) { enabled -> updatePresentation { it.copy(bubbles = enabled) } }
    }
    SettingToggle("QuietBox alerts", "Show reminders when a Focus session ends.", enabled && hasPermission, Icons.Outlined.NotificationsActive) { on ->
        if (on && !hasPermission && Build.VERSION.SDK_INT >= 33) notify.launch(Manifest.permission.POST_NOTIFICATIONS)
        else onToggle(on)
    }
}

@Composable
fun PrivacySettings(redact: Boolean, onToggle: (Boolean) -> Unit, onWipe: () -> Unit,
    onManageMoved: () -> Unit = {}) {
    var showWipe by rememberSaveable { mutableStateOf(false) }
    com.example.ui.components.AppLockSettings()
    HorizontalDivider(Modifier.padding(vertical = 8.dp))
    TextButton(onClick = onManageMoved) { Text(stringResource(R.string.privacy_moved_manage)) }
    HorizontalDivider(Modifier.padding(vertical = 8.dp))
    SettingToggle("Hide screen contents", "Block screenshots and previews in Recent apps.", redact, Icons.Outlined.VisibilityOff, onToggle)
    TextButton(onClick = { showWipe = true }) {
        Text(stringResource(R.string.polish_wipe), color = MaterialTheme.colorScheme.error)
    }
    if (showWipe) {
        AlertDialog(
            onDismissRequest = { showWipe = false },
            title = { Text(stringResource(R.string.polish_wipe_title)) },
            text = { Text(stringResource(R.string.polish_wipe_scope)) },
            confirmButton = { TextButton(onClick = { showWipe = false; onWipe() }) { Text(stringResource(R.string.polish_clear)) } },
            dismissButton = { TextButton(onClick = { showWipe = false }) { Text(stringResource(R.string.tutorial_cancel)) } }
        )
    }
}

@Composable
fun ScheduledSettings(items: List<ScheduledSms>, contacts: List<com.example.domain.DeviceContact>,
    onCancel: (ScheduledSms) -> Unit, onEdit: (ScheduledSms, String, Long, Int?) -> Unit = { _, _, _, _ -> },
    onSendNow: (ScheduledSms) -> Unit = {}) {
    val byNumber = remember(contacts) {
        buildMap {
            contacts.sortedByDescending { it.isStarred }.forEach { contact ->
                contact.phones.forEach { putIfAbsent(com.example.data.sms.DeviceSms.numberKey(it), contact.displayName) }
            }
        }
    }
    val context = LocalContext.current
    Text(stringResource(R.string.qb_scheduled_timing_note), style = MaterialTheme.typography.bodySmall)
    if (items.isEmpty()) Text(stringResource(R.string.polish_empty_scheduled), style = MaterialTheme.typography.bodyMedium)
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
            com.example.ui.components.ScheduledMessageActions(item, onCancel, onEdit, onSendNow)
        }
        HorizontalDivider()
    }
}

@Composable
fun SettingToggle(
    title: String,
    description: String,
    checked: Boolean,
    icon: ImageVector? = null,
    update: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = update)
            .heightIn(min = 52.dp).padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon?.let {
            Icon(it, contentDescription = null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Column(Modifier.weight(1f)) {
            Text(title)
            if (description.isNotBlank()) {
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked, onCheckedChange = null)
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
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Text("Version ${updater.installedVersion}")
    Text("Text SMS and spam cleanup. Messages and model feedback stay on your device.",
        style = MaterialTheme.typography.bodySmall)
    TextButton(onClick = {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(QuietBoxUpdates.REPOSITORY)))
    }) { Text(stringResource(R.string.polish_github_source)) }
    Button(enabled = !busy, onClick = {
        scope.launch {
            busy = true
            status = "Checking GitHub…"
            try {
                val page = updater.check()
                if (page == null) {
                    status = "QuietBox is up to date."
                } else {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(page)))
                    status = "New version available on GitHub."
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                status = error.message ?: "Could not check for updates."
            } finally {
                busy = false
            }
        }
    }) { Text(stringResource(R.string.polish_updates)) }
    status?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
}
