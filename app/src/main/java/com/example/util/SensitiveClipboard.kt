package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle

/** Android may hide the clipboard preview; this is not a guarantee of clipboard secrecy. */
object SensitiveClipboard {
    fun copy(context: Context, text: String, label: String = "SMS") {
        val clip = ClipData.newPlainText(label, text)
        clip.description.extras = PersistableBundle().apply {
            putBoolean("android.content.extra.IS_SENSITIVE", true)
        }
        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
    }
}
