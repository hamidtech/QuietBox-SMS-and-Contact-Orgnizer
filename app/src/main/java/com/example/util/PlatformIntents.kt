package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.domain.MessagePlatform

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

    fun launchPlatformApp(context: Context, platform: MessagePlatform): Boolean {
        val pkg = platform.packageName ?: return false
        val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return false
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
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
