package com.example

import android.Manifest
import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.ContentValues
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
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
        val initialDefault = Telephony.Sms.getDefaultSmsPackage(context)
        val packageName = context.packageName
        val readContacts = Manifest.permission.READ_CONTACTS
        val writeContacts = Manifest.permission.WRITE_CONTACTS
        val temporaryGrants = listOf(readContacts, writeContacts).filter {
            context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        fun shell(command: String) {
            ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command))
                .use { it.readBytes() }
        }

        val inserted = mutableListOf<Uri>()
        var rawContact: Uri? = null
        try {
            shell("cmd role add-role-holder --user 0 android.app.role.SMS $packageName")
            for (permission in temporaryGrants) shell("pm grant $packageName $permission")
            repeat(10) { if (!DeviceSms.canRead(context)) SystemClock.sleep(200) }
            assertTrue(DeviceSms.canRead(context))
            assertEquals(PackageManager.PERMISSION_GRANTED, context.checkSelfPermission(writeContacts))

            val first = "+12025550144"
            val second = "+12025550145"
            val unrelated = "+12025550146"
            val operations = arrayListOf(
                ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI).build(),
                ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, "QuietBox provider test")
                    .build()
            )
            for (phone in listOf(first, second)) {
                operations.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, phone).build())
            }
            rawContact = resolver.applyBatch(ContactsContract.AUTHORITY, operations).first().uri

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
            if (initialDefault != packageName) {
                shell("cmd role remove-role-holder --user 0 android.app.role.SMS $packageName")
                initialDefault?.let { shell("cmd role add-role-holder --user 0 android.app.role.SMS $it") }
            }
        }
    }
}
