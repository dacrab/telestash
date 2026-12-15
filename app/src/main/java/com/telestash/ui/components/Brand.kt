package com.telestash.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Archive mark: two stacked photo cards with an ember safelight dot. Drawn in
 * code so it keeps the same geometry as the adaptive launcher icon.
 */
@Composable
fun BrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    ink: Color = MaterialTheme.colorScheme.onSurface,
    paper: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    accent: Color = MaterialTheme.colorScheme.primary,
) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val hairline = (w * 0.07f).coerceAtLeast(1.dp.toPx())

        drawRoundRect(
            color = ink.copy(alpha = 0.32f),
            topLeft = Offset(w * 0.32f, h * 0.13f),
            size = Size(w * 0.39f, h * 0.46f),
            cornerRadius = CornerRadius(w * 0.10f),
            style = Stroke(width = hairline),
        )
        drawRoundRect(
            color = paper,
            topLeft = Offset(w * 0.17f, h * 0.30f),
            size = Size(w * 0.50f, h * 0.57f),
            cornerRadius = CornerRadius(w * 0.12f),
        )
        drawRoundRect(
            color = ink,
            topLeft = Offset(w * 0.17f, h * 0.30f),
            size = Size(w * 0.50f, h * 0.57f),
            cornerRadius = CornerRadius(w * 0.12f),
            style = Stroke(width = hairline * 1.15f),
        )
        drawCircle(
            color = accent,
            radius = w * 0.045f,
            center = Offset(w * 0.32f, h * 0.45f),
        )
        val horizon =
            Path().apply {
                moveTo(w * 0.25f, h * 0.73f)
                lineTo(w * 0.36f, h * 0.55f)
                lineTo(w * 0.45f, h * 0.64f)
                lineTo(w * 0.52f, h * 0.58f)
                lineTo(w * 0.60f, h * 0.68f)
            }
        drawPath(
            path = horizon,
            color = ink,
            style = Stroke(width = hairline, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/** Wordmark used by onboarding, auth and the loading state. */
@Composable
fun BrandHeader(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BrandMark()
        Text(
            text = "TeleStash",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.3).sp,
        )
    }
}
