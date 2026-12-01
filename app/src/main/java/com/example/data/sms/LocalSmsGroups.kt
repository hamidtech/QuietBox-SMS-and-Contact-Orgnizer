package com.example.data.sms

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class GroupSmsTarget(val address: String, val smsId: Long? = null)

@Serializable
data class LocalGroupSms(val recipients: List<GroupSmsTarget>, val timestamp: Long)

class LocalSmsGroups(context: Context) {
    private val prefs = context.getSharedPreferences("local-sms-groups", Context.MODE_PRIVATE)

    suspend fun clear() = withContext(Dispatchers.IO) {
        check(prefs.edit().remove("timeline").commit()) { "Could not clear local SMS group history." }
    }

    suspend fun read(): List<LocalGroupSms> = withContext(Dispatchers.IO) {
        prefs.getString("timeline", null)?.let { Json.decodeFromString<List<LocalGroupSms>>(it) }.orEmpty()
    }

    suspend fun append(message: LocalGroupSms): List<LocalGroupSms> = withContext(Dispatchers.IO) {
        val next = listOf(message) + read()
        check(prefs.edit().putString("timeline", Json.encodeToString(next)).commit()) {
            "SMS was submitted. QuietBox could not save the local group history."
        }
        next
    }
}
