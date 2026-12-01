package com.example.ui.components

import androidx.compose.ui.text.style.TextDirection

internal fun contactTextDirection(name: String): TextDirection =
    if (name.any { it.isLetter() && it.code in 0x0600..0x08ff }) TextDirection.Rtl
    else TextDirection.Content
