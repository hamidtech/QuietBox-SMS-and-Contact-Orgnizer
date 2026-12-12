package com.example

import android.Manifest
import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.ContentValues
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.Telephony
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.sms.ContactNotificationRead
import com.example.data.sms.DeviceSms
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ContactNotificationReadProviderTest {
    @Test
    fun marksVerifiedContactAcrossBothNumbersBeyondNotificationCap() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
        assumeTrue(Build.FINGERPRINT.contains("generic") || Build.HARDWARE in setOf("ranchu", "goldfish"))

        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val resolver = context.contentResolver
        val requiredInCi = InstrumentationRegistry.getArguments().getString("requireSmsProviderFixture") == "true"
        if (requiredInCi) assertTrue("Set QuietBox as the default SMS app before instrumentation", DeviceSms.canRead(context))
        else assumeTrue(DeviceSms.canRead(context))
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.READ_CONTACTS)
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.WRITE_CONTACTS)

        val inserted = mutableListOf<Uri>()
        var rawContact: Uri? = null
        try {
            assertEquals(PackageManager.PERMISSION_GRANTED, context.checkSelfPermission(Manifest.permission.WRITE_CONTACTS))

            val first = "+12025550144"
            val second = "+12025550145"
            val unrelated = "+12025550146"
            rawContact = checkNotNull(resolver.insert(ContactsContract.RawContacts.CONTENT_URI, ContentValues()))
            val rawContactId = ContentUris.parseId(rawContact)
            val operations = arrayListOf(
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, "QuietBox provider test")
                    .build()
            )
            for (phone in listOf(first, second)) {
                operations.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValue(ContactsContract.Data.RAW_CONTACT_ID, rawContactId)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, phone).build())
            }
            resolver.applyBatch(ContactsContract.AUTHORITY, operations)

            val cutoff = System.currentTimeMillis()
            fun insert(address: String, date: Long): Long {
                val row = checkNotNull(resolver.insert(Telephony.Sms.Inbox.CONTENT_URI, ContentValues().apply {
                    put(Telephony.Sms.ADDRESS, address)
                    put(Telephony.Sms.BODY, "QuietBox synthetic provider fixture")
                    put(Telephony.Sms.DATE, date)
                    put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
                    put(Telephony.Sms.READ, 0)
                    put(Telephony.Sms.SEEN, 0)
                }))
                inserted.add(row)
                return ContentUris.parseId(row)
            }

            val firstIds = (1..27).map { insert(first, cutoff - it) }
            val secondIds = (31..33).map { insert(second, cutoff - it) }
            val otherId = insert(unrelated, cutoff - 40)
            val laterId = insert(second, cutoff + 1)
            val action = ContactNotificationRead(context).mark(first, firstIds.first(), cutoff - 1, cutoff)
            val expected = (firstIds + secondIds).toSet()
            assertTrue(action.complete)
            assertEquals(expected, action.readIds)
            for (id in expected + setOf(otherId, laterId)) {
                val state = resolver.query(DeviceSms.uri(id), arrayOf(Telephony.Sms.READ, Telephony.Sms.SEEN),
                    null, null, null)?.use { cursor ->
                    check(cursor.moveToFirst())
                    cursor.getInt(0) to cursor.getInt(1)
                }
                assertEquals(if (id in expected) 1 to 1 else 0 to 0, state)
            }
        } finally {
            inserted.forEach { resolver.delete(it, null, null) }
            rawContact?.let { resolver.delete(it, null, null) }
        }
    }
}
