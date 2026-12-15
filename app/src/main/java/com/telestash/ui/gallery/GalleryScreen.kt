@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.telestash.ui.gallery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.telestash.AppTab
import com.telestash.AppViewModel
import com.telestash.GalleryUi
import com.telestash.MediaFilter
import com.telestash.backup.BackupGate
import com.telestash.backup.UploadProgress
import com.telestash.model.StashItem
import com.telestash.ui.components.AppLoadingIndicator
import com.telestash.ui.components.IconTile
import com.telestash.ui.itemCount
import com.telestash.ui.theme.ArchiveMeta
import com.telestash.util.Format

/** Placeholder cells shown during the very first cloud sync. */
private const val SKELETON_CELLS = 24

/** How close to the loaded end the grid gets before paging in more. */
private const val SCROLL_PRELOAD_THRESHOLD = 12

private val CellShape = RoundedCornerShape(12.dp)
private val CardShape = RoundedCornerShape(18.dp)
private val ControlShape = RoundedCornerShape(10.dp)

/** The photo/video grid: filter tabs, month-separated rows, selection and the backup banner. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GalleryScreen(
    vm: AppViewModel,
    gallery: GalleryUi,
    photos: LazyPagingItems<TimelineRow>,
    selectedTab: AppTab,
    openTopicId: Long,
    padding: PaddingValues,
    topBarScroll: TopAppBarScrollBehavior,
    onItemClick: (StashItem) -> Unit,
) {
    val gridState = rememberLazyGridState()
    val selecting = gallery.selected != null
    // Collected here, not in the shell, so upload ticks don't recompose the whole app.
    val uploadProgress by vm.uploadProgress.collectAsStateWithLifecycle()
    val mediaFilter by vm.mediaFilter.collectAsStateWithLifecycle()
    val inAlbum = selectedTab == AppTab.ALBUMS && openTopicId != 0L
    // The filter only makes sense for the main library, so it resets on navigation.
    LaunchedEffect(selectedTab, openTopicId) {
        if (selectedTab != AppTab.PHOTOS || openTopicId != 0L) {
            vm.setMediaFilter(MediaFilter.ALL)
        }
    }

    if (gallery.hasMore) {
        EndlessScrollTrigger(gridState, photos.itemCount) { vm.loadMore() }
    }

    // Nothing to show yet: either a first-load skeleton, or an explanation.
    if (photos.itemCount == 0) {
        if (gallery.syncing || gallery.loadingMore) {
            LoadingGrid(vm, mediaFilter, padding, uploadProgress)
        } else {
            GalleryStatePanel(
                vm = vm,
                padding = padding,
                isError = gallery.syncError,
                inAlbum = inAlbum,
                mediaFilter = mediaFilter,
                uploadProgress = uploadProgress,
                onRetry = vm::refresh,
                onOpenSettings = { vm.selectTab(AppTab.SETTINGS) },
            )
        }
        return
    }

    GalleryBody(
        vm = vm,
        gallery = gallery,
        photos = photos,
        uploadProgress = uploadProgress,
        mediaFilter = mediaFilter,
        selectedTab = selectedTab,
        inAlbum = inAlbum,
        gridState = gridState,
        selecting = selecting,
        padding = padding,
        topBarScroll = topBarScroll,
        onItemClick = onItemClick,
    )
}

/** Skeleton placeholders behind the filter chips, during the first cloud sync. */
@Composable
private fun LoadingGrid(
    vm: AppViewModel,
    mediaFilter: MediaFilter,
    padding: PaddingValues,
    uploadProgress: UploadProgress?,
) = Column(
    Modifier
        .fillMaxSize()
        .padding(padding),
) {
    MediaFilterRow(mediaFilter, vm::setMediaFilter)
    UploadProgressRow(uploadProgress)
    SkeletonGrid(PaddingValues(0.dp), Modifier.weight(1f))
}

@Composable
private fun GalleryBody(
    vm: AppViewModel,
    gallery: GalleryUi,
    photos: LazyPagingItems<TimelineRow>,
    uploadProgress: UploadProgress?,
    mediaFilter: MediaFilter,
    selectedTab: AppTab,
    inAlbum: Boolean,
    gridState: LazyGridState,
    selecting: Boolean,
    padding: PaddingValues,
    topBarScroll: TopAppBarScrollBehavior,
    onItemClick: (StashItem) -> Unit,
) {
    val inPhotos = selectedTab == AppTab.PHOTOS && !inAlbum

    PullToRefreshBox(
        isRefreshing = gallery.syncing,
        onRefresh = vm::refresh,
        modifier =
            Modifier
                .fillMaxSize()
                .padding(padding),
    ) {
        Column(Modifier.fillMaxSize()) {
            if (gallery.syncError && !gallery.syncing) {
                SyncErrorBanner(inAlbum = inAlbum, onRetry = vm::refresh)
            }
            if (inPhotos && !selecting) {
                BackupStatusBanner(vm, gallery, uploadProgress)
            } else if (inAlbum && !selecting) {
                UploadProgressRow(uploadProgress)
            }
            if (!selecting) MediaFilterRow(mediaFilter, vm::setMediaFilter)

            MediaGrid(
                photos = photos,
                loadingMore = gallery.loadingMore,
                hasMore = gallery.hasMore,
                gridState = gridState,
                selecting = selecting,
                selected = gallery.selected,
                topBarScroll = topBarScroll,
                onToggleSelect = vm::toggleSelect,
                onEnterSelection = vm::enterSelection,
                onItemClick = onItemClick,
            )
        }
    }
}

/**
 * One quiet backup status card above the timeline: active progress, a paused
 * notice, or the prompt to enable backup.
 */
@Composable
private fun BackupStatusBanner(
    vm: AppViewModel,
    gallery: GalleryUi,
    uploadProgress: UploadProgress?,
) {
    val context = LocalContext.current
    val autoBackup by vm.autoBackup.collectAsStateWithLifecycle(initialValue = false)
    val wifiOnly by vm.wifiOnly.collectAsStateWithLifecycle(initialValue = true)
    val chargingOnly by vm.chargingOnly.collectAsStateWithLifecycle(initialValue = false)
    val waitReason =
        remember(wifiOnly, chargingOnly) {
            BackupGate.waitReason(context, wifiOnly, chargingOnly)
        }
    val progress = uploadProgress
    if (progress != null) {
        UploadProgressRow(progress)
        return
    }

    val count = gallery.newMediaCount
    if (!autoBackup) {
        BackupNotice(
            icon = Icons.Filled.CloudUpload,
            title = "Backup is off",
            subtitle = "Keep new photos safe in your Telegram archive",
            action = "Set up",
            onAction = { vm.selectTab(AppTab.SETTINGS) },
        )
        return
    }
    if (count == 0) return

    if (waitReason != null) {
        BackupNotice(
            icon = Icons.Filled.CloudOff,
            title = "Backup paused",
            subtitle = "$waitReason · ${itemCount(count)} waiting",
        )
    } else {
        BackupNotice(
            icon = Icons.Filled.CloudUpload,
            title = "${itemCount(count)} waiting to back up",
            subtitle = "The next scheduled backup will handle them",
        )
    }
}

@Composable
private fun BackupNotice(
    icon: ImageVector,
    title: String,
    subtitle: String,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh, ControlShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (action != null) {
                TextButton(
                    onClick = onAction,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) { Text(action, style = MaterialTheme.typography.labelLarge) }
            }
        }
    }
}

/** Slim upload card with an ember progress fill. */
@Composable
private fun UploadProgressRow(progress: UploadProgress?) {
    if (progress == null) return
    val done = progress.safeDone
    val total = progress.safeTotal
    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = "Uploading $done of $total"
                    liveRegion = LiveRegionMode.Polite
                },
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Uploading $done of $total",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    progress.percentLabel,
                    style = ArchiveMeta,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress.fraction },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
        }
    }
}

@Composable
private fun PlaceholderCell() {
    Box(
        Modifier
            .fillMaxSize()
            .aspectRatio(1f)
            .clip(CellShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    )
}

@Composable
private fun SkeletonGrid(
    padding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 112.dp),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier =
            modifier
                .padding(padding)
                .semantics {
                    contentDescription = "Loading library"
                    liveRegion = LiveRegionMode.Polite
                },
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape),
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .width(132.dp)
                        .height(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                )
            }
        }
        items(SKELETON_CELLS) { PlaceholderCell() }
    }
}

@Composable
private fun GalleryStatePanel(
    vm: AppViewModel,
    padding: PaddingValues,
    isError: Boolean,
    inAlbum: Boolean,
    mediaFilter: MediaFilter,
    uploadProgress: UploadProgress?,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val (title, message) = galleryStateCopy(isError, inAlbum, mediaFilter)
    val icon = if (isError) Icons.Filled.CloudOff else Icons.Filled.PhotoLibrary
    val iconContainer =
        if (isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    val iconTint =
        if (isError) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }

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
        UploadProgressRow(uploadProgress)
        if (!inAlbum) {
            MediaFilterRow(mediaFilter, vm::setMediaFilter)
        }
        Spacer(Modifier.height(28.dp))
        IconTile(
            modifier = Modifier.size(88.dp),
            color = iconContainer,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier =
                Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
        )
        Spacer(Modifier.height(8.dp))
        Text(
            message,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(max = 320.dp),
        )
        Spacer(Modifier.height(24.dp))
        FilledTonalButton(
            onClick = onRetry,
            shape = MaterialTheme.shapes.medium,
            colors =
                ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
        ) { Text(if (isError) "Retry" else "Refresh") }
        if (!isError && !inAlbum && mediaFilter == MediaFilter.ALL) {
            TextButton(onClick = onOpenSettings) { Text("Set up backup") }
        }
    }
}

private fun galleryStateCopy(
    isError: Boolean,
    inAlbum: Boolean,
    mediaFilter: MediaFilter,
): Pair<String, String> =
    when {
        isError && inAlbum -> "Couldn't load this album" to "Check your connection and try again."
        isError -> "Couldn't load your library" to "Check your connection and try again."
        inAlbum ->
            when (mediaFilter) {
                MediaFilter.PHOTOS ->
                    "No photos in this album" to "Try another filter or move items into this album."
                MediaFilter.VIDEOS ->
                    "No videos in this album" to "Try another filter or move items into this album."
                MediaFilter.ALL -> "This album is empty" to "Move photos and videos here from your library."
            }
        else ->
            when (mediaFilter) {
                MediaFilter.PHOTOS ->
                    "No photos found" to "Try another filter or pull down to refresh."
                MediaFilter.VIDEOS ->
                    "No videos found" to "Try another filter or pull down to refresh."
                MediaFilter.ALL ->
                    "Your media lives here" to
                        "Back up your camera roll or pull down to refresh."
            }
    }

@Composable
private fun SyncErrorBanner(
    inAlbum: Boolean,
    onRetry: () -> Unit,
) {
    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Icon(
                Icons.Filled.CloudOff,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                if (inAlbum) {
                    "Showing saved items. Couldn't refresh this album."
                } else {
                    "Showing saved items. Couldn't refresh your library."
                },
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRetry) { Text("Retry") }
        }
    }
}

/** All / Photos / Videos filter: a quiet inset control with an ember active dot. */
@Composable
private fun MediaFilterRow(
    filter: MediaFilter,
    onSelect: (MediaFilter) -> Unit,
) {
    val options =
        listOf(
            MediaFilter.ALL to "All",
            MediaFilter.PHOTOS to "Photos",
            MediaFilter.VIDEOS to "Videos",
        )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Row(
            modifier =
                Modifier
                    .padding(4.dp)
                    .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { (value, label) ->
                val selected = filter == value
                Surface(
                    shape = ControlShape,
                    color =
                        if (selected) {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        } else {
                            Color.Transparent
                        },
                    contentColor =
                        if (selected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .selectable(
                                selected = selected,
                                onClick = { onSelect(value) },
                                role = Role.RadioButton,
                            ),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        if (selected) {
                            Box(
                                Modifier
                                    .size(6.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            label,
                            style =
                                if (selected) {
                                    MaterialTheme.typography.labelLarge
                                } else {
                                    MaterialTheme.typography.labelMedium
                                },
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaGrid(
    photos: LazyPagingItems<TimelineRow>,
    loadingMore: Boolean,
    hasMore: Boolean,
    gridState: LazyGridState,
    selecting: Boolean,
    selected: Set<Long>?,
    topBarScroll: TopAppBarScrollBehavior,
    onToggleSelect: (Long) -> Unit,
    onEnterSelection: (Long) -> Unit,
    onItemClick: (StashItem) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 112.dp),
            state = gridState,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            // Bottom room so the last row clears the FAB and floating nav.
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 120.dp),
            modifier =
                Modifier
                    .fillMaxSize()
                    .nestedScroll(topBarScroll.nestedScrollConnection),
        ) {
            items(
                count = photos.itemCount,
                key =
                    photos.itemKey { row ->
                        when (row) {
                            is TimelineRow.Month -> "header_${row.date}"
                            is TimelineRow.Photo -> "photo_${row.item.messageId}"
                        }
                    },
                span = { index ->
                    if (photos.peek(index) is TimelineRow.Month) {
                        GridItemSpan(maxLineSpan)
                    } else {
                        GridItemSpan(1)
                    }
                },
            ) { index ->
                when (val row = photos[index]) {
                    is TimelineRow.Month -> MonthHeader(row.date)
                    is TimelineRow.Photo -> {
                        val item = row.item
                        val isSelected = selected?.contains(item.messageId) == true
                        GalleryCell(
                            item = item,
                            selected = isSelected,
                            selectionMode = selecting,
                            onClick = {
                                if (selecting) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleSelect(item.messageId)
                                } else {
                                    onItemClick(item)
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onEnterSelection(item.messageId)
                            },
                        )
                    }
                    null -> PlaceholderCell()
                }
            }
            if (loadingMore) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        contentAlignment = Alignment.Center,
                    ) { AppLoadingIndicator(size = 28.dp) }
                }
            } else if (photos.itemCount > 0 && !hasMore) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        "End of library",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** Month heading marked with the same ember safelight dot as the brand mark. */
@Composable
private fun MonthHeader(date: Int) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 4.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(6.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            Format.monthYear(date),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.width(12.dp))
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        )
    }
}

/** Fires [onLoadMore] when the grid nears its loaded end (endless scroll). */
@Composable
private fun EndlessScrollTrigger(
    gridState: LazyGridState,
    itemCount: Int,
    onLoadMore: () -> Unit,
) {
    LaunchedEffect(gridState, itemCount) {
        // Emit a changing value (last visible index), not a boolean: while the
        // predicate sits at the same "near end = true" the flow must still fire
        // again after each page lands, or deep scrolling stalls forever.
        snapshotFlow {
            val info = gridState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            if (info.totalItemsCount > 0 && last >= info.totalItemsCount - SCROLL_PRELOAD_THRESHOLD) {
                last
            } else {
                -1
            }
        }.collect { last ->
            if (last >= 0) onLoadMore()
        }
    }
}

/** Currently loaded photos of the paged timeline (bounded, not the whole library). */
fun snapshotPhotos(photos: LazyPagingItems<TimelineRow>): List<StashItem> =
    photos.itemSnapshotList.items.mapNotNull { row ->
        when (row) {
            is TimelineRow.Photo -> row.item
            else -> null
        }
    }
