package com.example.data.local

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.util.LocalNotificationHelper
import java.util.concurrent.TimeUnit

class FocusCompletionWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val end = inputData.getLong(FINISH_AT, 0L)
        if (end <= 0) return Result.failure()
        if (end > System.currentTimeMillis()) return Result.retry()
        val context = applicationContext
        val repository = QuietBoxRepository(
            QuietBoxDatabase.getInstance(context).quietBoxDao(), UserPreferencesRepository(context),
            LocalNotificationHelper(context), context
        )
        return try {
            repository.finishFocusSession(completedNaturally = true, expectedEnd = end)
            Result.success()
        } catch (_: java.io.IOException) {
            Result.retry()
        } catch (_: android.database.sqlite.SQLiteException) {
            Result.retry()
        }
    }

    companion object {
        private const val FINISH_AT = "finish_at"

        fun schedule(context: Context, end: Long) {
            val work = OneTimeWorkRequestBuilder<FocusCompletionWorker>()
                .setInitialDelay((end - System.currentTimeMillis()).coerceAtLeast(0), TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(FINISH_AT to end)).build()
            WorkManager.getInstance(context).enqueueUniqueWork("quietbox-focus-$end", ExistingWorkPolicy.KEEP, work)
        }
    }
}
