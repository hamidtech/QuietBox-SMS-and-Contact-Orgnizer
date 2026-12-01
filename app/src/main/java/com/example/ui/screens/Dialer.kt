package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri

fun dialNumber(context: Context, number: String) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))
    try { context.startActivity(intent) } catch (_: android.content.ActivityNotFoundException) {
        android.widget.Toast.makeText(context, "No phone app available.", android.widget.Toast.LENGTH_SHORT).show()
    }
}
