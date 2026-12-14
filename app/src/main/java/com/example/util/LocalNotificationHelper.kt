package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.app.Person
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.data.privacy.MovedConversations
import com.example.domain.SmsNotificationPresentation
import com.example.ui.components.requiresQuietBoxAuthentication
import com.example.data.sms.ACTION_MARK_SMS_READ
import com.example.data.sms.ACTION_DELETE_SMS
import com.example.data.sms.ACTION_REPLY_SMS
import com.example.data.sms.ACTION_COPY_SMS_OTP
import com.example.data.sms.ACTION_UNDO_SPAM
import com.example.data.sms.SpamCandidateWorkflow
import com.example.domain.CategoryNotificationImportance
import com.example.domain.CategoryNotificationPolicy
import com.example.domain.VerificationCode
import com.example.ui.components.SpamCandidateActivity
import com.example.data.sms.DeviceSms
import com.example.data.sms.REPLY_TEXT
import com.example.data.sms.SmsNotificationActionReceiver
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class LocalNotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_URGENT = "quietbox_urgent_alerts"
        const val CHANNEL_SMS = "quietbox_sms"
        const val CHANNEL_CATALOG = "quietbox_catalog_status"
        const val CHANNEL_FOCUS = "quietbox_focus_shield"
        private const val SMS_ENTRIES = "quietbox.sms.entries"
        private const val SMS_POLICY = "quietbox.sms.policy"
        private const val SMS_PRESENTATION = "quietbox.sms.presentation"
        private const val CATALOG_PROGRESS_TAG = "filter-catalog-progress"
        private const val SMS_TAG_PREFIX = "incoming-sms-"
        private const val MAX_NOTIFICATION_MESSAGES = 25
        private val smsLock = Any()
        private val builtInCategoryChannels = setOf("bank", "operator", "store", "service", "official", "promotions", "bulk")
    }

    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val focusChannel = NotificationChannel(
                CHANNEL_FOCUS,
                "Focus Shield Milestones",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications when your scheduled Focus Shield session completes."
            }
            manager.createNotificationChannel(focusChannel)
            manager.createNotificationChannel(NotificationChannel(
                CHANNEL_CATALOG, "Filter catalog updates", NotificationManager.IMPORTANCE_DEFAULT
            ))
            // Android owns existing channel settings, including an explicit silent or blocked choice.
            fun registerSmsChannel(id: String, name: String, summary: String) {
                if (manager.getNotificationChannel(id) != null) return
                manager.createNotificationChannel(NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH).apply {
                    description = summary
                    enableVibration(true)
                })
            }
            registerSmsChannel(CHANNEL_SMS, "SMS", "Incoming SMS from conversations.")
            registerSmsChannel(CHANNEL_URGENT, "Urgent Message Alerts",
                "Local alerts for messages prioritized as urgent by your QuietBox filters.")
        }
    }

    fun syncCategoryChannels(categories: List<com.example.domain.SmsCategory>) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val builtIns = categories.filter { it.id in builtInCategoryChannels }
        if (builtIns.isEmpty()) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val group = "sms_categories"
        manager.createNotificationChannelGroup(android.app.NotificationChannelGroup(group, "Categories"))
        builtIns.forEach { category ->
            if (manager.getNotificationChannel(categoryChannel(category.id)) != null) return@forEach
            manager.createNotificationChannel(NotificationChannel(categoryChannel(category.id), category.name,
                NotificationManager.IMPORTANCE_HIGH).apply {
                this.group = group
                description = "Incoming SMS categorized as ${category.name}."
                enableVibration(true)
            })
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    data class SmsAlertSettings(val available: Boolean, val bannerSetting: Boolean, val vibrationSetting: Boolean)

    fun smsAlertSettings(channelId: String = CHANNEL_SMS): SmsAlertSettings {
        if (!hasNotificationPermission() || !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return SmsAlertSettings(false, false, false)
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return SmsAlertSettings(true, true, true)
        val channel = context.getSystemService(NotificationManager::class.java).getNotificationChannel(channelId)
            ?: return SmsAlertSettings(false, false, false)
        val available = channel.importance > NotificationManager.IMPORTANCE_NONE
        return SmsAlertSettings(available, channel.importance >= NotificationManager.IMPORTANCE_HIGH,
            available && channel.shouldVibrate())
    }

    private data class SmsEntry(
        val id: Long, val sender: String, val address: String, val body: String,
        val date: Long, val candidate: Boolean, val preview: Boolean, val verificationCode: Boolean = false
    ) {
        fun toBundle() = Bundle().apply {
            putLong("id", id)
            putString("sender", sender)
            putString("address", address)
            putString("body", body)
            putLong("date", date)
            putBoolean("candidate", candidate)
            putBoolean("preview", preview)
            putBoolean("verification_code", verificationCode)
        }

        companion object {
            fun fromBundle(bundle: Bundle) = SmsEntry(
                bundle.getLong("id"), bundle.getString("sender").orEmpty(),
                bundle.getString("address").orEmpty(), bundle.getString("body").orEmpty(),
                bundle.getLong("date"), bundle.getBoolean("candidate"), bundle.getBoolean("preview", true),
                bundle.getBoolean("verification_code") || VerificationCode.find(bundle.getString("body").orEmpty()) != null
            )
        }
    }

    private fun smsTag(address: String) = "$SMS_TAG_PREFIX${DeviceSms.numberKey(address)}"

    @Suppress("DEPRECATION")
    private fun notificationEntries(notification: android.app.Notification?) =
        notification?.extras?.getParcelableArrayList<Bundle>(SMS_ENTRIES)
            .orEmpty().map(SmsEntry::fromBundle)

    private fun conversationIntent(id: Long, address: String) = Intent(context, MainActivity::class.java)
        .setAction(Intent.ACTION_SENDTO)
        .setData(Uri.fromParts("smsto", address, id.toString()))

    private fun openConversation(id: Long, address: String): PendingIntent = PendingIntent.getActivity(
        context, 0, conversationIntent(id, address)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE
    )

    private fun conversationShortcutId(address: String) =
        "sms-${java.util.UUID.nameUUIDFromBytes(DeviceSms.numberKey(address).toByteArray(Charsets.UTF_8))}"

    private fun publishConversationShortcut(address: String, person: Person, icon: IconCompat): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !DeviceSms.canSendTo(address)) return null
        val id = conversationShortcutId(address)
        return runCatching {
            val shortcut = ShortcutInfoCompat.Builder(context, id)
                .setShortLabel(checkNotNull(person.name))
                .setIntent(conversationIntent(0, address)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK))
                .setLongLived(true)
                .setPerson(person)
                .setIcon(icon)
                .build()
            id.takeIf { ShortcutManagerCompat.pushDynamicShortcut(context, shortcut) }
        }.getOrNull()
    }

    private fun SmsNotificationPresentation.toBundle() = Bundle().apply {
        putBoolean("lock_screen_sender", senderOnLockScreen)
        putBoolean("hide_codes", hideVerificationCodes)
        putBoolean("bubbles", bubbles)
    }

    private fun savedPresentation(notification: android.app.Notification): SmsNotificationPresentation {
        val options = notification.extras?.getBundle(SMS_PRESENTATION) ?: return SmsNotificationPresentation()
        return SmsNotificationPresentation(options.getBoolean("lock_screen_sender"),
            options.getBoolean("hide_codes", true), options.getBoolean("bubbles"))
    }

    private fun smsAction(id: Long, date: Long, action: String, reply: Boolean = false): PendingIntent =
        PendingIntent.getBroadcast(
            context, 0, Intent(context, SmsNotificationActionReceiver::class.java)
                .setAction(action)
                .setData(Uri.Builder().scheme("quietbox-sms").authority("notification")
                    .appendPath(id.toString()).appendQueryParameter("date", date.toString()).build()),
            if (reply) PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_ONE_SHOT else PendingIntent.FLAG_IMMUTABLE
        )

    private fun pendingFeedbackAction(operationId: String, action: String): PendingIntent =
        PendingIntent.getBroadcast(
            context, 0, Intent(context, SmsNotificationActionReceiver::class.java)
                .setAction(action)
                .setData(Uri.Builder().scheme("quietbox-sms").authority("undo")
                    .appendPath(operationId).build())
                .putExtra("spam_operation_id", operationId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT
        )

    fun showIncomingSms(
        id: Long, sender: String, address: String, body: String, date: Long,
        urgent: Boolean = false, spamCandidateEligible: Boolean = false, alert: Boolean = true,
        categoryId: String? = null, policy: CategoryNotificationPolicy = CategoryNotificationPolicy(),
        presentation: SmsNotificationPresentation = SmsNotificationPresentation(),
        onlyIfActive: Boolean = false
    ) {
        if (policy.enabled == false || policy.muted == true) return
        synchronized(smsLock) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val tag = smsTag(address)
            val moved = MovedConversations(context)
            if (moved.contains(address)) {
                manager.cancel(tag, 0)
                if (alert && !onlyIfActive) showMovedNotification(manager, moved.silent())
                return
            }
            val previous = manager.activeNotifications.firstOrNull { it.tag == tag && it.id == 0 }?.notification
            val categoryChannel = categoryId?.let(::categoryChannel)?.takeIf {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.getNotificationChannel(it) != null
            }
            val channel = categoryChannel
                ?: if (!alert) existingSmsChannel(previous) ?: CHANNEL_SMS else if (urgent) CHANNEL_URGENT else CHANNEL_SMS
            if (!smsAlertSettings(channel).available) return
            val previousEntries = notificationEntries(previous)
            if (onlyIfActive && previousEntries.none { it.id == id && it.date == date }) return
            val preview = policy.preview != false && !requiresQuietBoxAuthentication(context)
            val otp = VerificationCode.find(body) != null
            val bodyAllowed = preview && !(presentation.hideVerificationCodes && otp)
            val stored = if (preview) previousEntries else previousEntries.map { it.copy(body = "", preview = false) }
            val entries = (stored.filterNot { it.id == id } +
                SmsEntry(id, sender.take(160), address.take(128), if (bodyAllowed) body.take(1_024) else "",
                    date, spamCandidateEligible, bodyAllowed, preview && otp))
                .sortedWith(compareBy(SmsEntry::date, SmsEntry::id)).takeLast(MAX_NOTIFICATION_MESSAGES)
            // Changing an existing notification's channel requires canceling that instance first.
            if (previous != null && Build.VERSION.SDK_INT >= 26 && existingSmsChannel(previous) != channel) {
                manager.cancel(tag, 0)
            }
            val avatar = NotificationAvatar.forSender(context, address)
            postConversation(tag, channel, entries, alert = alert && previousEntries.none { it.id == id },
                policy = policy, avatar = avatar, presentation = presentation)
        }
    }

    internal fun showIncomingFallback(address: String) = synchronized(smsLock) {
        val moved = MovedConversations(context)
        if (moved.contains(address)) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.cancel(smsTag(address), 0)
            showMovedNotification(manager, moved.silent())
        } else {
            showSmsNotice(context.getString(R.string.polish_new_sms), context.getString(R.string.qb_incoming_fallback))
        }
    }

    @SuppressLint("MissingPermission")
    private fun showMovedNotification(manager: NotificationManager, silent: Boolean) {
        if (!hasNotificationPermission() || !smsAlertSettings(CHANNEL_SMS).available) return
        val notice = NotificationCompat.Builder(context, CHANNEL_SMS)
            .setSmallIcon(R.drawable.ic_stat_quietbox)
            .setContentTitle(context.getString(R.string.privacy_moved_new))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAllowSystemGeneratedContextualActions(false)
            .setAutoCancel(true)
            .setSilent(silent)
            .build()
        runCatching { manager.notify("quietbox-generic-message", 0, notice) }
    }

    internal fun hideMovedNotifications(addresses: List<String>) = synchronized(smsLock) {
        val manager = context.getSystemService(NotificationManager::class.java)
        addresses.forEach { manager.cancel(smsTag(it), 0) }
        val keys = addresses.mapTo(hashSetOf(), DeviceSms::numberKey)
        com.example.data.sms.SmsSchedule.list(context)
            .filter { DeviceSms.numberKey(it.recipient) in keys }
            .forEach { clearOverdueSms(it.id) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val shortcuts = addresses.map(::conversationShortcutId)
            runCatching {
                ShortcutManagerCompat.disableShortcuts(context, shortcuts, null)
                ShortcutManagerCompat.removeLongLivedShortcuts(context, shortcuts)
            }
        }
    }

    private fun categoryChannel(id: String) = "sms_category_$id"

    private fun existingSmsChannel(notification: android.app.Notification?): String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) notification?.channelId else null

    private fun CategoryNotificationPolicy.toBundle() = Bundle().apply {
        enabled?.let { putBoolean("enabled", it) }
        vibration?.let { putBoolean("vibration", it) }
        preview?.let { putBoolean("preview", it) }
        muted?.let { putBoolean("muted", it) }
        sound?.let { putBoolean("sound", it) }
        importance?.let { putString("importance", it.name) }
    }

    private fun savedPolicy(notification: android.app.Notification): CategoryNotificationPolicy {
        val data = notification.extras?.getBundle(SMS_POLICY) ?: return CategoryNotificationPolicy()
        fun value(key: String) = if (data.containsKey(key)) data.getBoolean(key) else null
        return CategoryNotificationPolicy(value("enabled"), value("vibration"), value("preview"),
            value("muted"), value("sound"), data.getString("importance")?.let { name ->
                CategoryNotificationImportance.entries.firstOrNull { it.name == name }
            })
    }

    @SuppressLint("MissingPermission")
    private fun postConversation(
        tag: String, channel: String, entries: List<SmsEntry>, alert: Boolean,
        policy: CategoryNotificationPolicy = CategoryNotificationPolicy(),
        avatar: android.graphics.Bitmap? = null,
        presentation: SmsNotificationPresentation = SmsNotificationPresentation()
    ) {
        if (!hasNotificationPermission() || entries.isEmpty()) return
        if (MovedConversations(context).contains(entries.last().address)) {
            context.getSystemService(NotificationManager::class.java).cancel(tag, 0)
            return
        }
        if (policy.enabled == false || policy.muted == true) return
        val appLocked = requiresQuietBoxAuthentication(context)
        val visibleEntries = entries.map { entry ->
            if (appLocked || policy.preview == false ||
                (presentation.hideVerificationCodes && entry.verificationCode)) entry.copy(body = "", preview = false)
            else entry
        }
        val latest = visibleEntries.last()
        val senderName = latest.sender.ifBlank { latest.address }.ifBlank { context.getString(R.string.polish_unknown_sender) }
        val title = if (appLocked) context.getString(R.string.polish_new_sms) else senderName
        fun preview(entry: SmsEntry) = when {
            entry.preview -> entry.body
            entry.verificationCode && !appLocked && policy.preview != false -> context.getString(R.string.polish_verification_code)
            else -> context.getString(R.string.polish_new_sms)
        }
        val message = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_quietbox)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(when (policy.importance) {
                CategoryNotificationImportance.LOW -> NotificationCompat.PRIORITY_LOW
                CategoryNotificationImportance.DEFAULT -> NotificationCompat.PRIORITY_DEFAULT
                else -> NotificationCompat.PRIORITY_HIGH
            })
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicSmsNotification(channel, senderName.takeIf { presentation.senderOnLockScreen && !appLocked }))
            .setContentTitle(title)
            .setContentText(preview(latest))
            .setWhen(latest.date)
            .setShowWhen(true)
            .setContentIntent(openConversation(latest.id, latest.address))
            .setAutoCancel(true)
            .setAllowSystemGeneratedContextualActions(false)
            .setOnlyAlertOnce(!alert)
            .addExtras(Bundle().apply {
                putParcelableArrayList(SMS_ENTRIES, ArrayList(visibleEntries.map(SmsEntry::toBundle)))
                putBundle(SMS_POLICY, policy.toBundle())
                putBundle(SMS_PRESENTATION, presentation.toBundle())
            })
        val portrait = avatar.takeUnless { appLocked } ?: NotificationAvatar.brand(context)
        portrait?.let { message.setLargeIcon(it) }
        val icon = portrait?.let(IconCompat::createWithBitmap)
            ?: IconCompat.createWithResource(context, R.mipmap.ic_launcher_round)
        val person = Person.Builder().setName(title).setIcon(icon).build()
        val shortcut = if (appLocked) null else publishConversationShortcut(latest.address, person, icon)
        if (shortcut != null) {
            val self = Person.Builder().setName(context.getString(R.string.polish_you)).setKey("quietbox-self").build()
            val style = NotificationCompat.MessagingStyle(self).setGroupConversation(false)
            visibleEntries.forEach { style.addMessage(preview(it), it.date, person) }
            message.setStyle(style).setShortcutId(shortcut)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && presentation.bubbles && latest.preview && !latest.verificationCode) {
                message.setBubbleMetadata(NotificationCompat.BubbleMetadata.Builder(shortcut)
                    .setDesiredHeight(540).build())
            }
        } else {
            message.setStyle(NotificationCompat.BigTextStyle().setBigContentTitle(title)
                .bigText(visibleEntries.joinToString("\n", transform = ::preview)))
        }
        if (!alert) message.setSilent(true)
        if (alert && Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            val sound = if (policy.sound != false) NotificationCompat.DEFAULT_SOUND else 0
            val vibration = if (policy.vibration != false) NotificationCompat.DEFAULT_VIBRATE else 0
            message.setDefaults(sound or vibration)
        }

        val deviceLocked = context.getSystemService(android.app.KeyguardManager::class.java).isDeviceLocked
        message.addAction(NotificationCompat.Action.Builder(
            0, context.getString(R.string.audit_notif_read),
            smsAction(latest.id, latest.date, ACTION_MARK_SMS_READ)
        ).setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ)
            .setAuthenticationRequired(deviceLocked).setShowsUserInterface(false).build())

        val groupedDelete = entries.size > 1 || appLocked
        val deleteIntent = if (groupedDelete) PendingIntent.getActivity(context, 0,
            com.example.ui.components.NotificationDeleteActivity.intent(context,
                entries.map { com.example.data.sms.ReadTarget(it.id, it.address, it.date) }),
            PendingIntent.FLAG_IMMUTABLE)
        else smsAction(latest.id, latest.date, ACTION_DELETE_SMS)
        message.addAction(NotificationCompat.Action.Builder(0, context.getString(R.string.audit_notif_delete), deleteIntent)
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_DELETE)
            .setAuthenticationRequired(groupedDelete || deviceLocked).setShowsUserInterface(groupedDelete).build())

        val canCopyCode = latest.verificationCode && !appLocked && policy.preview != false
        if (canCopyCode) {
            message.addAction(NotificationCompat.Action.Builder(
                0, context.getString(R.string.audit_notif_copy), smsAction(latest.id, latest.date, ACTION_COPY_SMS_OTP)
            ).setAuthenticationRequired(deviceLocked).setShowsUserInterface(false).build())
        }

        if (latest.candidate) {
            val candidate = PendingIntent.getActivity(
                context, 0, SpamCandidateActivity.intent(context, latest.id, receivedAt = latest.date), PendingIntent.FLAG_IMMUTABLE
            )
            message.addAction(NotificationCompat.Action.Builder(0, context.getString(R.string.audit_notif_spam), candidate)
                .setAuthenticationRequired(true).setShowsUserInterface(true).build())
        }

        if (!canCopyCode && !appLocked && DeviceSms.canSendTo(latest.address)) {
            val input = RemoteInput.Builder(REPLY_TEXT).setLabel(context.getString(R.string.audit_notif_reply_prompt)).build()
            message.addAction(NotificationCompat.Action.Builder(
                0, context.getString(R.string.audit_notif_reply), smsAction(latest.id, latest.date, ACTION_REPLY_SMS, reply = true)
            ).addRemoteInput(input)
                .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
                .setShowsUserInterface(false)
                .build())
        }

        try {
            NotificationManagerCompat.from(context).notify(tag, 0, message.build())
        } catch (_: SecurityException) {
        }
    }

    private fun publicSmsNotification(channel: String, sender: String? = null) = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_stat_quietbox)
        .setContentTitle(sender ?: context.getString(R.string.polish_new_sms))
        .setCategory(NotificationCompat.CATEGORY_MESSAGE)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .build()

    internal fun activeIncomingTargets(): List<com.example.data.sms.ReadTarget> = synchronized(smsLock) {
        context.getSystemService(NotificationManager::class.java).activeNotifications
            .filter { it.tag?.startsWith(SMS_TAG_PREFIX) == true }
            .flatMap { active -> notificationEntries(active.notification) }
            .map { com.example.data.sms.ReadTarget(it.id, it.address, it.date) }
    }

    internal fun hasIncomingSms(id: Long): Boolean = synchronized(smsLock) {
        runCatching {
            context.getSystemService(NotificationManager::class.java).activeNotifications.any {
                it.tag?.startsWith(SMS_TAG_PREFIX) == true && notificationEntries(it.notification).any { row -> row.id == id }
            }
        }.getOrDefault(false)
    }

    fun cancelIncomingSms(id: Long) = cancelIncomingSms(setOf(id))

    fun cancelIncomingSms(ids: Set<Long>) {
        if (ids.isEmpty()) return
        synchronized(smsLock) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.activeNotifications.filter { it.tag?.startsWith(SMS_TAG_PREFIX) == true }.forEach { active ->
                val entries = notificationEntries(active.notification)
                if (entries.isEmpty() && active.tag?.removePrefix(SMS_TAG_PREFIX)?.toLongOrNull()?.let { it in ids } == true) {
                    manager.cancel(active.tag, active.id) // Clean up a notification from an older version.
                    return@forEach
                }
                val remaining = entries.filterNot { it.id in ids }
                if (remaining.size == entries.size) return@forEach
                if (remaining.isEmpty()) manager.cancel(active.tag, active.id)
                else postConversation(active.tag, existingSmsChannel(active.notification) ?: CHANNEL_SMS,
                    remaining, alert = false, policy = savedPolicy(active.notification),
                    avatar = NotificationAvatar.fromExisting(context, active.notification),
                    presentation = savedPresentation(active.notification))
            }
        }
    }

    fun refreshPresentation(presentation: SmsNotificationPresentation? = null) = synchronized(smsLock) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val appLocked = requiresQuietBoxAuthentication(context)
        val activeNotifications = manager.activeNotifications
        if (appLocked) {
            val overdue = com.example.data.sms.SmsSchedule.list(context).associateBy { "overdue-sms-${it.id}" }
            activeNotifications.filter { it.tag?.startsWith("overdue-sms-") == true }.forEach { active ->
                manager.cancel(active.tag, active.id)
                overdue[active.tag]?.let { showOverdueSms(it, silent = true) }
            }
        }
        activeNotifications.filter { it.tag?.startsWith(SMS_TAG_PREFIX) == true }.forEach { active ->
            val notification = active.notification
            val entries = notificationEntries(notification)
            val latest = entries.lastOrNull()
            if (latest == null) {
                if (appLocked) manager.cancel(active.tag, active.id)
                return@forEach
            }
            postConversation(active.tag, existingSmsChannel(notification) ?: CHANNEL_SMS,
                entries, alert = false, policy = savedPolicy(notification),
                avatar = if (appLocked) null else NotificationAvatar.forSender(context, latest.address),
                presentation = presentation ?: savedPresentation(notification))
        }
    }

    @SuppressLint("MissingPermission")
    private fun showFeedback(
        tag: String, title: String, address: String, timeout: Long, undo: PendingIntent? = null
    ) {
        if (!hasNotificationPermission() || timeout <= 0) return
        val notice = NotificationCompat.Builder(context, CHANNEL_SMS)
            .setSmallIcon(R.drawable.ic_stat_quietbox)
            .setContentTitle(title)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(openConversation(0, address))
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setTimeoutAfter(timeout)
            .setAutoCancel(true)
        if (undo != null) notice.addAction(NotificationCompat.Action.Builder(0, context.getString(R.string.polish_undo), undo)
            .setAuthenticationRequired(true).setShowsUserInterface(false).build())
        try {
            val manager = NotificationManagerCompat.from(context)
            manager.notify(tag, 0, notice.build())
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ manager.cancel(tag, 0) }, timeout)
            }
        } catch (_: SecurityException) {
        }
    }

    fun showQueuedReply(id: Long, address: String) {
        showFeedback("reply-sms-$id", "Reply queued", address, 4_000)
        cancelIncomingSms(id)
    }

    fun showSpamUndo(operationId: String, address: String) = showFeedback(
        "undo-spam-$operationId", "Moved to Spam", address, SpamCandidateWorkflow.NOTIFICATION_UNDO_MILLIS,
        pendingFeedbackAction(operationId, ACTION_UNDO_SPAM)
    )

    fun clearSpamFeedback(operationId: String) = NotificationManagerCompat.from(context).cancel("undo-spam-$operationId", 0)

    fun showSmsNotice(title: String, preview: String, channelId: String = CHANNEL_SMS) {
        if (!hasNotificationPermission()) return
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_quietbox)
            .setContentTitle(title)
            .setContentText(preview.take(120))
            .setStyle(NotificationCompat.BigTextStyle().bigText(preview))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(title, preview.hashCode(), notification)
        } catch (_: SecurityException) {
        }
    }

    @SuppressLint("MissingPermission")
    fun showCatalogProgress(stage: String, current: Long = 0, total: Long? = null) {
        if (!hasNotificationPermission()) return
        val percent = total?.takeIf { it > 0 }?.let {
            ((current.coerceIn(0, it).toDouble() / it.toDouble()) * 100).toInt()
        }
        val builder = NotificationCompat.Builder(context, CHANNEL_CATALOG)
            .setSmallIcon(R.drawable.ic_stat_quietbox)
            .setContentTitle("Filter catalog")
            .setContentText(if (percent == null) stage else "$stage · $percent%")
            .setProgress(if (percent == null) 0 else 100, percent ?: 0, percent == null)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        try {
            NotificationManagerCompat.from(context).notify(CATALOG_PROGRESS_TAG, 0, builder.build())
        } catch (_: SecurityException) { }
    }

    fun clearCatalogProgress() {
        NotificationManagerCompat.from(context).cancel(CATALOG_PROGRESS_TAG, 0)
    }

    @SuppressLint("MissingPermission")
    internal fun showOverdueSms(sms: com.example.data.sms.ScheduledSms, silent: Boolean = false) {
        if (!hasNotificationPermission() || MovedConversations(context).contains(sms.recipient)) return
        fun action(name: String): PendingIntent = PendingIntent.getBroadcast(context, 0,
            Intent(context, com.example.data.sms.ScheduledSmsReceiver::class.java)
                .setAction(name)
                .setData(Uri.Builder().scheme("quietbox-schedule").authority("overdue")
                    .appendPath(sms.id).appendQueryParameter("time", sms.sendAt.toString())
                    .appendQueryParameter("revision", sms.revision.toString()).build()),
            PendingIntent.FLAG_IMMUTABLE)
        val time = android.text.format.DateFormat.getDateFormat(context).format(java.util.Date(sms.sendAt)) +
            " " + android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date(sms.sendAt))
        val appLocked = requiresQuietBoxAuthentication(context)
        val preview = if (appLocked) "Open QuietBox to review the scheduled message."
        else "To: ${sms.recipient} · Planned: $time · " +
            (sms.subscriptionId?.let { id -> DeviceSms.activeLines(context).firstOrNull { it.id == id }?.label
                ?: "Selected SIM unavailable" } ?: "Default SIM")
        val notice = NotificationCompat.Builder(context, CHANNEL_SMS)
            .setSmallIcon(R.drawable.ic_stat_quietbox)
            .setContentTitle("Overdue scheduled SMS")
            .setContentText(preview)
            .setStyle(NotificationCompat.BigTextStyle().bigText(preview))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicSmsNotification(CHANNEL_SMS))
            .setContentIntent(openConversation(0, sms.recipient))
            .setSilent(silent)
            .setOnlyAlertOnce(true)
        if (!appLocked) {
            notice.addAction(NotificationCompat.Action.Builder(0, "Send Now",
                action(com.example.data.sms.SmsSchedule.SEND_NOW)).setAuthenticationRequired(true).build())
            notice.addAction(NotificationCompat.Action.Builder(0, context.getString(R.string.audit_notif_delete),
                action(com.example.data.sms.SmsSchedule.DELETE_OVERDUE)).setAuthenticationRequired(true).build())
        }
        try {
            NotificationManagerCompat.from(context).notify("overdue-sms-${sms.id}", 0, notice.build())
        } catch (_: SecurityException) { }
    }

    internal fun clearOverdueSms(id: String) {
        NotificationManagerCompat.from(context).cancel("overdue-sms-$id", 0)
    }

    fun showFocusCompleted(label: String, minutes: Int, blockedCount: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            9001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_FOCUS)
            .setSmallIcon(R.drawable.ic_stat_quietbox)
            .setContentTitle("$label Complete (${minutes}m)")
            .setContentText("QuietBox shielded you from $blockedCount distraction(s) during focus.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(9001, notification)
        } catch (_: SecurityException) {
        }
    }
}
