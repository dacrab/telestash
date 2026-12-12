package com.telestash.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun AppLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp,
) {
    CircularProgressIndicator(
        modifier = modifier.size(size),
        strokeWidth = 2.dp,
    )
}

@Composable
fun IconTile(
    modifier: Modifier = Modifier,
    color: Color,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.background(color, MaterialTheme.shapes.large),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** Full-width button that swaps its label for a spinner while [busy]. */
@Composable
fun BusyButton(
    onClick: () -> Unit,
    enabled: Boolean,
    busy: Boolean,
    busyText: String,
    idleText: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
    ) {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = LocalContentColor.current,
                strokeWidth = 2.dp,
            )
            Spacer(Modifier.width(8.dp))
            Text(busyText)
        } else {
            Text(idleText)
        }
    }
}
