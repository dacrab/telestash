package com.telestash.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.telestash.R

private val Manrope =
    FontFamily(
        Font(R.font.manrope_regular, FontWeight.Normal),
        Font(R.font.manrope_medium, FontWeight.Medium),
        Font(R.font.manrope_semibold, FontWeight.SemiBold),
    )

private fun style(
    size: Int,
    lineHeight: Int,
    weight: FontWeight = FontWeight.Normal,
    letterSpacing: Float = 0f,
): TextStyle =
    TextStyle(
        fontFamily = Manrope,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        letterSpacing = letterSpacing.sp,
    )

internal val AppTypography =
    Typography(
        displayLarge = style(52, 56, FontWeight.Medium, -0.5f),
        displayMedium = style(44, 48, FontWeight.Medium, -0.4f),
        displaySmall = style(36, 42, FontWeight.Medium, -0.3f),
        headlineLarge = style(32, 38, FontWeight.Medium, -0.25f),
        headlineMedium = style(28, 34, FontWeight.Medium, -0.2f),
        headlineSmall = style(24, 30, FontWeight.Medium, -0.1f),
        titleLarge = style(18, 24, FontWeight.SemiBold, -0.1f),
        titleMedium = style(15, 20, FontWeight.SemiBold),
        titleSmall = style(13, 18, FontWeight.Medium),
        bodyLarge = style(15, 22),
        bodyMedium = style(14, 20),
        bodySmall = style(12, 17),
        labelLarge = style(13, 18, FontWeight.SemiBold),
        labelMedium = style(12, 16, FontWeight.Medium),
        labelSmall = style(11, 15, FontWeight.Medium),
    )

/** Quiet tabular metadata for counts, dates and message references. */
val ArchiveMeta =
    TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum",
    )
