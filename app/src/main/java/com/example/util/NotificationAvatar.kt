package com.example.util

import android.Manifest
import android.app.Notification
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.example.R

/** Bounded notification image; the small system icon always remains QuietBox. */
internal object NotificationAvatar {
    private const val SIZE = 96

    private fun render(drawable: Drawable?): Bitmap? = drawable?.let {
        Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888).also { bitmap ->
            it.setBounds(0, 0, SIZE, SIZE)
            it.draw(Canvas(bitmap))
        }
    }

    fun brand(context: Context): Bitmap? =
        runCatching { render(ContextCompat.getDrawable(context, R.drawable.ic_quietbox_brand)) }.getOrNull()

    fun fromExisting(context: Context, notification: Notification): Bitmap? =
        runCatching { render(notification.getLargeIcon()?.loadDrawable(context)) }.getOrNull()

    fun forSender(context: Context, address: String): Bitmap? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) !=
            PackageManager.PERMISSION_GRANTED) return brand(context)
        return runCatching {
            val lookup = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(address))
            val photo = context.contentResolver.query(lookup,
                arrayOf(ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.takeIf { !cursor.moveToNext() } else null
            }
            val uri = photo?.let(Uri::parse) ?: return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > SIZE * 2) sample *= 2
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@runCatching null
            Bitmap.createScaledBitmap(decoded, SIZE, SIZE, true)
        }.getOrNull() ?: brand(context)
    }
}
