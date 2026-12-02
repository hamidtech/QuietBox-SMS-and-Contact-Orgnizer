package com.example.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ContactAvatar(name: String?, photoUri: String?, modifier: Modifier = Modifier, group: Boolean = false) {
    val context = LocalContext.current
    val image by produceState<ImageBitmap?>(null, photoUri, context) {
        value = null
        value = photoUri?.let { photo ->
            withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(Uri.parse(photo))?.use {
                        BitmapFactory.decodeStream(it)?.asImageBitmap()
                    }
                } catch (_: SecurityException) {
                    null
                } catch (_: java.io.IOException) {
                    null
                }
            }
        }
    }
    val initial = name?.trim()?.takeIf { it.isNotEmpty() }?.codePointAt(0)
        ?.takeIf(Character::isLetter)?.let { String(Character.toChars(it)) }
    val colors = MaterialTheme.colorScheme
    val (container, ink) = when {
        group -> colors.secondaryContainer to colors.onSecondaryContainer
        initial == null -> colors.surfaceContainerHigh to colors.onSurfaceVariant
        name.orEmpty().hashCode() % 2 == 0 -> colors.primaryContainer to colors.onPrimaryContainer
        else -> colors.surfaceVariant to colors.onSurfaceVariant
    }
    Surface(modifier, shape = CircleShape, color = container, contentColor = ink) {
        Box(contentAlignment = Alignment.Center) {
            val bitmap = image
            when {
                bitmap != null -> Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                initial != null && !group -> Text(initial, style = MaterialTheme.typography.titleSmall)
                else -> Icon(
                    if (group) Icons.Default.Group else Icons.Default.Person,
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth(.48f)
                )
            }
        }
    }
}
