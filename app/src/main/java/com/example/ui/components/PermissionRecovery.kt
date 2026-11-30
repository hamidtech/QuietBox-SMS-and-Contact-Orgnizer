package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.app.ActivityCompat

fun requestOrOpenPermissionSettings(context: Context, permission: String, request: () -> Unit) {
    val activity = generateSequence(context) { (it as? ContextWrapper)?.baseContext }
        .filterIsInstance<Activity>().firstOrNull()
    val history = context.getSharedPreferences("permission_requests", Context.MODE_PRIVATE)
    if (activity != null && history.getBoolean(permission, false) &&
        !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
    ) {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)))
    } else {
        history.edit().putBoolean(permission, true).apply()
        request()
    }
}
