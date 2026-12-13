package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatPaint
import androidx.compose.material.icons.outlined.Wallpaper
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.domain.ChatBubbleTone
import com.example.domain.ChatOptions
import com.example.domain.ChatWallpaper
import com.example.ui.screens.SettingChoice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun ChatWallpaperSettings(options: ChatOptions, update: (ChatOptions) -> Unit) {
    val context = LocalContext.current
    var error by remember { mutableStateOf(false) }
    val photo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            error = try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                update(options.copy(wallpaper = ChatWallpaper.PHOTO, wallpaperUri = uri.toString()))
                false
            } catch (_: SecurityException) { true }
        }
    }
    SettingChoice("Chat background", options.wallpaper, ChatWallpaper.entries.filter { it != ChatWallpaper.PHOTO || options.wallpaperUri != null },
        ChatWallpaper::label, Icons.Outlined.Wallpaper) { update(options.copy(wallpaper = it)) }
    TextButton(onClick = { photo.launch(arrayOf("image/*")) }) { Text("Choose wallpaper photo") }
    if (error) Text("QuietBox could not keep access to this photo.", color = MaterialTheme.colorScheme.error)
    SettingChoice("Outgoing bubble color", options.bubbleTone, ChatBubbleTone.entries, ChatBubbleTone::label, Icons.Outlined.FormatPaint) {
        update(options.copy(bubbleTone = it))
    }
    Box(Modifier.fillMaxWidth().height(96.dp)) {
        ChatWallpaperBackground(options, Modifier.matchParentSize())
        Surface(Modifier.padding(12.dp).align(androidx.compose.ui.Alignment.CenterEnd),
            color = chatOutgoingColor(options), shape = MaterialTheme.shapes.medium) {
            Text("Wallpaper preview", Modifier.padding(10.dp), color = chatOutgoingInk(options))
        }
    }
}

@Composable
internal fun ChatWallpaperBackground(options: ChatOptions, modifier: Modifier) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, options.wallpaper, options.wallpaperUri) {
        value = null
        if (options.wallpaper != ChatWallpaper.PHOTO) return@produceState
        val uri = options.wallpaperUri?.let(Uri::parse) ?: return@produceState
        if (uri.scheme != "content") return@produceState
        value = withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var factor = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / factor > 1920) factor *= 2
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = factor })
                }?.asImageBitmap()
            } catch (_: java.io.IOException) { null }
              catch (_: SecurityException) { null }
        }
    }
    when (options.wallpaper) {
        ChatWallpaper.NONE -> Unit
        ChatWallpaper.GRADIENT, ChatWallpaper.GRID -> Canvas(modifier.background(colors.surfaceContainerLow)) {
            val step = 36.dp.toPx()
            val ink = colors.onSurface.copy(alpha = .09f)
            val width = 1.dp.toPx()
            for (row in 0..(size.height / step).toInt()) {
                for (column in 0..(size.width / step).toInt()) {
                    val center = Offset((column + .5f) * step, (row + .5f) * step)
                    if (options.wallpaper == ChatWallpaper.GRADIENT) {
                        drawCircle(ink, step * .24f, center, style = Stroke(width))
                        drawCircle(ink, step * .12f, center, style = Stroke(width))
                    } else {
                        val arm = Offset(step * .10f, 0f)
                        val vertical = Offset(0f, step * .10f)
                        drawLine(ink, center - arm, center + arm, width)
                        drawLine(ink, center - vertical, center + vertical, width)
                    }
                }
            }
        }
        ChatWallpaper.DOODLES -> Canvas(modifier.background(colors.surfaceContainerLow)) {
            val step = 48.dp.toPx()
            val ink = colors.onSurface.copy(alpha = .09f)
            for (row in 0..(size.height / step).toInt()) {
                for (column in 0..(size.width / step).toInt()) {
                    val center = Offset((column + if (row % 2 == 0) .24f else .65f) * step, (row + .5f) * step)
                    val unit = step * .10f
                    val weight = 1.dp.toPx()
                    drawCircle(ink, radius = unit * 1.65f, center = center, style = Stroke(width = weight))
                    drawLine(ink, center + Offset(unit, unit), center + Offset(unit * 1.85f, unit * 1.85f),
                        strokeWidth = weight, cap = StrokeCap.Round)
                    for (dot in -1..1) {
                        drawCircle(ink, radius = unit * .19f, center = center + Offset(dot * unit * .55f, 0f))
                    }
                }
            }
        }
        ChatWallpaper.HEART_DOODLES -> Canvas(modifier.background(colors.surfaceContainerLow)) {
            val step = 52.dp.toPx()
            val unit = 8.dp.toPx()
            val ink = colors.onSurface.copy(alpha = .10f)
            val stroke = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
            for (row in 0..(size.height / step).toInt()) {
                for (column in 0..(size.width / step).toInt()) {
                    val x = (column + if (row % 2 == 0) .28f else .72f) * step
                    val y = (row + .5f) * step
                    val heart = Path().apply {
                        moveTo(x, y + unit)
                        cubicTo(x - unit * 2, y - unit * .35f, x - unit * .65f, y - unit * 1.65f, x, y - unit * .55f)
                        cubicTo(x + unit * .65f, y - unit * 1.65f, x + unit * 2, y - unit * .35f, x, y + unit)
                        close()
                    }
                    drawPath(heart, ink, style = stroke)
                }
            }
        }
        ChatWallpaper.PHOTO -> bitmap?.let {
            Box(modifier) {
                Image(it, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                Box(Modifier.matchParentSize().background(colors.surface.copy(alpha = .58f)))
            }
        }
    }
}

@Composable
internal fun chatOutgoingColor(options: ChatOptions): Color {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < .4f
    return when (options.bubbleTone) {
        ChatBubbleTone.THEME -> colors.primaryContainer
        ChatBubbleTone.SAGE -> if (dark) Color(0xff254038) else Color(0xffd8f2e7)
        ChatBubbleTone.SKY -> if (dark) Color(0xff253b57) else Color(0xffd7eaff)
        ChatBubbleTone.LILAC -> if (dark) Color(0xff423351) else Color(0xffefdffd)
    }
}

@Composable
internal fun chatOutgoingInk(options: ChatOptions): Color {
    val background = chatOutgoingColor(options).luminance()
    val preferred = if (options.bubbleTone == ChatBubbleTone.THEME) MaterialTheme.colorScheme.onPrimaryContainer
        else if (background > .45f) Color(0xff192028) else Color(0xfff1f4f8)
    val foreground = preferred.luminance()
    val ratio = (maxOf(background, foreground) + .05f) / (minOf(background, foreground) + .05f)
    if (ratio >= 4.5f) return preferred
    return if ((background + .05f) / .05f >= 1.05f / (background + .05f)) Color.Black else Color.White
}
