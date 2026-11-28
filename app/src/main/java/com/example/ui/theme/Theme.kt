package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class QuietBoxExtendedColors(
    val urgent: Color,
    val urgentContainer: Color,
    val onUrgentContainer: Color,
    val focus: Color,
    val focusContainer: Color,
    val onFocusContainer: Color,
    val spam: Color,
    val spamContainer: Color,
    val onSpamContainer: Color,
    val cardBorder: Color,
    val cleanAccent: Color
)

private val LightExtendedColors = QuietBoxExtendedColors(
    urgent = UrgentTerracotta,
    urgentContainer = UrgentBlushContainer,
    onUrgentContainer = DeepTerracottaInk,
    focus = IndigoFocusSecondary,
    focusContainer = IndigoContainer,
    onFocusContainer = DeepIndigoInk,
    spam = SpamAmber,
    spamContainer = SpamAmberContainer,
    onSpamContainer = DeepAmberInk,
    cardBorder = SubtleOutline,
    cleanAccent = ForestSlatePrimary
)

private val DarkExtendedColors = QuietBoxExtendedColors(
    urgent = SoftCoralUrgent,
    urgentContainer = DarkUrgentContainer,
    onUrgentContainer = SoftCoralUrgent,
    focus = SoftLavenderIndigo,
    focusContainer = DarkIndigoContainer,
    onFocusContainer = SoftLavenderIndigo,
    spam = WarmGoldSpam,
    spamContainer = DarkSpamContainer,
    onSpamContainer = WarmGoldSpam,
    cardBorder = DarkOutline,
    cleanAccent = LuminousMintPrimary
)

val LocalQuietBoxColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = ForestSlatePrimary,
    onPrimary = Color.White,
    primaryContainer = MintContainer,
    onPrimaryContainer = DeepForestInk,
    secondary = IndigoFocusSecondary,
    onSecondary = Color.White,
    secondaryContainer = IndigoContainer,
    onSecondaryContainer = DeepIndigoInk,
    tertiary = UrgentTerracotta,
    onTertiary = Color.White,
    tertiaryContainer = UrgentBlushContainer,
    onTertiaryContainer = DeepTerracottaInk,
    background = AlabasterBg,
    onBackground = CharcoalInk,
    surface = PureCardSurface,
    onSurface = CharcoalInk,
    surfaceVariant = SoftMistSurface,
    onSurfaceVariant = MutedSlateInk,
    outline = SubtleOutline,
    error = UrgentTerracotta,
    errorContainer = UrgentBlushContainer,
    onErrorContainer = DeepTerracottaInk
)

private val DarkColorScheme = darkColorScheme(
    primary = LuminousMintPrimary,
    onPrimary = DeepForestInk,
    primaryContainer = DarkMintContainer,
    onPrimaryContainer = LuminousMintPrimary,
    secondary = SoftLavenderIndigo,
    onSecondary = DeepIndigoInk,
    secondaryContainer = DarkIndigoContainer,
    onSecondaryContainer = SoftLavenderIndigo,
    tertiary = SoftCoralUrgent,
    onTertiary = DeepTerracottaInk,
    tertiaryContainer = DarkUrgentContainer,
    onTertiaryContainer = SoftCoralUrgent,
    background = ObsidianBg,
    onBackground = CrispOffWhiteInk,
    surface = CharcoalCardSurface,
    onSurface = CrispOffWhiteInk,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = MutedSilverInk,
    outline = DarkOutline,
    error = SoftCoralUrgent,
    errorContainer = DarkUrgentContainer,
    onErrorContainer = SoftCoralUrgent
)

private val QuietBoxShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun QuietBoxTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalQuietBoxColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = QuietBoxTypography,
            shapes = QuietBoxShapes,
            content = content
        )
    }
}
