package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri

object PlatformIntents {

    fun openSmsReply(context: Context, recipient: String, prefillBody: String = ""): Boolean {
        val cleanRecipient = recipient.filter { it.isDigit() || it == '+' }
        val uri = Uri.parse("smsto:${Uri.encode(cleanRecipient)}")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            if (prefillBody.isNotBlank()) {
                putExtra("sms_body", prefillBody)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openDialer(context: Context, phoneNumber: String): Boolean {
        val cleanNumber = phoneNumber.filter { it.isDigit() || it == '+' }
        if (cleanNumber.isEmpty()) return false
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanNumber")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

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
