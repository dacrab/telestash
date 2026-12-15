package com.telestash.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Safelight palette: warm paper and graphite neutrals so media carries the
 * colour, with one ember accent reserved for actions, selection and progress.
 */
private val LightColors =
    lightColorScheme(
        primary = Color(0xFFC2410C),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFF9E2D4),
        onPrimaryContainer = Color(0xFF44190A),
        secondary = Color(0xFF5D5A52),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE9E5DA),
        onSecondaryContainer = Color(0xFF2A2823),
        tertiary = Color(0xFF58624B),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFE1E8D7),
        onTertiaryContainer = Color(0xFF20271A),
        background = Color(0xFFF4F2EC),
        onBackground = Color(0xFF1B1A18),
        surface = Color(0xFFF4F2EC),
        onSurface = Color(0xFF1B1A18),
        surfaceVariant = Color(0xFFEAE6DD),
        onSurfaceVariant = Color(0xFF69655D),
        surfaceTint = Color.Transparent,
        inverseSurface = Color(0xFF232220),
        inverseOnSurface = Color(0xFFF2EEE6),
        inversePrimary = Color(0xFFFF9B75),
        error = Color(0xFFB3261E),
        onError = Color.White,
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
        outline = Color(0xFF8C877D),
        outlineVariant = Color(0xFFD9D4C7),
        scrim = Color.Black,
        surfaceBright = Color(0xFFFBF9F4),
        surfaceDim = Color(0xFFDCD7CB),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFAF8F3),
        surfaceContainer = Color(0xFFF0EDE5),
        surfaceContainerHigh = Color(0xFFE8E4DA),
        surfaceContainerHighest = Color(0xFFDFDACE),
    )

private val DarkColors =
    darkColorScheme(
        primary = Color(0xFFFF7A52),
        onPrimary = Color(0xFF20110A),
        primaryContainer = Color(0xFF3D1D11),
        onPrimaryContainer = Color(0xFFFFD9C8),
        secondary = Color(0xFFB8B4AA),
        onSecondary = Color(0xFF1B1A18),
        secondaryContainer = Color(0xFF2A2925),
        onSecondaryContainer = Color(0xFFE6E2D8),
        tertiary = Color(0xFFADB99E),
        onTertiary = Color(0xFF151B10),
        tertiaryContainer = Color(0xFF263020),
        onTertiaryContainer = Color(0xFFDCE8D0),
        background = Color(0xFF111113),
        onBackground = Color(0xFFECEAE4),
        surface = Color(0xFF111113),
        onSurface = Color(0xFFECEAE4),
        surfaceVariant = Color(0xFF1D1D21),
        onSurfaceVariant = Color(0xFFA8A49B),
        surfaceTint = Color.Transparent,
        inverseSurface = Color(0xFFECEAE4),
        inverseOnSurface = Color(0xFF1B1A18),
        inversePrimary = Color(0xFFC2410C),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF3B1513),
        onErrorContainer = Color(0xFFFFDAD6),
        outline = Color(0xFF77736B),
        outlineVariant = Color(0xFF313136),
        scrim = Color.Black,
        surfaceBright = Color(0xFF2A2A2F),
        surfaceDim = Color(0xFF0D0D0F),
        surfaceContainerLowest = Color(0xFF0B0B0D),
        surfaceContainerLow = Color(0xFF17171A),
        surfaceContainer = Color(0xFF1D1D21),
        surfaceContainerHigh = Color(0xFF26262B),
        surfaceContainerHighest = Color(0xFF303036),
    )

/** Nested radii: controls 10, fields 14, cards 20, sheets and dialogs 28. */
private val AppShapes =
    Shapes(
        extraSmall = RoundedCornerShape(6.dp),
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(14.dp),
        large = RoundedCornerShape(20.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )

@Composable
fun TeleStashTheme(content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        shapes = AppShapes,
        typography = AppTypography,
        content = content,
    )
}
