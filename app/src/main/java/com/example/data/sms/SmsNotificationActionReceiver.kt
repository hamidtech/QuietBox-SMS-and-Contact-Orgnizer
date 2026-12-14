package com.example.data.sms

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import androidx.core.app.RemoteInput
import com.example.data.local.QuietBoxDatabase
import com.example.domain.VerificationCode
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal const val ACTION_REPLY_SMS = "com.example.quietbox.REPLY_SMS"
internal const val ACTION_DELETE_SMS = "com.example.quietbox.DELETE_SMS"
internal const val ACTION_MARK_SMS_READ = "com.example.quietbox.MARK_SMS_READ"
internal const val ACTION_COPY_SMS_OTP = "com.example.quietbox.COPY_SMS_OTP"
internal const val ACTION_UNDO_SPAM = "com.example.quietbox.UNDO_SPAM"
internal const val REPLY_TEXT = "sms_reply"

class SmsNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in setOf(ACTION_REPLY_SMS, ACTION_DELETE_SMS, ACTION_COPY_SMS_OTP,
                ACTION_UNDO_SPAM, ACTION_MARK_SMS_READ)
        ) return

        val app = context.applicationContext
        if (!DeviceSms.isDefault(app)) return
        if (action in setOf(ACTION_REPLY_SMS, ACTION_COPY_SMS_OTP, ACTION_DELETE_SMS) &&
            com.example.ui.components.requiresQuietBoxAuthentication(app)) return
        if (action != ACTION_REPLY_SMS && app.getSystemService(KeyguardManager::class.java).isDeviceLocked) return

        val actionStartedAt = System.currentTimeMillis()
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val alerts = LocalNotificationHelper(app)
            try {
                val data = intent.data ?: return@launch
                val target = data.lastPathSegment ?: return@launch
                val database = QuietBoxDatabase.getInstance(app)
                val dao = database.quietBoxDao()
                if (action == ACTION_UNDO_SPAM) {
                    if (SpamCandidateWorkflow.undo(app, target)) alerts.clearSpamFeedback(target)
                    return@launch
                }

                val id = target.toLongOrNull() ?: return@launch
                val date = data.getQueryParameter("date")?.toLongOrNull() ?: return@launch
                val sms = readIncoming(app, id, date)
                if (sms == null || com.example.data.privacy.MovedConversations(app).contains(sms.address)) {
                    alerts.cancelIncomingSms(id)
                    return@launch
                }

                when (action) {
                    ACTION_REPLY_SMS -> {
                        val reply = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(REPLY_TEXT)
                            ?.toString()?.trim()?.takeIf(String::isNotEmpty) ?: return@launch
                        if (dao.isPendingSmsDeletion(id)) return@launch
                        val preference = DeviceSms.simPreference(app, sms.address)
                        if (preference.mode == com.example.domain.SimMode.ASK) {
                            val prefs = com.example.data.local.UserPreferencesRepository(app)
                            val key = DeviceSms.numberKey(sms.address)
                            val old = prefs.getDraftForChat(key, sms.address)
                            prefs.saveDraft(key, if (old.isBlank() || old == reply) reply else "$old\n$reply")
                            alerts.showSmsNotice("Choose a SIM to reply", "Your reply is saved as a draft. Open the conversation.")
                            return@launch
                        }
                        DeviceSms.send(app, sms.address, reply,
                            subscriptionId = sms.subscriptionId.takeIf { preference.mode == com.example.domain.SimMode.DEFAULT },
                            reportFailure = true)
                        if (SmsSyncRepository(app).markDeviceSmsRead(id)) dao.markDeviceSmsRead(id)
                        alerts.showQueuedReply(id, sms.address)
                    }
                    ACTION_MARK_SMS_READ -> {
                        val outcome = ContactNotificationRead(app).mark(sms.address, id, date, actionStartedAt)
                        // The provider is authoritative. Reconcile only the IDs verified read.
                        try {
                            dao.reconcileSmsRead(outcome.readIds.toList(), emptyList())
                        } finally {
                            alerts.cancelIncomingSms(outcome.readIds)
                        }
                        if (!outcome.complete) alerts.showSmsNotice(
                            "Could not mark all SMS as read", "Open the conversation to try again."
                        )
                    }
                    ACTION_DELETE_SMS -> {
                        val staged = stageNotificationDeletes(app, listOf(ReadTarget(id, sms.address, date)))
                        if (staged == 0) alerts.showSmsNotice("Could not move SMS to Trash",
                            "Open the conversation to try again.")
                    }
                    ACTION_COPY_SMS_OTP -> {
                        val code = VerificationCode.find(sms.body) ?: return@launch
                        com.example.util.SensitiveClipboard.copy(app, code, "Verification code")
                    }
                }
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                when (action) {
                    ACTION_REPLY_SMS -> alerts.showSmsNotice("Could not complete quick reply", "Open QuietBox to check the conversation.")
                    ACTION_UNDO_SPAM ->
                        alerts.showSmsNotice("Could not undo the change", "Open QuietBox to check the conversation.")
                    ACTION_MARK_SMS_READ ->
                        alerts.showSmsNotice("Could not mark all SMS as read", "Open the conversation to try again.")
                    ACTION_DELETE_SMS ->
                        alerts.showSmsNotice("Could not move SMS to Trash", "Open the conversation to try again.")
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
