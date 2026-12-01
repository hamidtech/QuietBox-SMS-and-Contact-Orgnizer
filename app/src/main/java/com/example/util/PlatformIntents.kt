package com.example.util

import android.content.Context
import android.content.Intent

object PlatformIntents {

    suspend fun shareJsonFile(context: Context, title: String, json: String): Boolean = try {
        val file = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val directory = java.io.File(context.cacheDir, "backups").apply { mkdirs() }
            java.io.File.createTempFile("QuietBox-contacts-", ".json", directory).apply { writeText(json) }
        }
        val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = android.content.ClipData.newRawUri(title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(share, title))
        true
    } catch (_: java.io.IOException) {
        false
    } catch (_: android.content.ActivityNotFoundException) {
        false
    }

    fun shareSummaryText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }
}
