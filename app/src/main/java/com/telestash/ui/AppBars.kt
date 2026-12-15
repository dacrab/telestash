package com.telestash.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.telestash.AppTab
import com.telestash.GalleryUi

/** Floating neutral navigation dock with one accent-tinted active item. */
@Composable
fun BottomNav(
    selected: AppTab,
    onSelect: (AppTab) -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(6.dp)
                        .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                NavItem(AppTab.PHOTOS, "Library", Icons.Filled.PhotoLibrary, selected, onSelect)
                NavItem(AppTab.ALBUMS, "Albums", Icons.Filled.PhotoAlbum, selected, onSelect)
                NavItem(AppTab.SETTINGS, "Settings", Icons.Filled.Settings, selected, onSelect)
            }
        }
    }
}

@Composable
private fun RowScope.NavItem(
    tab: AppTab,
    label: String,
    icon: ImageVector,
    selected: AppTab,
    onSelect: (AppTab) -> Unit,
) {
    val isSelected = selected == tab
    val contentColor =
        if (isSelected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color =
            if (isSelected) {
                MaterialTheme.colorScheme.surfaceContainerHighest
            } else {
                Color.Transparent
            },
        contentColor = contentColor,
        modifier =
            Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .selectable(
                    selected = isSelected,
                    onClick = { onSelect(tab) },
                    role = Role.Tab,
                ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else contentColor,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBars(
    selectedTab: AppTab,
    gallery: GalleryUi,
    albumName: String?,
    inAlbum: Boolean,
    onCancelSelection: () -> Unit,
    onSelectAll: () -> Unit,
    onBack: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val barColors =
        TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background,
        )
    when {
        gallery.selected != null ->
            SelectionTopBar(
                count = gallery.selected.size,
                onCancel = onCancelSelection,
                onSelectAll = onSelectAll,
            )

        selectedTab == AppTab.SETTINGS ->
            TopAppBar(
                title = {
                    Text("Settings", Modifier.semantics { heading() })
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to library")
                    }
                },
                colors = barColors,
            )

        inAlbum ->
            MediumFlexibleTopAppBar(
                title = {
                    Text(albumName ?: "Album", Modifier.semantics { heading() })
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to albums")
                    }
                },
                colors = barColors,
                scrollBehavior = scrollBehavior,
            )

        selectedTab == AppTab.ALBUMS ->
            LargeFlexibleTopAppBar(
                title = {
                    Text("Albums", Modifier.semantics { heading() })
                },
                subtitle = { Text(albumSubtitle(gallery)) },
                colors = barColors,
                scrollBehavior = scrollBehavior,
            )

        else ->
            LargeFlexibleTopAppBar(
                title = {
                    Text("Library", Modifier.semantics { heading() })
                },
                subtitle = { Text(librarySubtitle(gallery)) },
                colors = barColors,
                scrollBehavior = scrollBehavior,
            )
    }
}

private fun librarySubtitle(gallery: GalleryUi): String =
    when {
        gallery.syncing -> "Syncing Saved Messages"
        gallery.syncError -> "Offline · showing saved items"
        else -> "Your private Telegram archive"
    }

private fun albumSubtitle(gallery: GalleryUi): String {
    val count = gallery.albums.size
    return if (count == 0) "No albums yet" else counted(count, "album", "albums")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionTopBar(
    count: Int,
    onCancel: () -> Unit,
    onSelectAll: () -> Unit,
) {
    TopAppBar(
        title = {
            Text(
                "$count selected",
                modifier = Modifier.semantics { heading() },
            )
        },
        navigationIcon = {
            IconButton(onClick = onCancel) { Icon(Icons.Filled.Close, contentDescription = "Cancel selection") }
        },
        actions = {
            IconButton(onClick = onSelectAll) {
                Icon(Icons.Filled.SelectAll, contentDescription = "Select all loaded")
            }
        },
        colors =
            TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                scrolledContainerColor = MaterialTheme.colorScheme.background,
            ),
    )
}

@Composable
fun SelectionToolbar(
    count: Int,
    onAddToAlbum: () -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    itemCount(count),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp).weight(1f),
                )
                IconButton(onClick = onAddToAlbum) {
                    Icon(Icons.Filled.PhotoAlbum, contentDescription = "Move to album")
                }
                IconButton(onClick = onDownload) {
                    Icon(Icons.Filled.Download, contentDescription = "Save to device")
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
