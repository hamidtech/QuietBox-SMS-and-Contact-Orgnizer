package com.example.data.contacts

import android.Manifest
import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.AggregationExceptions
import androidx.core.content.ContextCompat
import com.example.domain.ContactDashboardSummary
import com.example.domain.ContactSourceBreakdown
import com.example.domain.ContactSourceCategory
import com.example.domain.DeviceContact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ContactLinkChange(val firstRawId: Long, val secondRawId: Long, val previousType: Int?) {
    internal fun selectionArgs() = arrayOf(firstRawId.toString(), secondRawId.toString())
}

class ContactRepository(private val context: Context) {

    fun hasReadContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasWriteContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun linkContacts(pairs: List<Pair<DeviceContact, DeviceContact>>): List<ContactLinkChange> =
        withContext(Dispatchers.IO) {
            requireContactEditing()
            require(pairs.size in 1..50 && pairs.flatMap { listOf(it.first.id, it.second.id) }.distinct().size == pairs.size * 2)
            val operations = arrayListOf<ContentProviderOperation>()
            val changes = pairs.map { (first, second) ->
                val firstRaw = requireNotNull(first.primaryRawContactId)
                val secondRaw = requireNotNull(second.primaryRawContactId)
                require(firstRaw != secondRaw)
                operations += assertRawContact(firstRaw, first.id)
                operations += assertRawContact(secondRaw, second.id)
                val change = ContactLinkChange(minOf(firstRaw, secondRaw), maxOf(firstRaw, secondRaw), null)
                change.copy(previousType = currentAggregationType(change))
            }
            changes.forEach { operations += assertAggregation(it, it.previousType) }
            changes.forEach { operations += setAggregation(it, AggregationExceptions.TYPE_KEEP_TOGETHER) }
            context.contentResolver.applyBatch(ContactsContract.AUTHORITY, operations)
            changes
        }

    suspend fun undoContactLinks(changes: List<ContactLinkChange>) = withContext(Dispatchers.IO) {
        requireContactEditing()
        val operations = arrayListOf<ContentProviderOperation>()
        changes.forEach {
            operations += assertRawContact(it.firstRawId)
            operations += assertRawContact(it.secondRawId)
            operations += assertAggregation(it, AggregationExceptions.TYPE_KEEP_TOGETHER)
        }
        changes.forEach {
            operations += setAggregation(it, it.previousType ?: AggregationExceptions.TYPE_AUTOMATIC)
        }
        context.contentResolver.applyBatch(ContactsContract.AUTHORITY, operations)
    }

    private fun requireContactEditing() {
        check(hasReadContactsPermission() && hasWriteContactsPermission()) { "Allow contact editing to link contacts." }
    }

    private fun assertRawContact(rawId: Long, contactId: Long? = null): ContentProviderOperation =
        ContentProviderOperation.newAssertQuery(ContentUris.withAppendedId(ContactsContract.RawContacts.CONTENT_URI, rawId))
            .withValue(ContactsContract.RawContacts.DELETED, 0)
            .withExpectedCount(1)
            .apply { if (contactId != null) withValue(ContactsContract.RawContacts.CONTACT_ID, contactId) }
            .build()

    private fun currentAggregationType(change: ContactLinkChange): Int? =
        checkNotNull(context.contentResolver.query(
            AggregationExceptions.CONTENT_URI, arrayOf(AggregationExceptions.TYPE),
            aggregationSelection, change.selectionArgs(), null
        )).use { if (it.moveToFirst()) it.getInt(0) else null }

    private fun assertAggregation(change: ContactLinkChange, type: Int?): ContentProviderOperation =
        ContentProviderOperation.newAssertQuery(AggregationExceptions.CONTENT_URI)
            .withSelection(aggregationSelection, change.selectionArgs())
            .withExpectedCount(if (type == null) 0 else 1)
            .apply { if (type != null) withValue(AggregationExceptions.TYPE, type) }
            .build()

    private fun setAggregation(change: ContactLinkChange, type: Int): ContentProviderOperation =
        ContentProviderOperation.newUpdate(AggregationExceptions.CONTENT_URI)
            .withValue(AggregationExceptions.RAW_CONTACT_ID1, change.firstRawId)
            .withValue(AggregationExceptions.RAW_CONTACT_ID2, change.secondRawId)
            .withValue(AggregationExceptions.TYPE, type)
            .withExpectedCount(1)
            .build()

    private val aggregationSelection =
        "${AggregationExceptions.RAW_CONTACT_ID1} = ? AND ${AggregationExceptions.RAW_CONTACT_ID2} = ?"

    suspend fun loadAllContacts(): List<DeviceContact> = withContext(Dispatchers.IO) {
        if (!hasReadContactsPermission()) return@withContext emptyList()

        val resolver = context.contentResolver

        val phoneMap = mutableMapOf<Long, MutableList<String>>()
        resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null,
            null,
            null
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext()) {
                if (idIdx < 0 || numIdx < 0) continue
                val contactId = cursor.getLong(idIdx)
                val number = cursor.getString(numIdx)?.trim().orEmpty()
                if (number.isNotEmpty()) {
                    val list = phoneMap.getOrPut(contactId) { mutableListOf() }
                    if (number !in list) list.add(number)
                }
            }
        }

        val emailMap = mutableMapOf<Long, MutableList<String>>()
        resolver.query(
            ContactsContract.CommonDataKinds.Email.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Email.CONTACT_ID,
                ContactsContract.CommonDataKinds.Email.ADDRESS
            ),
            null,
            null,
            null
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.CONTACT_ID)
            val addrIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.ADDRESS)
            while (cursor.moveToNext()) {
                if (idIdx < 0 || addrIdx < 0) continue
                val contactId = cursor.getLong(idIdx)
                val email = cursor.getString(addrIdx)?.trim().orEmpty()
                if (email.isNotEmpty()) {
                    val list = emailMap.getOrPut(contactId) { mutableListOf() }
                    if (email !in list) list.add(email)
                }
            }
        }

        val orgMap = mutableMapOf<Long, String>()
        resolver.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(
                ContactsContract.Data.CONTACT_ID,
                ContactsContract.CommonDataKinds.Organization.COMPANY
            ),
            "${ContactsContract.Data.MIMETYPE} = ?",
            arrayOf(ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE),
            null
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.Data.CONTACT_ID)
            val compIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Organization.COMPANY)
            while (cursor.moveToNext()) {
                if (idIdx < 0 || compIdx < 0) continue
                val contactId = cursor.getLong(idIdx)
                val company = cursor.getString(compIdx)?.trim().orEmpty()
                if (company.isNotEmpty() && !orgMap.containsKey(contactId)) {
                    orgMap[contactId] = company
                }
            }
        }

        data class RawSourceInfo(
            val rawId: Long,
            val accountName: String,
            val accountType: String
        )

        val rawSourceMap = mutableMapOf<Long, RawSourceInfo>()
        resolver.query(
            ContactsContract.RawContacts.CONTENT_URI,
            arrayOf(
                ContactsContract.RawContacts._ID,
                ContactsContract.RawContacts.CONTACT_ID,
                ContactsContract.RawContacts.ACCOUNT_NAME,
                ContactsContract.RawContacts.ACCOUNT_TYPE
            ),
            "${ContactsContract.RawContacts.DELETED} = 0",
            null,
            null
        )?.use { cursor ->
            val rawIdIdx = cursor.getColumnIndex(ContactsContract.RawContacts._ID)
            val contactIdIdx = cursor.getColumnIndex(ContactsContract.RawContacts.CONTACT_ID)
            val accNameIdx = cursor.getColumnIndex(ContactsContract.RawContacts.ACCOUNT_NAME)
            val accTypeIdx = cursor.getColumnIndex(ContactsContract.RawContacts.ACCOUNT_TYPE)
            while (cursor.moveToNext()) {
                if (rawIdIdx < 0 || contactIdIdx < 0) continue
                val contactId = cursor.getLong(contactIdIdx)
                if (contactId <= 0) continue
                val rawId = cursor.getLong(rawIdIdx)
                val accName = if (accNameIdx >= 0) cursor.getString(accNameIdx).orEmpty() else ""
                val accType = if (accTypeIdx >= 0) cursor.getString(accTypeIdx).orEmpty() else ""
                if (!rawSourceMap.containsKey(contactId)) {
                    rawSourceMap[contactId] = RawSourceInfo(rawId, accName, accType)
                }
            }
        }

        val rawContactsList = mutableListOf<DeviceContact>()
        resolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            arrayOf(
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
                ContactsContract.Contacts.PHOTO_THUMBNAIL_URI,
                ContactsContract.Contacts.STARRED,
                ContactsContract.Contacts.LAST_TIME_CONTACTED,
                ContactsContract.Contacts.TIMES_CONTACTED,
                ContactsContract.Contacts.CONTACT_LAST_UPDATED_TIMESTAMP
            ),
            null,
            null,
            "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} COLLATE NOCASE ASC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.Contacts._ID)
            val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
            val starredIdx = cursor.getColumnIndex(ContactsContract.Contacts.STARRED)
            val lastContactedIdx = cursor.getColumnIndex(ContactsContract.Contacts.LAST_TIME_CONTACTED)
            val timesContactedIdx = cursor.getColumnIndex(ContactsContract.Contacts.TIMES_CONTACTED)
            val lastUpdatedIdx = cursor.getColumnIndex(ContactsContract.Contacts.CONTACT_LAST_UPDATED_TIMESTAMP)
            while (cursor.moveToNext()) {
                if (idIdx < 0) continue
                val id = cursor.getLong(idIdx)
                val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                val isStarred = starredIdx >= 0 && cursor.getInt(starredIdx) == 1
                val lastContacted = if (lastContactedIdx >= 0) cursor.getLong(lastContactedIdx) else 0L
                val timesContacted = if (timesContactedIdx >= 0) cursor.getInt(timesContactedIdx) else 0
                val lastUpdated = if (lastUpdatedIdx >= 0) cursor.getLong(lastUpdatedIdx) else 0L
                val source = rawSourceMap[id]
                val accName = source?.accountName.orEmpty()
                val accType = source?.accountType.orEmpty()
                rawContactsList.add(
                    DeviceContact(
                        id = id,
                        primaryRawContactId = source?.rawId,
                        displayName = name.ifBlank { "(Unnamed Contact)" },
                        phones = phoneMap[id]?.toList().orEmpty(),
                        emails = emailMap[id]?.toList().orEmpty(),
                        organization = orgMap[id].orEmpty(),
                        sourceCategory = ContactSourceCategory.classify(accType, accName),
                        sourceAccountName = accName,
                        sourceAccountType = accType,
                        isStarred = isStarred,
                        lastTimeContactedMillis = lastContacted,
                        timesContacted = timesContacted,
                        lastUpdatedMillis = lastUpdated,
                        photoUri = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.Contacts.PHOTO_THUMBNAIL_URI))
                    )
                )
            }
        }

        markDuplicates(rawContactsList)
    }

    fun markDuplicates(contacts: List<DeviceContact>): List<DeviceContact> {
        val nameCounts = contacts
            .map { it.displayName.trim().lowercase() }
            .filter { it.isNotEmpty() && it != "(unnamed contact)" }
            .groupingBy { it }
            .eachCount()

        val phoneCounts = contacts
            .flatMap { c ->
                c.phones.map { normalizePhoneDigits(it) }.filter { it.length >= 6 }.distinct()
            }
            .groupingBy { it }
            .eachCount()

        return contacts.map { c ->
            val dupName = (nameCounts[c.displayName.trim().lowercase()] ?: 0) > 1
            val dupPhone = c.phones.any { p ->
                val norm = normalizePhoneDigits(p)
                norm.length >= 6 && (phoneCounts[norm] ?: 0) > 1
            }
            c.copy(isDuplicateName = dupName, isDuplicatePhone = dupPhone)
        }
    }

    fun computeDashboardSummary(contacts: List<DeviceContact>): ContactDashboardSummary {
        val grouped = contacts.groupBy { "${it.sourceCategory.name}|${it.sourceAccountName}" }
        val breakdowns = grouped.entries.map { (key, group) ->
            val first = group.first()
            ContactSourceBreakdown(
                category = first.sourceCategory,
                sourceKey = key,
                sourceLabel = first.sourceDisplayLabel,
                totalCount = group.size,
                noPhoneCount = group.count { !it.hasPhone },
                noEmailCount = group.count { !it.hasEmail },
                incompleteCount = group.count { it.isIncomplete }
            )
        }.sortedByDescending { it.totalCount }

        return ContactDashboardSummary(
            totalContacts = contacts.size,
            noPhoneCount = contacts.count { !it.hasPhone },
            noEmailCount = contacts.count { !it.hasEmail },
            incompleteCount = contacts.count { it.isIncomplete },
            duplicateCount = contacts.count { it.isDuplicate },
            sourceBreakdowns = breakdowns
        )
    }

    suspend fun updateSingleContact(
        contact: DeviceContact,
        newName: String,
        newPhone: String,
        newEmail: String,
        newOrganization: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!hasWriteContactsPermission()) {
            return@withContext Result.failure(SecurityException("WRITE_CONTACTS permission required"))
        }
        val rawId = contact.primaryRawContactId
            ?: return@withContext Result.failure(IllegalStateException("Missing raw contact ID"))

        return@withContext runCatching {
            val ops = ArrayList<ContentProviderOperation>()

            if (newName.isNotBlank()) {
                upsertDataField(
                    ops = ops,
                    contactId = contact.id,
                    rawContactId = rawId,
                    mimeType = ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE,
                    column = ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME,
                    value = newName.trim()
                )
            }

            if (newPhone.isNotBlank()) {
                ops.add(
                    ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                        .withSelection(
                            "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                            arrayOf(rawId.toString(), ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                        )
                        .build()
                )
                ops.add(
                    ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, newPhone.trim())
                        .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                        .build()
                )
            } else {
                ops.add(
                    ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                        .withSelection(
                            "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                            arrayOf(rawId.toString(), ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                        )
                        .build()
                )
            }

            if (newEmail.isNotBlank()) {
                ops.add(
                    ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                        .withSelection(
                            "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                            arrayOf(rawId.toString(), ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                        )
                        .build()
                )
                ops.add(
                    ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Email.ADDRESS, newEmail.trim())
                        .withValue(ContactsContract.CommonDataKinds.Email.TYPE, ContactsContract.CommonDataKinds.Email.TYPE_WORK)
                        .build()
                )
            } else {
                ops.add(
                    ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                        .withSelection(
                            "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                            arrayOf(rawId.toString(), ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                        )
                        .build()
                )
            }

            if (newOrganization.isNotBlank()) {
                upsertDataField(
                    ops = ops,
                    contactId = contact.id,
                    rawContactId = rawId,
                    mimeType = ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE,
                    column = ContactsContract.CommonDataKinds.Organization.COMPANY,
                    value = newOrganization.trim()
                )
            }

            if (ops.isNotEmpty()) {
                context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
            }
            Unit
        }
    }

    suspend fun bulkEditContacts(
        contacts: List<DeviceContact>,
        phonePrefixToAdd: String,
        organizationToSet: String,
        fallbackEmailDomain: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        if (!hasWriteContactsPermission()) {
            return@withContext Result.failure(SecurityException("WRITE_CONTACTS permission required"))
        }
        return@withContext runCatching {
            var editedCount = 0
            val ops = ArrayList<ContentProviderOperation>()
            val prefix = phonePrefixToAdd.trim()
            val org = organizationToSet.trim()
            val domain = fallbackEmailDomain.trim().removePrefix("@")

            for (contact in contacts) {
                val rawId = contact.primaryRawContactId ?: continue
                var touched = false

                if (prefix.isNotEmpty() && contact.hasPhone) {
                    val primaryPhone = contact.phones.first()
                    if (!primaryPhone.startsWith(prefix) && !primaryPhone.startsWith("+")) {
                        val updatedPhone = "$prefix${primaryPhone.trimStart('0')}"
                        ops.add(
                            ContentProviderOperation.newUpdate(ContactsContract.Data.CONTENT_URI)
                                .withSelection(
                                    "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ? AND ${ContactsContract.CommonDataKinds.Phone.NUMBER} = ?",
                                    arrayOf(
                                        rawId.toString(),
                                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
                                        primaryPhone
                                    )
                                )
                                .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, updatedPhone)
                                .build()
                        )
                        touched = true
                    }
                }

                if (org.isNotEmpty()) {
                    upsertDataField(
                        ops = ops,
                        contactId = contact.id,
                        rawContactId = rawId,
                        mimeType = ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE,
                        column = ContactsContract.CommonDataKinds.Organization.COMPANY,
                        value = org
                    )
                    touched = true
                }

                if (domain.isNotEmpty() && !contact.hasEmail) {
                    val slug = contact.displayName
                        .lowercase()
                        .replace(Regex("[^a-z0-9]+"), ".")
                        .trim('.')
                        .ifEmpty { "contact${contact.id}" }
                    ops.add(
                        ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                            .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                            .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                            .withValue(ContactsContract.CommonDataKinds.Email.ADDRESS, "$slug@$domain")
                            .withValue(ContactsContract.CommonDataKinds.Email.TYPE, ContactsContract.CommonDataKinds.Email.TYPE_WORK)
                            .build()
                    )
                    touched = true
                }

                if (touched) editedCount++

                if (ops.size >= 50) {
                    context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ArrayList(ops))
                    ops.clear()
                }
            }

            if (ops.isNotEmpty()) {
                context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
            }
            editedCount
        }
    }

    data class ContactDeletion(val removed: Int, val remaining: Int)

    suspend fun bulkDeleteContacts(contactIds: Set<Long>): Result<ContactDeletion> = withContext(Dispatchers.IO) {
        if (!hasWriteContactsPermission()) {
            return@withContext Result.failure(SecurityException("WRITE_CONTACTS permission required"))
        }
        var deleted = 0
        for (chunk in contactIds.chunked(40)) {
            val operations = ArrayList(chunk.map { id ->
                val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id)
                ContentProviderOperation.newDelete(uri).build()
            })
            try {
                deleted += context.contentResolver.applyBatch(ContactsContract.AUTHORITY, operations)
                    .count { (it.count ?: 0) > 0 }
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                if (deleted == 0) return@withContext Result.failure(error)
                break
            }
        }
        Result.success(ContactDeletion(deleted, contactIds.size - deleted))
    }

    suspend fun writeJsonToUri(uri: Uri, jsonContent: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(jsonContent.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Unable to open output stream for export")
        }
    }

    private fun upsertDataField(
        ops: ArrayList<ContentProviderOperation>,
        contactId: Long,
        rawContactId: Long,
        mimeType: String,
        column: String,
        value: String
    ) {
        val exists = context.contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(ContactsContract.Data._ID),
            "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
            arrayOf(contactId.toString(), mimeType),
            null
        )?.use { it.moveToFirst() } == true

        if (exists) {
            ops.add(
                ContentProviderOperation.newUpdate(ContactsContract.Data.CONTENT_URI)
                    .withSelection(
                        "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                        arrayOf(rawContactId.toString(), mimeType)
                    )
                    .withValue(column, value)
                    .build()
            )
        } else {
            ops.add(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)
                    .withValue(ContactsContract.Data.MIMETYPE, mimeType)
                    .withValue(column, value)
                    .build()
            )
        }
    }

    private fun normalizePhoneDigits(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return if (digits.length > 10) digits.takeLast(10) else digits
    }
}
