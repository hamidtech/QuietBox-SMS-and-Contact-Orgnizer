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
        val date: Long, val candidate: Boolean, val preview: Boolean
    ) {
        fun toBundle() = Bundle().apply {
            putLong("id", id)
            putString("sender", sender)
            putString("address", address)
            putString("body", body)
            putLong("date", date)
            putBoolean("candidate", candidate)
            putBoolean("preview", preview)
        }

        companion object {
            fun fromBundle(bundle: Bundle) = SmsEntry(
                bundle.getLong("id"), bundle.getString("sender").orEmpty(),
                bundle.getString("address").orEmpty(), bundle.getString("body").orEmpty(),
                bundle.getLong("date"), bundle.getBoolean("candidate"), bundle.getBoolean("preview", true)
            )
        }
    }

    private fun smsTag(address: String) = "$SMS_TAG_PREFIX${DeviceSms.numberKey(address)}"

    @Suppress("DEPRECATION")
    private fun notificationEntries(notification: android.app.Notification?) =
        notification?.extras?.getParcelableArrayList<Bundle>(SMS_ENTRIES)
            .orEmpty().map(SmsEntry::fromBundle)

    private fun openConversation(id: Long, address: String): PendingIntent = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_SENDTO)
            .setData(Uri.fromParts("smsto", address, id.toString()))
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE
    )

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
        categoryId: String? = null, policy: CategoryNotificationPolicy = CategoryNotificationPolicy()
    ) {
        if (policy.enabled == false || policy.muted == true) return
        synchronized(smsLock) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val tag = smsTag(address)
            val previous = manager.activeNotifications.firstOrNull { it.tag == tag && it.id == 0 }?.notification
            val categoryChannel = categoryId?.let(::categoryChannel)?.takeIf {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.getNotificationChannel(it) != null
            }
            val channel = categoryChannel
                ?: if (!alert) existingSmsChannel(previous) ?: CHANNEL_SMS else if (urgent) CHANNEL_URGENT else CHANNEL_SMS
            if (!smsAlertSettings(channel).available) return
            val previousEntries = notificationEntries(previous)
            val preview = policy.preview != false
            val stored = if (preview) previousEntries else previousEntries.map { it.copy(body = "", preview = false) }
            val entries = (stored.filterNot { it.id == id } +
                SmsEntry(id, sender.take(160), address.take(128), if (preview) body.take(1_024) else "",
                    date, spamCandidateEligible, preview))
                .sortedWith(compareBy(SmsEntry::date, SmsEntry::id)).takeLast(MAX_NOTIFICATION_MESSAGES)
            // Changing an existing notification's channel requires canceling that instance first.
            if (previous != null && Build.VERSION.SDK_INT >= 26 && existingSmsChannel(previous) != channel) {
                manager.cancel(tag, 0)
            }
            val avatar = NotificationAvatar.forSender(context, address)
            postConversation(tag, channel, entries, alert = alert && previousEntries.none { it.id == id },
                policy = policy, avatar = avatar)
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
        avatar: android.graphics.Bitmap? = null
    ) {
        if (!hasNotificationPermission() || entries.isEmpty()) return
        val latest = entries.last()
        val senderName = latest.sender.ifBlank { latest.address }.ifBlank { "Unknown sender" }
        val preview = if (latest.preview) latest.body else "New SMS"
        val expandedPreview = entries.joinToString("\n") { if (it.preview) it.body else "New SMS" }
        val style = NotificationCompat.BigTextStyle()
            .setBigContentTitle(senderName)
            .bigText(expandedPreview)
        val otp = latest.body.takeIf { latest.preview }?.let(VerificationCode::find)
        val message = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_quietbox)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(when (policy.importance) {
                CategoryNotificationImportance.LOW -> NotificationCompat.PRIORITY_LOW
                CategoryNotificationImportance.DEFAULT -> NotificationCompat.PRIORITY_DEFAULT
                else -> NotificationCompat.PRIORITY_HIGH
            })
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicSmsNotification(channel))
            .setContentTitle(senderName)
            .setContentText(preview)
            .setStyle(style)
            .setWhen(latest.date)
            .setShowWhen(true)
            .setContentIntent(openConversation(latest.id, latest.address))
            .setAutoCancel(true)
            .setAllowSystemGeneratedContextualActions(false)
            .setOnlyAlertOnce(!alert)
            .addExtras(Bundle().apply {
                putParcelableArrayList(SMS_ENTRIES, ArrayList(entries.map(SmsEntry::toBundle)))
                putBundle(SMS_POLICY, policy.toBundle())
            })
        (avatar ?: NotificationAvatar.brand(context))?.let { message.setLargeIcon(it) }
        if (!alert) message.setSilent(true)
        if (alert && Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            val sound = if (policy.sound != false) NotificationCompat.DEFAULT_SOUND else 0
            val vibration = if (policy.vibration != false) NotificationCompat.DEFAULT_VIBRATE else 0
            message.setDefaults(sound or vibration)
        }

        if (otp != null) {
            message.addAction(NotificationCompat.Action.Builder(
                0, "Copy code $otp", smsAction(latest.id, latest.date, ACTION_COPY_SMS_OTP)
            ).setAuthenticationRequired(true).setShowsUserInterface(false).build())
        } else if (DeviceSms.canSendTo(latest.address)) {
            val input = RemoteInput.Builder(REPLY_TEXT).setLabel("Reply by SMS").build()
            message.addAction(NotificationCompat.Action.Builder(
                0, "Reply", smsAction(latest.id, latest.date, ACTION_REPLY_SMS, reply = true)
            ).addRemoteInput(input)
                .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
                .setShowsUserInterface(false)
                .build())
        }

        message.addAction(NotificationCompat.Action.Builder(
            0, "Read",
            smsAction(latest.id, latest.date, ACTION_MARK_SMS_READ)
        ).setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ)
            .setAuthenticationRequired(true).setShowsUserInterface(false).build())

        if (latest.candidate) {
            val candidate = PendingIntent.getActivity(
                context, 0, SpamCandidateActivity.intent(context, latest.id, receivedAt = latest.date), PendingIntent.FLAG_IMMUTABLE
            )
            message.addAction(NotificationCompat.Action.Builder(0, "Spam", candidate)
                .setAuthenticationRequired(true).setShowsUserInterface(true).build())
        }

        val groupedDelete = entries.size > 1
        val deleteIntent = if (groupedDelete) PendingIntent.getActivity(context, 0,
            com.example.ui.components.NotificationDeleteActivity.intent(context,
                entries.map { com.example.data.sms.ReadTarget(it.id, it.address, it.date) }),
            PendingIntent.FLAG_IMMUTABLE)
        else smsAction(latest.id, latest.date, ACTION_DELETE_SMS)
        message.addAction(NotificationCompat.Action.Builder(0, "Delete", deleteIntent)
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_DELETE)
            .setAuthenticationRequired(true).setShowsUserInterface(groupedDelete).build())

        try {
            NotificationManagerCompat.from(context).notify(tag, 0, message.build())
        } catch (_: SecurityException) {
        }
    }

    private fun publicSmsNotification(channel: String) = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_stat_quietbox)
        .setContentTitle("New SMS")
        .setCategory(NotificationCompat.CATEGORY_MESSAGE)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .build()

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
                    avatar = NotificationAvatar.fromExisting(context, active.notification))
            }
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
        if (undo != null) notice.addAction(NotificationCompat.Action.Builder(0, "Undo", undo)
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
    internal fun showOverdueSms(sms: com.example.data.sms.ScheduledSms) {
        if (!hasNotificationPermission()) return
        fun action(name: String): PendingIntent = PendingIntent.getBroadcast(context, 0,
            Intent(context, com.example.data.sms.ScheduledSmsReceiver::class.java)
                .setAction(name)
                .setData(Uri.Builder().scheme("quietbox-schedule").authority("overdue")
                    .appendPath(sms.id).appendQueryParameter("time", sms.sendAt.toString()).build()),
            PendingIntent.FLAG_IMMUTABLE)
        val time = android.text.format.DateFormat.getDateFormat(context).format(java.util.Date(sms.sendAt)) +
            " " + android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date(sms.sendAt))
        val preview = "To: ${sms.recipient} · Planned: $time · " +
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
            .setOnlyAlertOnce(true)
            .addAction(NotificationCompat.Action.Builder(0, "Send Now",
                action(com.example.data.sms.SmsSchedule.SEND_NOW)).setAuthenticationRequired(true).build())
            .addAction(NotificationCompat.Action.Builder(0, "Delete",
                action(com.example.data.sms.SmsSchedule.DELETE_OVERDUE)).setAuthenticationRequired(true).build())
            .build()
        try {
            NotificationManagerCompat.from(context).notify("overdue-sms-${sms.id}", 0, notice)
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
