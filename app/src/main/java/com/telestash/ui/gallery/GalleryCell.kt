package com.telestash.ui.gallery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.telestash.model.StashItem
import com.telestash.util.Format

private val CellShape = RoundedCornerShape(8.dp)

/** One square timeline cell with quiet selection state. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GalleryCell(
    item: StashItem,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
) {
    // Built once per cell state instead of on every recomposition (date formatting allocates).
    val description =
        remember(item, selected) {
            buildString {
                append(if (item.isVideo) "Video" else "Photo")
                append(", ")
                append(Format.date(item.date))
                append(", ")
                append(item.fileName)
                if (selected) append(", selected")
            }
        }
    Box(
        Modifier
            .fillMaxSize()
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(CellShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                role = if (selectionMode) Role.Checkbox else null,
            ).background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent)
            .border(if (selected) 2.dp else 0.dp, MaterialTheme.colorScheme.primary, CellShape)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                this.selected = selected
                customActions =
                    if (selectionMode) {
                        listOf(
                            CustomAccessibilityAction(if (selected) "Deselect" else "Select") {
                                onClick()
                                true
                            },
                        )
                    } else {
                        emptyList()
                    }
            },
    ) {
        StashImage(
            item,
            thumbOnly = true,
            allowRetry = false,
            contentDescription = null,
        )
        if (item.isVideo) {
            Badge(
                icon = Icons.Filled.PlayArrow,
                description = null,
                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
            )
        }
        if (item.deviceUri != null) {
            Badge(
                icon = Icons.Filled.CloudDone,
                description = null,
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
            )
        }
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(24.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

/** Small translucent circular glyph used for video and backup markers. */
@Composable
private fun Badge(
    icon: ImageVector,
    description: String?,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.55f),
        contentColor = Color.White,
        modifier = modifier.size(24.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, modifier = Modifier.size(16.dp))
        }
    }
}
