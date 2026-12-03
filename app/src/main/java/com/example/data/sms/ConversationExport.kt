package com.example.data.sms

import android.content.Context
import android.net.Uri
import android.provider.Telephony
import android.util.JsonReader
import android.util.JsonWriter
import com.example.BuildConfig
import com.example.ui.ConversationPreview
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal suspend fun writeConversationExport(
    context: Context,
    destination: Uri,
    chats: List<ConversationPreview>,
    pendingTrash: Set<Long>,
    repository: SmsSyncRepository
) = withContext(Dispatchers.IO) {
    if (!DeviceSms.canRead(context)) throw SecurityException("SMS access is unavailable")
    val utc = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ROOT).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    val staging = File.createTempFile("quietbox-export-", ".json", context.cacheDir)
    try {
        var count = 0L
        var incoming = 0L
        var earliest: Long? = null
        var latest: Long? = null
        val unique = mutableSetOf<String>()
        val distinctChats = chats.distinctBy { DeviceSms.numberKey(it.address) }
        JsonWriter(staging.outputStream().bufferedWriter(Charsets.UTF_8)).use { json ->
            json.beginObject()
            json.name("schemaVersion").value(2L)
            json.name("exportId").value(UUID.randomUUID().toString())
            json.name("exportedAt").value(utc.format(Date()))
            json.name("appVersion").value(BuildConfig.VERSION_NAME)
            json.name("exportMode").value("selected")
            json.name("anonymized").value(false)
            json.name("partNumber").value(1L)
            json.name("totalParts").value(1L)
            json.name("conversations").beginArray()
            for (chat in distinctChats) {
                ensureActive()
                if (!DeviceSms.canRead(context)) throw SecurityException("SMS access is unavailable")
                val variants = DeviceSms.addressVariants(chat.address).distinct()
                if (variants.isEmpty()) throw IOException("Invalid conversation address")
                val projection = arrayOf(Telephony.Sms._ID, Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.TYPE, Telephony.Sms.ADDRESS)
                val placeholders = variants.joinToString(",") { "?" }
                val cursor = context.contentResolver.query(
                    Telephony.Sms.CONTENT_URI, projection,
                    "${Telephony.Sms.ADDRESS} IN ($placeholders) AND ${Telephony.Sms.TYPE} != ${Telephony.Sms.MESSAGE_TYPE_DRAFT}",
                    variants.toTypedArray(), "${Telephony.Sms.DATE} ASC, ${Telephony.Sms._ID} ASC"
                ) ?: throw IOException("SMS provider returned no cursor")
                json.beginObject()
                json.name("name").value(chat.name)
                json.name("address").value(chat.address)
                json.name("categoryIds").beginArray()
                chat.categoryIds.forEach { json.value(it) }
                json.endArray()
                json.name("messages").beginArray()
                cursor.use {
                    while (it.moveToNext()) {
                        ensureActive()
                        if (it.getLong(0) in pendingTrash) continue
                        val date = it.getLong(2)
                        val address = it.getString(4).orEmpty()
                        val isIncoming = it.getInt(3) == Telephony.Sms.MESSAGE_TYPE_INBOX
                        count++
                        if (isIncoming) incoming++
                        earliest = minOf(earliest ?: date, date)
                        latest = maxOf(latest ?: date, date)
                        unique.add(DeviceSms.numberKey(address))
                        json.beginObject()
                        json.name("date").value(utc.format(Date(date)))
                        json.name("address").value(address)
                        json.name("direction").value(if (isIncoming) "incoming" else "outgoing")
                        json.name("body").value(it.getString(1).orEmpty())
                        json.endObject()
                    }
                }
                json.endArray()
                json.endObject()
            }
            json.endArray()
            json.name("conversationCount").value(distinctChats.size.toLong())
            json.name("messageCount").value(count)
            json.name("incomingCount").value(incoming)
            json.name("outgoingCount").value(count - incoming)
            json.name("uniqueSenderCount").value(unique.size.toLong())
            json.name("earliestMessageDate").value(earliest?.let { utc.format(Date(it)) })
            json.name("latestMessageDate").value(latest?.let { utc.format(Date(it)) })
            json.endObject()
        }
        validateConversationExport(staging, distinctChats.size.toLong(), count, incoming)
        ensureActive()
        val expected = digest(staging.inputStream())
        try {
            val stream = context.contentResolver.openOutputStream(destination, "wt")
                ?: throw IOException("Could not open export destination")
            stream.use { out ->
                staging.inputStream().use { input ->
                    val buffer = ByteArray(65536)
                    while (true) {
                        ensureActive()
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                    }
                    out.flush()
                }
            }
            val actual = context.contentResolver.openInputStream(destination)?.let(::digest)
                ?: throw IOException("Could not verify export destination")
            if (!MessageDigest.isEqual(expected, actual)) throw IOException("Export checksum mismatch")
        } catch (error: Exception) {
            // SAF providers are not transactional; truncate a failed destination where supported.
            runCatching { context.contentResolver.openOutputStream(destination, "wt")?.close() }
            throw error
        }
    } finally {
        staging.delete()
    }
}

private fun digest(input: java.io.InputStream): ByteArray = input.use {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(65536)
    while (true) {
        val n = it.read(buffer)
        if (n < 0) break
        digest.update(buffer, 0, n)
    }
    digest.digest()
}

internal fun validateConversationExport(file: File, expectedChats: Long, expectedMessages: Long, expectedIncoming: Long) {
    val decoder = Charsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPORT)
        .onUnmappableCharacter(CodingErrorAction.REPORT)
    var chats = 0L
    var messages = 0L
    var incoming = 0L
    var metaChats: Long? = null
    var metaMessages: Long? = null
    var metaIncoming: Long? = null
    var metaOutgoing: Long? = null
    JsonReader(InputStreamReader(file.inputStream(), decoder)).use { reader ->
        reader.isLenient = false
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "conversationCount" -> metaChats = reader.nextLong()
                "messageCount" -> metaMessages = reader.nextLong()
                "incomingCount" -> metaIncoming = reader.nextLong()
                "outgoingCount" -> metaOutgoing = reader.nextLong()
                "conversations" -> {
                    reader.beginArray()
                    while (reader.hasNext()) {
                        chats++
                        reader.beginObject()
                        while (reader.hasNext()) {
                            if (reader.nextName() != "messages") { reader.skipValue(); continue }
                            reader.beginArray()
                            while (reader.hasNext()) {
                                messages++
                                var direction: String? = null
                                reader.beginObject()
                                while (reader.hasNext()) {
                                    if (reader.nextName() == "direction") direction = reader.nextString()
                                    else reader.skipValue()
                                }
                                reader.endObject()
                                when (direction) {
                                    "incoming" -> incoming++
                                    "outgoing" -> Unit
                                    else -> throw IOException("Invalid message direction")
                                }
                            }
                            reader.endArray()
                        }
                        reader.endObject()
                    }
                    reader.endArray()
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        if (reader.peek() != android.util.JsonToken.END_DOCUMENT) throw IOException("Unexpected trailing JSON")
    }
    if (chats != expectedChats || messages != expectedMessages || incoming != expectedIncoming ||
        metaChats != chats || metaMessages != messages || metaIncoming != incoming || metaOutgoing != messages - incoming
    ) throw IOException("Export record counts do not match")
}
