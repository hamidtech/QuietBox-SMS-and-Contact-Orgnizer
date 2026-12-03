package com.example.data.sms

import android.content.Context
import android.net.Uri
import android.provider.Telephony
import android.util.JsonWriter
import com.example.ui.ConversationPreview
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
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
    val stream = context.contentResolver.openOutputStream(destination, "wt")
        ?: throw IOException("Could not open the export document")
    JsonWriter(stream.bufferedWriter(Charsets.UTF_8)).use { json ->
        json.setIndent("  ")
        json.beginObject()
        json.name("schemaVersion").value(1L)
        json.name("exportedAt").value(utc.format(Date()))
        json.name("conversations").beginArray()
        for (chat in chats) {
            ensureActive()
            if (!DeviceSms.canRead(context)) throw SecurityException("SMS access is unavailable")
            val messages = repository.loadConversation(chat.address)
                .asSequence()
                .filter { it.id !in pendingTrash && it.type != Telephony.Sms.MESSAGE_TYPE_DRAFT }
                .sortedWith(compareBy(DeviceSmsMessage::dateMillis, DeviceSmsMessage::id))
            json.beginObject()
            json.name("name").value(chat.name)
            json.name("address").value(chat.address)
            json.name("categoryIds").beginArray()
            chat.categoryIds.forEach { json.value(it) }
            json.endArray()
            json.name("messages").beginArray()
            for (message in messages) {
                ensureActive()
                json.beginObject()
                json.name("date").value(utc.format(Date(message.dateMillis)))
                json.name("address").value(message.address)
                json.name("direction").value(if (message.isIncoming) "incoming" else "outgoing")
                json.name("body").value(message.body)
                json.endObject()
            }
            json.endArray()
            json.endObject()
        }
        json.endArray()
        json.endObject()
    }
}
