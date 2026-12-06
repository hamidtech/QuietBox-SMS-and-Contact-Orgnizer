package com.example.data.sms

import android.content.Context
import android.provider.Telephony
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Operation
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.data.local.PendingSmsDeletion
import com.example.data.local.QuietBoxDatabase
import com.example.util.LocalNotificationHelper
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object PendingSmsDeletes {
    const val WINDOW_MILLIS = 5 * 60_000L
    const val NOTIFICATION_BATCH_PREFIX = "notification-"
    private const val BATCH = "batch"

    fun schedule(context: Context, batch: String, deadline: Long): Operation {
        val request = OneTimeWorkRequestBuilder<DeleteSmsWorker>()
            .setInitialDelay((deadline - System.currentTimeMillis()).coerceAtLeast(0), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(BATCH to batch))
            .build()
        return WorkManager.getInstance(context).enqueueUniqueWork("delete-sms-$batch", ExistingWorkPolicy.KEEP, request)
    }

    suspend fun recover(context: Context) {
        QuietBoxDatabase.getInstance(context).quietBoxDao().getAllPendingSms()
            .distinctBy(PendingSmsDeletion::batchId)
            .forEach { schedule(context, it.batchId, it.undoUntilMillis) }
    }

    class DeleteSmsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
            val batch = inputData.getString(BATCH) ?: return@withContext Result.failure()
            val context = applicationContext
            val dao = QuietBoxDatabase.getInstance(context).quietBoxDao()
            val rows = dao.getPendingSms(batch)
            if (rows.isEmpty()) return@withContext Result.success()
            if (rows.any { it.undoUntilMillis > System.currentTimeMillis() }) return@withContext Result.retry()

            try {
                check(DeviceSms.isDefault(context))
                val removed = rows.filter { entry ->
                    context.contentResolver.delete(
                        Telephony.Sms.CONTENT_URI,
                        "${Telephony.Sms._ID} = ? AND ${Telephony.Sms.ADDRESS} = ? AND ${Telephony.Sms.DATE} = ?",
                        arrayOf(entry.externalSmsId.toString(), entry.address, entry.receivedAtMillis.toString())
                    ) > 0
                }
                removed.map(PendingSmsDeletion::externalSmsId).chunked(400)
                    .forEach { dao.deleteIndexedSms(it) }
                dao.clearPendingSms(batch)
                Result.success()
            } catch (exception: RuntimeException) {
                if (exception is kotlinx.coroutines.CancellationException) throw exception
                dao.clearPendingSms(batch)
                if (!batch.startsWith(NOTIFICATION_BATCH_PREFIX)) {
                    LocalNotificationHelper(context).showSmsNotice(
                        "SMS deletion interrupted", "Remaining messages are available in your inbox."
                    )
                }
                Result.failure()
            }
        }
    }
}
