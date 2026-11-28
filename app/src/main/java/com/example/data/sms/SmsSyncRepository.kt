package com.example.data.sms

import android.Manifest
import android.content.Context
import android.content.ContentValues
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.example.data.local.QuietBoxRepository
import com.example.domain.MessagePlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class SmsSyncResult(
    val newlyImportedCount: Int,
    val totalScannedCount: Int
)

class SmsSyncRepository(private val context: Context) {

    private companion object {
        val syncMutex = Mutex()
    }

    fun hasReadSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasReceiveSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECEIVE_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun resolveContactName(phoneOrAddress: String): String {
        val clean = phoneOrAddress.trim()
        if (clean.isEmpty()) return "Unknown Sender"
        val hasContacts = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasContacts) return clean

        return runCatching {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(clean)
            )
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(ContactsContract.PhoneLookup.DISPLAY_NAME)
                    val name = if (idx >= 0) cursor.getString(idx)?.trim() else null
                    if (!name.isNullOrEmpty()) return@runCatching name
                }
            }
            clean
        }.getOrDefault(clean)
    }

    suspend fun deleteDeviceSms(repository: QuietBoxRepository, ids: List<Long>): Int =
        withContext(Dispatchers.IO) {
            syncMutex.withLock {
                check(DeviceSms.isDefault(context)) { "Set QuietBox as your default SMS app first." }
                val smsIds = repository.indexedSms(ids).mapNotNull { it.externalSmsId }
                smsIds.chunked(400).sumOf { batch ->
                    val filter = batch.joinToString(",") { "?" }
                    context.contentResolver.delete(
                        Telephony.Sms.CONTENT_URI,
                        "${Telephony.Sms._ID} IN ($filter)",
                        batch.map(Long::toString).toTypedArray()
                    )
                }
            }
        }

    suspend fun markDeviceSmsRead(id: Long) = withContext(Dispatchers.IO) {
        if (DeviceSms.isDefault(context)) {
            context.contentResolver.update(DeviceSms.uri(id), ContentValues().apply {
                put(Telephony.Sms.READ, 1)
                put(Telephony.Sms.SEEN, 1)
            }, null, null)
        }
    }

    suspend fun loadConversation(address: String?): List<DeviceSmsMessage> = withContext(Dispatchers.IO) {
        val projection = arrayOf(Telephony.Sms._ID, Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.TYPE, Telephony.Sms.ADDRESS)
        context.contentResolver.query(
            Telephony.Sms.CONTENT_URI, projection,
            if (address == null) "${Telephony.Sms.TYPE} != ${Telephony.Sms.MESSAGE_TYPE_INBOX}"
            else "${Telephony.Sms.ADDRESS} = ?",
            address?.let { arrayOf(it) },
            "${Telephony.Sms.DATE} DESC"
        )?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(DeviceSmsMessage(cursor.getLong(0), cursor.getString(1).orEmpty(), cursor.getLong(2), cursor.getInt(3), cursor.getString(4).orEmpty()))
                }
            }
        }.orEmpty()
    }

    suspend fun syncInboxSms(
        repository: QuietBoxRepository,
        limit: Int = Int.MAX_VALUE,
        notifyAfterMillis: Long? = null
    ): SmsSyncResult = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            syncInboxLocked(repository, limit, notifyAfterMillis)
        }
    }

    private suspend fun syncInboxLocked(
        repository: QuietBoxRepository,
        limit: Int,
        notifyAfterMillis: Long?
    ): SmsSyncResult {
        if (!hasReadSmsPermission()) return SmsSyncResult(0, 0)

        if (limit == Int.MAX_VALUE) repository.clearLegacyDismissals()
        val existingIds = repository.getSyncedExternalSmsIds()
        val presentIds = mutableSetOf<Long>()
        var newlyImported = 0
        var scanned = 0
        val senderNames = mutableMapOf<String, String>()

        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.READ
        )

        context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            projection,
            null,
            null,
            "${Telephony.Sms.DATE} DESC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(Telephony.Sms._ID)
            val addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
            val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
            val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)
            val readIdx = cursor.getColumnIndex(Telephony.Sms.READ)

            while (scanned < limit && cursor.moveToNext()) {
                if (idIdx < 0 || bodyIdx < 0) continue
                scanned++
                val smsId = cursor.getLong(idIdx)
                presentIds += smsId
                if (smsId in existingIds) continue

                val address = if (addrIdx >= 0) cursor.getString(addrIdx).orEmpty() else ""
                val body = cursor.getString(bodyIdx).orEmpty()
                if (body.isBlank()) continue

                val timestamp = if (dateIdx >= 0) cursor.getLong(dateIdx) else System.currentTimeMillis()
                val isRead = readIdx >= 0 && cursor.getInt(readIdx) == 1
                val senderName = senderNames.getOrPut(address) { resolveContactName(address) }

                repository.ingestMessage(
                    sender = senderName,
                    senderHandle = address,
                    subject = "",
                    body = body,
                    platform = MessagePlatform.GOOGLE_MESSAGES,
                    receivedAtMillis = timestamp,
                    externalSmsId = smsId,
                    isRead = isRead,
                    triggerNotification = notifyAfterMillis != null && timestamp >= notifyAfterMillis
                )
                newlyImported++
            }
            if (limit == Int.MAX_VALUE) repository.removeMissingSms(presentIds)
        }

        return SmsSyncResult(newlyImportedCount = newlyImported, totalScannedCount = scanned)
    }

    /**
     * Reads latest sent/received SMS timestamp per normalized phone number (10 digits)
     * so StaleContactAnalyzer can detect 6+ months of SMS inactivity accurately.
     */
    suspend fun loadLastSmsTimestampByPhone(limit: Int = 1500): Map<String, Long> =
        withContext(Dispatchers.IO) {
            if (!hasReadSmsPermission()) return@withContext emptyMap()

            val result = mutableMapOf<String, Long>()
            var count = 0

            runCatching {
                context.contentResolver.query(
                    Telephony.Sms.CONTENT_URI,
                    arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.DATE),
                    null,
                    null,
                    "${Telephony.Sms.DATE} DESC"
                )?.use { cursor ->
                    val addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                    val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)
                    while (cursor.moveToNext() && count < limit) {
                        count++
                        if (addrIdx < 0 || dateIdx < 0) continue
                        val addr = cursor.getString(addrIdx).orEmpty()
                        val date = cursor.getLong(dateIdx)
                        val normalized = normalizePhone(addr)
                        if (normalized.length >= 7) {
                            val prev = result[normalized] ?: 0L
                            if (date > prev) result[normalized] = date
                        }
                    }
                }
            }

            result
        }

    private fun normalizePhone(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return if (digits.length > 10) digits.takeLast(10) else digits
    }
}

data class DeviceSmsMessage(val id: Long, val body: String, val dateMillis: Long, val type: Int, val address: String)
