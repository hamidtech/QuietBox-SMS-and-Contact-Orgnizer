package com.example.data.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import androidx.core.app.RemoteInput
import com.example.data.local.InboxMessageEntity
import com.example.data.local.PendingSmsDeletion
import com.example.data.local.QuietBoxDatabase
import com.example.domain.MessagePlatform
import com.example.domain.MessagePriority
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

internal const val ACTION_REPLY_SMS = "com.example.quietbox.REPLY_SMS"
internal const val ACTION_DELETE_SMS = "com.example.quietbox.DELETE_SMS"
internal const val ACTION_SPAM_CANDIDATE = "com.example.quietbox.SPAM_CANDIDATE"
internal const val REPLY_TEXT = "sms_reply"

class SmsNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != ACTION_REPLY_SMS && action != ACTION_DELETE_SMS && action != ACTION_SPAM_CANDIDATE) return
        val id = intent.data?.lastPathSegment?.toLongOrNull() ?: return
        val date = intent.data?.getQueryParameter("date")?.toLongOrNull() ?: return
        val reply = if (action == ACTION_REPLY_SMS) {
            RemoteInput.getResultsFromIntent(intent)?.getCharSequence(REPLY_TEXT)?.toString()?.trim()
                ?.takeIf(String::isNotEmpty) ?: return
        } else null

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val app = context.applicationContext
            val alerts = LocalNotificationHelper(app)
            try {
                if (!DeviceSms.isDefault(app)) return@launch
                val sms = readIncoming(app, id, date)
                if (sms == null) {
                    alerts.cancelIncomingSms(id)
                    return@launch
                }
                val dao = QuietBoxDatabase.getInstance(app).quietBoxDao()
                when (action) {
                    ACTION_REPLY_SMS -> {
                        DeviceSms.send(app, sms.address, requireNotNull(reply),
                            subscriptionId = sms.subscriptionId, reportFailure = true)
                        if (SmsSyncRepository(app).markDeviceSmsRead(id)) dao.markDeviceSmsRead(id)
                        alerts.showQueuedReply(sms.id, sms.address)
                    }
                    ACTION_DELETE_SMS -> {
                        val batch = UUID.randomUUID().toString()
                        val deadline = System.currentTimeMillis() + PendingSmsDeletes.WINDOW_MILLIS
                        val deletion = PendingSmsDeletion(id, batch, sms.address, sms.date, deadline)
                        if (dao.insertPendingSms(listOf(deletion)).single() != -1L) {
                            try {
                                PendingSmsDeletes.schedule(app, batch, deadline)
                            } catch (error: RuntimeException) {
                                dao.clearPendingSms(batch)
                                throw error
                            }
                        }
                        alerts.cancelIncomingSms(id)
                    }
                    ACTION_SPAM_CANDIDATE -> {
                        val sender = SmsSyncRepository(app).resolveContactName(sms.address)
                        dao.keepSpamCandidate(InboxMessageEntity(
                            sender = sender, senderHandle = sms.address, body = sms.body, subject = "",
                            platform = MessagePlatform.GOOGLE_MESSAGES.name, priority = MessagePriority.SPAM.name,
                            matchedRuleId = null, matchedRuleName = null, filterReason = "Spam candidate from notification",
                            externalSmsId = id, receivedAtMillis = sms.date, isRead = sms.isRead
                        ))
                        alerts.cancelIncomingSms(id)
                    }
                }
            } catch (_: RuntimeException) {
                when (action) {
                    ACTION_REPLY_SMS -> alerts.showSmsNotice("Could not complete quick reply", "Open QuietBox to check the conversation.")
                    ACTION_DELETE_SMS -> alerts.showSmsNotice("Could not queue deletion", "The SMS remains in your inbox.")
                    ACTION_SPAM_CANDIDATE -> alerts.showSmsNotice("Could not mark spam candidate", "Try again from the QuietBox inbox.")
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun readIncoming(context: Context, id: Long, date: Long): IncomingSms? {
        val projection = arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.READ, Telephony.Sms.SUBSCRIPTION_ID)
        return context.contentResolver.query(
            DeviceSms.uri(id), projection, "${Telephony.Sms.TYPE} = ? AND ${Telephony.Sms.DATE} = ?",
            arrayOf(Telephony.Sms.MESSAGE_TYPE_INBOX.toString(), date.toString()), null
        )?.use { cursor ->
            if (!cursor.moveToFirst()) null
            else IncomingSms(id, date, cursor.getString(0).orEmpty(), cursor.getString(1).orEmpty(),
                cursor.getInt(2) != 0, if (cursor.isNull(3)) null else cursor.getInt(3).takeIf { it >= 0 })
        }
    }

    private data class IncomingSms(
        val id: Long, val date: Long, val address: String, val body: String, val isRead: Boolean, val subscriptionId: Int?
    )
}
