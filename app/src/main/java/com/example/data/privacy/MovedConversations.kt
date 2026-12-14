package com.example.data.privacy

import android.content.Context
import android.content.SharedPreferences
import com.example.data.sms.DeviceSms
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class MovedContact(val name: String, val addresses: List<String>)

internal class MovedConversations(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("quietbox_moved", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val contactsKey = "contacts"

    fun contacts(): List<MovedContact> = prefs.getString(contactsKey, null)
        ?.let { json.decodeFromString<List<MovedContact>>(it) }.orEmpty()

    val changes = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == contactsKey || key == null) trySend(contacts())
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(contacts())
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()

    fun contains(address: String): Boolean = DeviceSms.numberKey(address) in contacts().numberKeys()
    fun silent(): Boolean = prefs.getBoolean("silent", false)
    fun setSilent(silent: Boolean) = prefs.edit().putBoolean("silent", silent).apply()

    fun add(contact: MovedContact): Boolean = synchronized(writeLock) {
        val addresses = contact.addresses.filter { it.isNotBlank() }.distinctBy(DeviceSms::numberKey)
        if (addresses.isEmpty()) return@synchronized false
        val keys = addresses.mapTo(hashSetOf(), DeviceSms::numberKey)
        val current = contacts()
        val overlapping = current.filter { entry -> entry.addresses.any { DeviceSms.numberKey(it) in keys } }
        val merged = (addresses + overlapping.flatMap { it.addresses }).distinctBy(DeviceSms::numberKey)
        save(current - overlapping.toSet() + contact.copy(addresses = merged))
    }

    fun restore(contactsToRestore: Set<MovedContact>): Boolean = synchronized(writeLock) {
        save(contacts() - contactsToRestore)
    }

    private fun save(contacts: List<MovedContact>) =
        prefs.edit().putString(contactsKey, json.encodeToString(contacts)).commit()

    companion object {
        private val writeLock = Any()
    }
}

internal fun List<MovedContact>.numberKeys(): Set<String> =
    flatMapTo(hashSetOf()) { contact -> contact.addresses.map(DeviceSms::numberKey) }
