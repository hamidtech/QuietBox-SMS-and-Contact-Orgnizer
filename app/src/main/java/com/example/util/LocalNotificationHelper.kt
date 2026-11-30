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
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.example.data.sms.ACTION_DELETE_SMS
import com.example.data.sms.ACTION_REPLY_SMS
import com.example.data.sms.ACTION_SPAM_CANDIDATE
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
        const val CHANNEL_FOCUS = "quietbox_focus_shield"
    }

    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val urgentChannel = NotificationChannel(
                CHANNEL_URGENT,
                "Urgent Message Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Local alerts for messages prioritized as urgent by your QuietBox filters."
            }
            val focusChannel = NotificationChannel(
                CHANNEL_FOCUS,
                "Focus Shield Milestones",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications when your scheduled Focus Shield session completes."
            }
            manager.createNotificationChannel(urgentChannel)
            manager.createNotificationChannel(focusChannel)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_SMS, "SMS", NotificationManager.IMPORTANCE_DEFAULT)
            )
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

    fun smsNotificationsAvailable(): Boolean {
        if (!hasNotificationPermission() || !NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val channel = context.getSystemService(NotificationManager::class.java).getNotificationChannel(CHANNEL_SMS)
        return channel?.importance != NotificationManager.IMPORTANCE_NONE
    }

    private fun smsTag(id: Long) = "incoming-sms-$id"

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
            if (reply) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_IMMUTABLE
        )

    @SuppressLint("MissingPermission") // A concurrent permission revocation is handled below.
    fun showIncomingSms(id: Long, sender: String, address: String, body: String, date: Long, urgent: Boolean = false) {
        if (!hasNotificationPermission()) return
        val message = NotificationCompat.Builder(context, if (urgent) CHANNEL_URGENT else CHANNEL_SMS)
            .setSmallIcon(R.drawable.ic_stat_quietbox)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(if (urgent) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentTitle(sender)
            .setContentText(body.take(4_096))
            .setStyle(NotificationCompat.BigTextStyle().bigText(body.take(4_096)))
            .setWhen(date)
            .setShowWhen(true)
            .setContentIntent(openConversation(id, address))
            .setAutoCancel(true)
            .setAllowSystemGeneratedContextualActions(false)

        if (DeviceSms.canSendTo(address)) {
            val input = RemoteInput.Builder(REPLY_TEXT).setLabel("Reply by SMS").build()
            message.addAction(NotificationCompat.Action.Builder(
                0, "Reply", smsAction(id, date, ACTION_REPLY_SMS, reply = true)
            ).addRemoteInput(input)
                .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
                .setShowsUserInterface(false)
                .build())
        }

        message.addAction(NotificationCompat.Action.Builder(
            0, "Delete", smsAction(id, date, ACTION_DELETE_SMS)
        ).setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_DELETE)
            .setAuthenticationRequired(true)
            .setShowsUserInterface(false)
            .build())
        message.addAction(NotificationCompat.Action.Builder(
            0, "Spam candidate", smsAction(id, date, ACTION_SPAM_CANDIDATE)
        ).setAuthenticationRequired(true)
            .setShowsUserInterface(false)
            .build())
        try {
            NotificationManagerCompat.from(context).notify(smsTag(id), 0, message.build())
        } catch (_: SecurityException) {
        }
    }

    fun cancelIncomingSms(id: Long) = NotificationManagerCompat.from(context).cancel(smsTag(id), 0)

    @SuppressLint("MissingPermission")
    fun showQueuedReply(id: Long, address: String) {
        if (!hasNotificationPermission()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_SMS)
            .setSmallIcon(R.drawable.ic_stat_quietbox)
            .setContentTitle("Reply queued")
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(openConversation(id, address))
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setTimeoutAfter(4_000)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(smsTag(id), 0, notification)
        } catch (_: SecurityException) {
        }
    }

    fun showSmsNotice(title: String, preview: String) {
        if (!hasNotificationPermission()) return
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_SMS)
            .setSmallIcon(R.drawable.ic_stat_quietbox)
            .setContentTitle(title)
            .setContentText(preview.take(120))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(title, preview.hashCode(), notification)
        } catch (_: SecurityException) {
        }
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
