package com.example.data.sms

import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.data.local.QuietBoxDatabase
import com.example.data.local.QuietBoxRepository
import com.example.data.local.UserPreferencesRepository
import com.example.domain.FilterEvaluationResult
import com.example.domain.MessagePriority
import com.example.domain.MessagePlatform
import com.example.domain.isConfirmedSpam
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class SmsIncomingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION || !DeviceSms.isDefault(context)) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (parts.isNullOrEmpty()) return

        val app = context.applicationContext
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val alerts = LocalNotificationHelper(app)
            try {
                val first = parts.first()
                val sender = first.displayOriginatingAddress ?: first.originatingAddress.orEmpty()
                val body = parts.joinToString("") { it.displayMessageBody ?: it.messageBody.orEmpty() }
                val now = System.currentTimeMillis()
                val saved = app.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, ContentValues().apply {
                    put(Telephony.Sms.ADDRESS, sender)
                    put(Telephony.Sms.BODY, body)
                    put(Telephony.Sms.DATE, now)
                    put(Telephony.Sms.DATE_SENT, first.timestampMillis)
                    put(Telephony.Sms.READ, 0)
                    put(Telephony.Sms.SEEN, 0)
                    put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
                    val subscription = intent.getIntExtra("subscription", -1)
                    if (subscription >= 0) put(Telephony.Sms.SUBSCRIPTION_ID, subscription)
                })
                if (saved == null) {
                    alerts.showSmsNotice("Incoming SMS could not be saved", sender)
                    return@launch
                }
                val id = ContentUris.parseId(saved)
                val sync = SmsSyncRepository(app)
                val senderName = sync.resolveContactName(sender)
                // Database initialization and optional intelligence must not prevent provider receipt.
                val repo by lazy {
                    QuietBoxRepository(
                        dao = QuietBoxDatabase.getInstance(app).quietBoxDao(),
                        prefsRepo = UserPreferencesRepository(app),
                        notificationHelper = alerts,
                        context = app
                    )
                }
                val classification = optionalIncomingStep(2_000) {
                    repo.ensureStarterRulesSeeded()
                    repo.classifyIncomingSms(senderName, sender, body, now)
                }
                // Retry the smaller explicit-rules path if optional ML timed out. A real rule
                // result can still suppress a known spam/block alert; never index a fake normal result.
                val rulesOnly = classification ?: optionalIncomingStep(1_000) {
                    repo.classifyIncomingSms(senderName, sender, body, now, includeModel = false)
                }
                val read = rulesOnly?.let { isConfirmedSpam(it.priority.name, it.reason) } == true
                if (read) {
                    optionalIncomingStep(500) {
                        app.contentResolver.update(saved, ContentValues().apply {
                            put(Telephony.Sms.READ, 1)
                            put(Telephony.Sms.SEEN, 1)
                        }, null, null)
                    }
                }
                // Never index a synthetic NORMAL classification as a real classification.
                // A later provider reconciliation can classify messages that were not indexed here.
                if (classification != null) {
                    optionalIncomingStep(1_500) {
                        repo.ingestMessage(senderName, sender, "", body, MessagePlatform.GOOGLE_MESSAGES,
                            now, externalSmsId = id, isRead = read, evaluated = classification)
                    }
                }
                val reaction = com.example.domain.SmsReaction.parseQuoted(body)
                val emoji = reaction?.takeIf {
                    optionalIncomingStep(1_250) {
                        val history = sync.loadConversation(sender)
                        val incoming = DeviceSmsMessage(id, body, now, Telephony.Sms.MESSAGE_TYPE_INBOX, sender, read)
                        SmsTapbacks.links(history, listOf(incoming))[id]
                    } != null
                }?.emoji
                // Preserve the usual notification policy resolution (including mute and preview).
                // With no classifier result, never offer an unsolicited spam action.
                val posted = optionalIncomingStep(3_000) {
                    repo.notifyIncomingSms(id, senderName, sender, body, now,
                        incomingNotificationDecision(rulesOnly), reactionEmoji = emoji,
                        allowSpamCandidate = classification != null,
                        forcePrivatePreview = rulesOnly == null)
                    true
                }
                if (posted != true && !read && !alerts.hasIncomingSms(id)) {
                    // Do not expose SMS content if policy resolution itself is unavailable.
                    // This is a degraded processing notice, not a second conversation notification.
                    alerts.showSmsNotice("Incoming SMS processing did not finish", "Open QuietBox to check your messages.")
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                alerts.showSmsNotice("Incoming SMS processing did not finish", "Open QuietBox to check your messages.")
            } finally {
                result.finish()
            }
        }
    }
}


/** A bounded optional operation; parent cancellation must still propagate. */
internal suspend fun <T> optionalIncomingStep(timeoutMillis: Long, operation: suspend () -> T): T? =
    try {
        withTimeoutOrNull(timeoutMillis) { operation() }
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }

/** Notification-only fallback. Never use this result to persist a classification. */
internal fun incomingNotificationDecision(classification: FilterEvaluationResult?): FilterEvaluationResult =
    classification ?: FilterEvaluationResult(
        MessagePriority.NORMAL, null, null, "Classification unavailable", false
    )
