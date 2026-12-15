package com.telestash.ui.albums

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.telestash.data.AlbumEntity
import com.telestash.ui.components.AppLoadingIndicator
import com.telestash.ui.components.IconTile
import com.telestash.ui.itemCount
import com.telestash.ui.theme.ArchiveMeta

@Composable
fun AlbumsScreen(
    albums: List<AlbumEntity>,
    counts: Map<Long, Int>,
    countsLoaded: Boolean,
    isLoading: Boolean,
    padding: PaddingValues,
    topBarScroll: TopAppBarScrollBehavior,
    onOpen: (Long) -> Unit,
    onNewAlbum: () -> Unit,
) {
    if (albums.isEmpty()) {
        if (isLoading) {
            LoadingAlbums(padding)
        } else {
            EmptyAlbums(padding, onNewAlbum)
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier =
            Modifier
                .fillMaxSize()
                .padding(padding)
                .nestedScroll(topBarScroll.nestedScrollConnection),
    ) {
        items(albums, key = { it.topicId }) { album ->
            AlbumCard(
                album = album,
                count = if (countsLoaded) counts[album.topicId] ?: 0 else null,
                onClick = { onOpen(album.topicId) },
            )
        }
    }
}

private data class AlbumPalette(
    val cover: Color,
    val card: Color,
    val ink: Color,
    val accent: Color,
)

@Composable
private fun albumPalette(topicId: Long): AlbumPalette {
    val scheme = MaterialTheme.colorScheme
    val index = ((topicId % PALETTE_SIZE) + PALETTE_SIZE) % PALETTE_SIZE
    val cover =
        when (index) {
            0L -> scheme.primaryContainer
            1L -> scheme.secondaryContainer
            2L -> scheme.tertiaryContainer
            else -> scheme.surfaceContainerHigh
        }
    return AlbumPalette(
        cover = cover,
        card = scheme.surfaceContainerLow,
        ink = scheme.onSurface,
        accent = scheme.primary,
    )
}

@Composable
private fun AlbumCard(
    album: AlbumEntity,
    count: Int?,
    onClick: () -> Unit,
) {
    val palette = albumPalette(album.topicId)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            AlbumCover(
                palette = palette,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                        .aspectRatio(1.32f)
                        .clip(RoundedCornerShape(14.dp)),
            )
            Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 14.dp)) {
                Text(
                    album.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    count?.let(::itemCount) ?: "…",
                    style = ArchiveMeta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Abstract archive cover: two stacked cards and the safelight dot, tinted per album. */
@Composable
private fun AlbumCover(
    palette: AlbumPalette,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(palette.cover)
        drawRoundRect(
            color = palette.ink.copy(alpha = 0.14f),
            topLeft = Offset(w * 0.24f, h * 0.14f),
            size = Size(w * 0.52f, h * 0.48f),
            cornerRadius = CornerRadius(w * 0.05f),
            style = Stroke(width = 2.dp.toPx()),
        )
        val cardLeft = w * 0.18f
        val cardTop = h * 0.28f
        val cardWidth = w * 0.56f
        val cardHeight = h * 0.54f
        drawRoundRect(
            color = palette.card,
            topLeft = Offset(cardLeft, cardTop),
            size = Size(cardWidth, cardHeight),
            cornerRadius = CornerRadius(w * 0.05f),
        )
        drawRoundRect(
            color = palette.ink.copy(alpha = 0.18f),
            topLeft = Offset(cardLeft, cardTop),
            size = Size(cardWidth, cardHeight),
            cornerRadius = CornerRadius(w * 0.05f),
            style = Stroke(width = 1.5.dp.toPx()),
        )
        drawCircle(
            color = palette.accent,
            radius = w * 0.032f,
            center = Offset(cardLeft + cardWidth * 0.28f, cardTop + cardHeight * 0.30f),
        )
        val horizon =
            Path().apply {
                moveTo(cardLeft + cardWidth * 0.14f, cardTop + cardHeight * 0.76f)
                lineTo(cardLeft + cardWidth * 0.38f, cardTop + cardHeight * 0.44f)
                lineTo(cardLeft + cardWidth * 0.55f, cardTop + cardHeight * 0.62f)
                lineTo(cardLeft + cardWidth * 0.67f, cardTop + cardHeight * 0.54f)
                lineTo(cardLeft + cardWidth * 0.86f, cardTop + cardHeight * 0.70f)
            }
        drawPath(
            path = horizon,
            color = palette.ink.copy(alpha = 0.82f),
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
private fun LoadingAlbums(padding: PaddingValues) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(padding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AppLoadingIndicator(size = 32.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            "Loading albums",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EmptyAlbums(
    padding: PaddingValues,
    onNewAlbum: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        IconTile(
            modifier = Modifier.size(88.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Icon(
                Icons.Filled.PhotoAlbum,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            "No albums yet",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Group related photos and videos together in Saved Messages.",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onNewAlbum,
            shape = MaterialTheme.shapes.medium,
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
        ) { Text("Create album") }
    }
}

private const val PALETTE_SIZE = 4L
