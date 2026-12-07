@file:Suppress("MagicNumber")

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

/** Ink-tinted neutrals. Color belongs to the photos, not the chrome. */
private val Light =
    lightColorScheme(
        primary = Color(0xFF0B5C8F),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE8EEF3),
        onPrimaryContainer = Color(0xFF111827),
        secondary = Color(0xFF4B5565),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFECEFF4),
        onSecondaryContainer = Color(0xFF111827),
        tertiary = Color(0xFF6B7487),
        onTertiary = Color.White,
        background = Color(0xFFF5F7FA),
        onBackground = Color(0xFF111827),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF111827),
        surfaceVariant = Color(0xFFECEFF4),
        onSurfaceVariant = Color(0xFF4B5565),
        surfaceTint = Color(0xFF0B5C8F),
        inverseSurface = Color(0xFF111827),
        inverseOnSurface = Color(0xFFF5F7FA),
        error = Color(0xFFB3261E),
        onError = Color.White,
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
        outline = Color(0xFFCBD3DC),
        outlineVariant = Color(0xFFE1E6EB),
        scrim = Color.Black,
        surfaceBright = Color.White,
        surfaceDim = Color(0xFFE1E6EB),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF0F3F7),
        surfaceContainer = Color(0xFFECEFF4),
        surfaceContainerHigh = Color(0xFFE6EBF1),
        surfaceContainerHighest = Color(0xFFDFE5EC),
    )

private val Dark =
    darkColorScheme(
        primary = Color(0xFF7FC4EE),
        onPrimary = Color(0xFF0B0D14),
        primaryContainer = Color(0xFF1A1E28),
        onPrimaryContainer = Color(0xFFEEF0F5),
        secondary = Color(0xFFA3A9B8),
        onSecondary = Color(0xFF0B0D14),
        secondaryContainer = Color(0xFF1A1E28),
        onSecondaryContainer = Color(0xFFEEF0F5),
        tertiary = Color(0xFF7A8296),
        onTertiary = Color(0xFF0B0D14),
        background = Color(0xFF0B0D14),
        onBackground = Color(0xFFEEF0F5),
        surface = Color(0xFF11141C),
        onSurface = Color(0xFFEEF0F5),
        surfaceVariant = Color(0xFF1A1E28),
        onSurfaceVariant = Color(0xFFA3A9B8),
        surfaceTint = Color(0xFF7FC4EE),
        inverseSurface = Color(0xFFEEF0F5),
        inverseOnSurface = Color(0xFF11141C),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        outline = Color(0xFF2D3543),
        outlineVariant = Color(0xFF1F2530),
        scrim = Color.Black,
        surfaceBright = Color(0xFF232A30),
        surfaceDim = Color(0xFF0B0D14),
        surfaceContainerLowest = Color(0xFF07080D),
        surfaceContainerLow = Color(0xFF0E1118),
        surfaceContainer = Color(0xFF141821),
        surfaceContainerHigh = Color(0xFF1A1E28),
        surfaceContainerHighest = Color(0xFF232A30),
    )

/** Nested radii: controls 8, cards 16, panels 20. */
val AppShapes =
    Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(16.dp),
        extraLarge = RoundedCornerShape(20.dp),
    )

@Composable
fun TeleStashTheme(content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        shapes = AppShapes,
        typography = AppTypography,
        content = content,
    )
}
