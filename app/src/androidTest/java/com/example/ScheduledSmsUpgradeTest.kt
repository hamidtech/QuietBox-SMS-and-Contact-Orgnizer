package com.example

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.data.sms.DeviceSms
import com.example.data.sms.SmsSchedule
import com.example.data.sms.ScheduledSms
import com.example.data.sms.ScheduledSmsStatus
import java.util.UUID
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScheduledSmsUpgradeTest {
    @Test
    fun restoresPreviouslySavedMessageAsDelayedWorkAndCancelsIt() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val id = UUID.randomUUID().toString()
        val sendAt = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(1)
        val store = context.getSharedPreferences("scheduled_sms", Context.MODE_PRIVATE)
        val workManager = WorkManager.getInstance(context)
        val workName = "scheduled_sms$id"

        // Match the older persisted schema, which has no status field.
        val legacyMessage = """{"id":"$id","recipient":"2025550145","body":"Synthetic scheduled message","sendAt":$sendAt}"""
        assertTrue(store.edit().putString(id, legacyMessage).commit())

        try {
            SmsSchedule.restore(context)
            SmsSchedule.restore(context)

            assertEquals(sendAt, SmsSchedule.list(context).single { it.id == id }.sendAt)
            val work = workManager.getWorkInfosForUniqueWork(workName).get(10, TimeUnit.SECONDS).single()
            assertEquals(WorkInfo.State.ENQUEUED, work.state)

            SmsSchedule.cancel(context, id)
            assertTrue(SmsSchedule.list(context).none { it.id == id })
            val cancelled = workManager.getWorkInfosForUniqueWork(workName).get(10, TimeUnit.SECONDS).single()
            assertEquals(WorkInfo.State.CANCELLED, cancelled.state)
        } finally {
            SmsSchedule.cancel(context, id)
        }
    }
    @Test
    fun restoredScheduleRequiresReviewAndNeverEnqueuesWork() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val id = UUID.randomUUID().toString()
        val message = ScheduledSms(id, "2025550145", "Synthetic restored SMS",
            System.currentTimeMillis() + TimeUnit.DAYS.toMillis(1), subscriptionId = 99)
        try {
            SmsSchedule.restoreForReview(context, listOf(message))
            SmsSchedule.restore(context)
            SmsSchedule.restoreForReview(context, listOf(message.copy(body = "Different archive")))
            val restored = SmsSchedule.list(context).single { it.id == id }
            assertEquals(ScheduledSmsStatus.REVIEW, restored.status)
            assertEquals(null, restored.subscriptionId)
            assertEquals(message.body, restored.body)
            // The CI emulator grants the SMS role before running provider-backed tests.
            if (DeviceSms.isDefault(context)) {
                val rejected = runCatching {
                    SmsSchedule.edit(context, restored, restored.body, restored.sendAt)
                }.exceptionOrNull()
                assertTrue(rejected is IllegalArgumentException)
                assertEquals(restored, SmsSchedule.list(context).single { it.id == id })
            }
            val work = WorkManager.getInstance(context).getWorkInfosForUniqueWork("scheduled_sms$id")
                .get(10, TimeUnit.SECONDS)
            assertTrue(work.isEmpty())
        } finally {
            SmsSchedule.cancel(context, id)
        }
    }
}
