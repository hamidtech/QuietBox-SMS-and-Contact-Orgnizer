package com.example

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.provider.ContactsContract
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.contacts.ContactRepository
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ContactLinksTest {
    @Test
    fun independentLinksCanBeUndoneInOneBatch() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val automation = instrumentation.uiAutomation
        automation.grantRuntimePermission(context.packageName, Manifest.permission.READ_CONTACTS)
        automation.grantRuntimePermission(context.packageName, Manifest.permission.WRITE_CONTACTS)
        val resolver = context.contentResolver
        val repo = ContactRepository(context)
        val rawIds = mutableListOf<Long>()

        fun insertRecord() {
            val raw = checkNotNull(resolver.insert(ContactsContract.RawContacts.CONTENT_URI, ContentValues()))
            val rawId = ContentUris.parseId(raw)
            rawIds += rawId
            checkNotNull(resolver.insert(ContactsContract.Data.CONTENT_URI, ContentValues().apply {
                put(ContactsContract.Data.RAW_CONTACT_ID, rawId)
                put(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                put(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, "QuietBox test ${UUID.randomUUID()}")
            }))
        }

        fun aggregateId(rawId: Long): Long = checkNotNull(resolver.query(
            ContentUris.withAppendedId(ContactsContract.RawContacts.CONTENT_URI, rawId),
            arrayOf(ContactsContract.RawContacts.CONTACT_ID), null, null, null
        )).use { check(it.moveToFirst()); it.getLong(0) }

        try {
            repeat(4) { insertRecord() }
            val indexed = repo.loadAllContacts().associateBy { it.primaryRawContactId }
            val pairs = rawIds.chunked(2).map { (first, second) ->
                assertNotEquals(aggregateId(first), aggregateId(second))
                indexed.getValue(first) to indexed.getValue(second)
            }
            val receipt = repo.linkContacts(pairs)
            assertEquals(2, receipt.size)
            rawIds.chunked(2).forEach { (first, second) -> assertEquals(aggregateId(first), aggregateId(second)) }
            repo.undoContactLinks(receipt)
            rawIds.chunked(2).forEach { (first, second) -> assertNotEquals(aggregateId(first), aggregateId(second)) }
        } finally {
            rawIds.forEach { rawId ->
                resolver.delete(ContentUris.withAppendedId(ContactsContract.RawContacts.CONTENT_URI, rawId), null, null)
            }
        }
        Unit
    }
}
