package com.example.util

import android.Manifest
import android.app.Notification
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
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
        runCatching { render(ContextCompat.getDrawable(context, R.mipmap.ic_launcher_round)) }.getOrNull()

    fun fromExisting(context: Context, notification: Notification): Bitmap? =
        runCatching { render(notification.getLargeIcon()?.loadDrawable(context)) }.getOrNull()

    private fun circularPortrait(photo: Bitmap): Bitmap {
        val scale = SIZE.toFloat() / minOf(photo.width, photo.height)
        val transform = Matrix().apply {
            setScale(scale, scale)
            postTranslate((SIZE - photo.width * scale) / 2, (SIZE - photo.height * scale) / 2)
        }
        val photoShader = BitmapShader(photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(transform)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = photoShader
        }
        val radius = SIZE / 2f
        return Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888).also { portrait ->
            Canvas(portrait).drawCircle(radius, radius, radius, paint)
        }
    }

    fun forSender(context: Context, address: String): Bitmap? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) !=
            PackageManager.PERMISSION_GRANTED) return brand(context)
        return runCatching {
            val lookup = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(address))
            val photo = context.contentResolver.query(
                lookup,
                arrayOf(ContactsContract.PhoneLookup._ID, ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI,
                    ContactsContract.PhoneLookup.PHOTO_URI),
                null, null, null
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val contactId = cursor.getLong(0)
                var uri: String? = null
                do {
                    if (cursor.getLong(0) != contactId) return@use null
                    uri = uri ?: cursor.getString(1) ?: cursor.getString(2)
                } while (cursor.moveToNext())
                uri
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
            circularPortrait(decoded)
        }.getOrNull() ?: brand(context)
    }
}
