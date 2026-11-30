package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.provider.Telephony
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.QuietBoxDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.sms.SmsSendParts
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DataSafetyTest {
    @Test
    fun multipartPartResultsAreUniqueAndFailureIsTerminal() {
        val one = SmsSendParts(3).record(2, true)
        assertNull(one.record(2, true).record(0, true).terminalType)
        val failed = one.record(1, false)
        val restored = SmsSendParts.decode(failed.encode())!!
        assertEquals(Telephony.Sms.MESSAGE_TYPE_FAILED, restored.record(0, true).terminalType)
        assertEquals(Telephony.Sms.MESSAGE_TYPE_SENT, one.record(0, true).record(1, true).terminalType)
    }

    @Test
    fun draftsRemainBoundToTheirAddressAcrossHandoffs() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = UserPreferencesRepository(context)
        preferences.saveDraft("15551234567", "first number")
        preferences.saveDraft("15557654321", "شماره دوم")
        preferences.saveDraft("handoff", "forwarded text")
        assertEquals("first number", preferences.getDraftForChat("15551234567", "15551234567"))
        assertEquals("شماره دوم", preferences.getDraftForChat("15557654321", "15557654321"))
        assertEquals(mapOf("15551234567" to "first number", "15557654321" to "شماره دوم"), preferences.inboxDrafts.first())
    }

    @Test
    fun releaseV2MigrationPreservesMessagesRulesAndSessions() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "quietbox-v2-test.db"
        val path = context.getDatabasePath(name)
        path.parentFile?.mkdirs()
        val fixture = checkNotNull(javaClass.getResourceAsStream("/quietbox-v2.sql")).bufferedReader().use { it.readText() }
        SQLiteDatabase.openOrCreateDatabase(path, null).use { db ->
            fixture.split(';').map(String::trim).filter(String::isNotBlank).forEach(db::execSQL)
            db.version = 2
        }
        val database = Room.databaseBuilder(context, QuietBoxDatabase::class.java, name)
            .addMigrations(QuietBoxDatabase.MIGRATION_2_3, QuietBoxDatabase.MIGRATION_3_4).build()
        try {
            val dao = database.quietBoxDao()
            assertEquals("Persian SMS", dao.observeActiveMessages().first().single().body)
            assertEquals("old match", dao.getAllFilterRulesOnce().single { it.name == "My existing rule" }.pattern)
            assertEquals("Study", dao.observeFocusSessions().first().single().label)
        } finally {
            database.close()
            context.deleteDatabase(name)
        }
    }
}
