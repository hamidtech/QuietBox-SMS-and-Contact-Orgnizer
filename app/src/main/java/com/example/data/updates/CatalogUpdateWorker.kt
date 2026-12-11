package com.example.data.updates

import android.content.Context
import android.util.AtomicFile
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.data.local.QuietBoxDatabase
import com.example.data.local.QuietBoxRepository
import com.example.data.local.UserPreferencesRepository
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

class CatalogUpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val context = applicationContext
        val notifier = LocalNotificationHelper(context)
        try {
            val apply = inputData.getBoolean("apply", false)
            val preview = inputData.getBoolean("preview", true)
            notifier.showCatalogProgress(if (apply) "Preparing catalog" else "Downloading catalog")
            val catalog = if (apply) readPreview(context) ?: error("Refresh the catalog before applying it.")
                else FilterCatalog.download { received, total ->
                    notifier.showCatalogProgress("Downloading catalog", received, total)
                }
            val status = if (apply || (!preview && catalog.packages.isEmpty())) {
                val prefs = UserPreferencesRepository(context)
                val repo = QuietBoxRepository(QuietBoxDatabase.getInstance(context).quietBoxDao(), prefs, notifier, context)
                val installed = prefs.filterCatalog.first()
                require(installed == null || catalog.version >= installed.version) {
                    "This catalog is older than the installed version. Refresh before applying."
                }
                val selected = catalog.selecting(inputData.getStringArray("packages").orEmpty().toSet(),
                    installed, prefs.starterCategories).validate()
                repo.installCatalog(selected, inputData.getBoolean("preserve", true), inputData.getBoolean("reapply", false)) { stage, current, total ->
                    notifier.showCatalogProgress(stage, current.toLong(), total.toLong())
                }
                clearPreview(context)
                "Catalog ${catalog.version} applied."
            } else {
                notifier.showCatalogProgress("Validating and saving preview")
                val bytes = Json.encodeToString(FilterCatalog.serializer(), catalog).encodeToByteArray()
                val file = previewFile(context)
                val stream = file.startWrite()
                try {
                    stream.write(bytes)
                    file.finishWrite(stream)
                } catch (error: Exception) {
                    file.failWrite(stream)
                    throw error
                }
                "Catalog ${catalog.version} is ready for review."
            }
            notifier.showSmsNotice("Filter catalog", status, LocalNotificationHelper.CHANNEL_CATALOG)
            Result.success(workDataOf(MESSAGE to status))
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            val reason = error.message.orEmpty().take(320).ifBlank { "Try refreshing the catalog again." }
            notifier.showSmsNotice("Filter catalog update failed", reason, LocalNotificationHelper.CHANNEL_CATALOG)
            Result.failure(workDataOf(MESSAGE to reason))
        } finally {
            notifier.clearCatalogProgress()
        }
    }

    companion object {
        const val WORK = "filter-catalog-update"
        const val MESSAGE = "message"

        fun enqueue(context: Context, apply: Boolean, preview: Boolean, packages: Set<String>, preserve: Boolean, reapply: Boolean) {
            val request = OneTimeWorkRequestBuilder<CatalogUpdateWorker>().setInputData(workDataOf(
                "apply" to apply, "preview" to preview, "packages" to packages.toTypedArray(),
                "preserve" to preserve, "reapply" to reapply
            )).build()
            WorkManager.getInstance(context).enqueueUniqueWork(WORK, ExistingWorkPolicy.KEEP, request)
        }

        private fun previewFile(context: Context) = AtomicFile(File(context.filesDir, "filter-catalog-preview.json"))

        fun clearPreview(context: Context) = previewFile(context).delete()

        fun readPreview(context: Context): FilterCatalog? = runCatching {
            Json.decodeFromString(FilterCatalog.serializer(), previewFile(context).readFully().decodeToString()).validate()
        }.getOrNull()
    }
}
