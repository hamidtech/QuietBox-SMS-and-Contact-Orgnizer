package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource

@Composable
internal fun usesDarkArtwork(): Boolean = MaterialTheme.colorScheme.surface.luminance() < .35f

@Composable
internal fun QuietBoxArtwork(
    @DrawableRes light: Int,
    @DrawableRes dark: Int,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(if (usesDarkArtwork()) dark else light),
        contentDescription = null,
        modifier = modifier
    )
}
