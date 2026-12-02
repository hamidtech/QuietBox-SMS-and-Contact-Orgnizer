package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.data.local.ChipPalette
import com.example.domain.CategoryColor
import com.example.domain.SearchMatch

@Composable
fun InboxChip(
    label: String,
    selected: Boolean,
    palette: ChipPalette,
    tint: CategoryColor,
    onClick: () -> Unit,
    count: Int = 0,
    @DrawableRes icon: Int? = null
) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < .3f
    val category = Color(if (dark) tint.dark else tint.light)
    val vivid = Color(tint.light)
    val container = when (palette) {
        ChipPalette.SIMPLE -> lerp(colors.surface, category, .35f)
        ChipPalette.PASTEL -> category
        ChipPalette.NEON -> Color(0xFF202036)
        ChipPalette.MONO -> colors.surfaceContainerHigh
    }
    val ink = when {
        palette == ChipPalette.NEON -> vivid
        palette == ChipPalette.MONO -> colors.onSurface
        dark -> Color(0xFFF5F2F7)
        else -> Color(0xFF1B2028)
    }
    val selectedInk = if (palette == ChipPalette.NEON) Color(0xFF19182A) else colors.onPrimary
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = if (icon != null) ({
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (selected) selectedInk else ink
            )
        }) else null,
        trailingIcon = if (count > 0) {{ Badge { Text(count.toString()) } }} else null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = container,
            labelColor = ink,
            selectedContainerColor = if (palette == ChipPalette.NEON) vivid else colors.primary,
            selectedLabelColor = selectedInk
        )
    )
}

@Composable
fun SearchModeMenu(mode: SearchMatch, onChange: (SearchMatch) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        AssistChip(onClick = { expanded = true }, label = { Text(mode.label) })
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            SearchMatch.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    leadingIcon = { RadioButton(selected = mode == option, onClick = null) },
                    onClick = {
                        expanded = false
                        onChange(option)
                    }
                )
            }
        }
    }
}
