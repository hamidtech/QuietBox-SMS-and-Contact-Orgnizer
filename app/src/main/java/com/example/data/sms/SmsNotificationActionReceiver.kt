package com.example.data.sms

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PersistableBundle
import android.provider.Telephony
import androidx.core.app.RemoteInput
import androidx.room.withTransaction
import androidx.work.await
import com.example.data.local.PendingSmsDeletion
import com.example.data.local.QuietBoxDatabase
import com.example.domain.VerificationCode
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

internal const val ACTION_REPLY_SMS = "com.example.quietbox.REPLY_SMS"
internal const val ACTION_DELETE_SMS = "com.example.quietbox.DELETE_SMS"
internal const val ACTION_MARK_SMS_READ = "com.example.quietbox.MARK_SMS_READ"
internal const val ACTION_COPY_SMS_OTP = "com.example.quietbox.COPY_SMS_OTP"
internal const val ACTION_UNDO_NOTIFICATION_DELETE = "com.example.quietbox.UNDO_NOTIFICATION_DELETE"
internal const val ACTION_UNDO_SPAM = "com.example.quietbox.UNDO_SPAM"
internal const val REPLY_TEXT = "sms_reply"

class SmsNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in setOf(ACTION_REPLY_SMS, ACTION_DELETE_SMS, ACTION_COPY_SMS_OTP,
                ACTION_UNDO_NOTIFICATION_DELETE, ACTION_UNDO_SPAM, ACTION_MARK_SMS_READ)
        ) return

        val app = context.applicationContext
        if (!DeviceSms.isDefault(app)) return
        if (action != ACTION_REPLY_SMS && app.getSystemService(KeyguardManager::class.java).isDeviceLocked) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val alerts = LocalNotificationHelper(app)
            try {
                val data = intent.data ?: return@launch
                val target = data.lastPathSegment ?: return@launch
                val database = QuietBoxDatabase.getInstance(app)
                val dao = database.quietBoxDao()
                when (action) {
                    ACTION_UNDO_NOTIFICATION_DELETE -> {
                        val rows = dao.getPendingSms(target)
                        if (dao.undoPendingSms(target, System.currentTimeMillis()) > 0) {
                            alerts.clearNotificationDeleteFeedback(target)
                            for (row in rows) {
                                val sms = readIncoming(app, row.externalSmsId, row.receivedAtMillis)
                                if (sms != null && !sms.isRead) {
                                    alerts.showIncomingSms(row.externalSmsId, SmsSyncRepository(app).resolveContactName(sms.address),
                                        sms.address, sms.body, row.receivedAtMillis,
                                        spamCandidateEligible = SpamCandidateWorkflow.isEligible(app, sms.address), alert = false)
                                }
                            }
                        }
                        return@launch
                    }
                    ACTION_UNDO_SPAM -> {
                        if (SpamCandidateWorkflow.undo(app, target)) alerts.clearSpamFeedback(target)
                        return@launch
                    }
                }

                val id = target.toLongOrNull() ?: return@launch
                val date = data.getQueryParameter("date")?.toLongOrNull() ?: return@launch
                val sms = readIncoming(app, id, date)
                if (sms == null) {
                    alerts.cancelIncomingSms(id)
                    return@launch
                }

                when (action) {
                    ACTION_REPLY_SMS -> {
                        val reply = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(REPLY_TEXT)
                            ?.toString()?.trim()?.takeIf(String::isNotEmpty) ?: return@launch
                        if (dao.isPendingSmsDeletion(id)) return@launch
                        DeviceSms.send(app, sms.address, reply, subscriptionId = sms.subscriptionId, reportFailure = true)
                        if (SmsSyncRepository(app).markDeviceSmsRead(id)) dao.markDeviceSmsRead(id)
                        alerts.showQueuedReply(id, sms.address)
                    }
                    ACTION_MARK_SMS_READ -> {
                        if (SmsSyncRepository(app).markDeviceSmsRead(id)) {
                            dao.markDeviceSmsRead(id)
                            alerts.cancelIncomingSms(id)
                        } else alerts.showSmsNotice("Could not mark SMS as read", "Open the conversation to try again.")
                    }
                    ACTION_DELETE_SMS -> {
                        val batch = UUID.randomUUID().toString()
                        val deadline = System.currentTimeMillis() + PendingSmsDeletes.NOTIFICATION_WINDOW_MILLIS
                        val deletion = PendingSmsDeletion(id, batch, sms.address, date, deadline)
                        val staged = database.withTransaction {
                            if (dao.insertPendingSms(listOf(deletion)).single() == -1L) false
                            else {
                                PendingSmsDeletes.schedule(app, batch, deadline).await()
                                true
                            }
                        }
                        if (!staged) return@launch
                        alerts.cancelIncomingSms(id)
                        alerts.showNotificationDeleteUndo(batch, sms.address, deadline)
                    }
                    ACTION_COPY_SMS_OTP -> {
                        val code = VerificationCode.find(sms.body) ?: return@launch
                        val clip = ClipData.newPlainText("Verification code", code)
                        if (Build.VERSION.SDK_INT >= 24) {
                            clip.description.extras = PersistableBundle().apply {
                                putBoolean("android.content.extra.IS_SENSITIVE", true)
                            }
                        }
                        app.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
                    }
                }
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                when (action) {
                    ACTION_REPLY_SMS -> alerts.showSmsNotice("Could not complete quick reply", "Open QuietBox to check the conversation.")
                    ACTION_DELETE_SMS -> alerts.showSmsNotice("Could not queue deletion", "The SMS remains in your inbox.")
                    ACTION_UNDO_NOTIFICATION_DELETE, ACTION_UNDO_SPAM ->
                        alerts.showSmsNotice("Could not undo the change", "Open QuietBox to check the conversation.")
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun readIncoming(context: Context, id: Long, date: Long): IncomingSms? {
        val projection = arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.READ,
            Telephony.Sms.SUBSCRIPTION_ID, Telephony.Sms.DATE, Telephony.Sms.TYPE)
        return context.contentResolver.query(
            DeviceSms.uri(id), projection, "${Telephony.Sms.TYPE} = ? AND ${Telephony.Sms.DATE} = ?",
            arrayOf(Telephony.Sms.MESSAGE_TYPE_INBOX.toString(), date.toString()), null
        )?.use { cursor ->
            if (!cursor.moveToFirst() || cursor.getLong(4) != date ||
                cursor.getInt(5) != Telephony.Sms.MESSAGE_TYPE_INBOX
            ) null
            else IncomingSms(cursor.getString(0).orEmpty(), cursor.getString(1).orEmpty(),
                cursor.getInt(2) != 0, if (cursor.isNull(3)) null else cursor.getInt(3).takeIf { it >= 0 })
        }
    }

    private data class IncomingSms(val address: String, val body: String, val isRead: Boolean, val subscriptionId: Int?)
}
