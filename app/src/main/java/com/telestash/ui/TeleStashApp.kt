package com.telestash.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.telestash.AppViewModel
import com.telestash.AuthUi
import com.telestash.GalleryUi
import com.telestash.data.TopicStats
import com.telestash.model.StashItem
import com.telestash.ui.albums.AlbumsScreen
import com.telestash.ui.auth.AuthScreen
import com.telestash.ui.components.BrandHeader
import com.telestash.ui.gallery.GalleryScreen
import com.telestash.ui.gallery.TimelineRow
import com.telestash.ui.gallery.snapshotPhotos
import com.telestash.ui.settings.SettingsScreen

/**
 * App shell: top bars, bottom navigation, the content FAB, and the overlays.
 * Collects the shared state once and hands it to the pieces that need it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeleStashApp(
    vm: AppViewModel,
    authState: State<AuthUi>,
) {
    val gallery by vm.gallery.collectAsStateWithLifecycle()
    val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
    val albumCounts by vm.albumCounts.collectAsStateWithLifecycle(initialValue = null)
    val photos = vm.galleryPaging.collectAsLazyPagingItems()
    val snackbar = remember { SnackbarHostState() }
    val dialogs = rememberDialogState()
    val auth = authState.value
    val isReady = auth is AuthUi.Ready
    val selecting = gallery.selected != null
    val openTopicId = gallery.openTopicId
    val inAlbum = selectedTab == AppViewModel.TAB_ALBUMS && openTopicId != 0L

    LaunchedEffect(vm) { vm.toasts.collect { snackbar.showSnackbar(it) } }

    val chrome = appChrome(isReady, selecting, selectedTab, inAlbum)
    // One shared scroll behavior keeps the flexible headers collapsing with the
    // grid; reset it whenever the destination changes so each screen starts tall.
    val topBarState = rememberTopAppBarState()
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(state = topBarState)
    LaunchedEffect(selectedTab, inAlbum) {
        topBarState.heightOffset = 0f
        topBarState.contentOffset = 0f
    }

    // System back unwinds one layer at a time before leaving the app.
    BackHandler(enabled = chrome.handleBack) {
        when {
            selecting -> vm.exitSelectionMode()
            inAlbum -> vm.closeTopic()
            else -> vm.selectTab(AppViewModel.TAB_PHOTOS)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            if (isReady) {
                TopBars(
                    selectedTab = selectedTab,
                    gallery = gallery,
                    albumName = gallery.albums.find { it.topicId == openTopicId }?.name,
                    inAlbum = inAlbum,
                    actions = topBarActions(vm, photos, selectedTab),
                    scrollBehavior = topBarScroll,
                )
            }
        },
        bottomBar = {
            when {
                selecting ->
                    SelectionToolbar(
                        count = gallery.selected?.size ?: 0,
                        onAddToAlbum = { dialogs.showAddToAlbum = true },
                        onDownload = { vm.downloadSelected() },
                        onDelete = {
                            dialogs.pendingDelete = DialogState.DeleteSelection(gallery.selected?.size ?: 0)
                        },
                    )

                chrome.showNav -> BottomNav(selected = selectedTab, onSelect = vm::selectTab)
            }
        },
        floatingActionButton = {
            if (chrome.showFab) {
                AppFab(
                    vm = vm,
                    selectedTab = selectedTab,
                    inAlbum = inAlbum,
                    openTopicId = openTopicId,
                    onNewAlbum = { dialogs.showNewAlbum = true },
                )
            }
        },
        content = { padding ->
            if (isReady) {
                TabContent(
                    vm = vm,
                    gallery = gallery,
                    photos = photos,
                    selectedTab = selectedTab,
                    openTopicId = openTopicId,
                    albumCounts = albumCounts,
                    padding = padding,
                    topBarScroll = topBarScroll,
                    onOpenViewer = { dialogs.viewer = it },
                    onNewAlbum = { dialogs.showNewAlbum = true },
                    onLogout = { dialogs.confirmLogout = true },
                )
            } else {
                AuthGate(vm, auth, padding)
            }
        },
    )

    DialogHost(
        dialogs = dialogs,
        vm = vm,
        photos = photos,
        selectionActive = selecting,
        selectedCount = gallery.selected?.size ?: 0,
        openTopicId = openTopicId,
        albums = gallery.albums,
    )
}

/** The screen shown while not signed in yet. */
@Composable
private fun AuthGate(
    vm: AppViewModel,
    content: AuthUi,
    padding: PaddingValues,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(padding),
        contentAlignment = Alignment.Center,
    ) {
        when (content) {
            AuthUi.NeedCredentials -> OnboardingScreen(vm)
            AuthUi.Loading -> BrandedLoading()
            else -> AuthScreen(vm, content)
        }
    }
}

/** Content of the tab the user selected. */
@Composable
private fun TabContent(
    vm: AppViewModel,
    gallery: GalleryUi,
    photos: LazyPagingItems<TimelineRow>,
    selectedTab: Int,
    openTopicId: Long,
    albumCounts: List<TopicStats>?,
    padding: PaddingValues,
    topBarScroll: TopAppBarScrollBehavior,
    onOpenViewer: (StashItem) -> Unit,
    onNewAlbum: () -> Unit,
    onLogout: () -> Unit,
) {
    when (selectedTab) {
        AppViewModel.TAB_SETTINGS ->
            SettingsScreen(vm = vm, padding = padding, onLogout = onLogout)

        AppViewModel.TAB_ALBUMS ->
            // An open album shows the same timeline, scoped to its topic id.
            if (openTopicId != 0L) {
                GalleryScreen(
                    vm = vm,
                    gallery = gallery,
                    photos = photos,
                    selectedTab = selectedTab,
                    openTopicId = openTopicId,
                    padding = padding,
                    topBarScroll = topBarScroll,
                    onItemClick = onOpenViewer,
                )
            } else {
                AlbumsScreen(
                    albums = gallery.albums,
                    counts = remember(albumCounts) { albumCounts.orEmpty().associate { it.topicId to it.count } },
                    countsLoaded = albumCounts != null,
                    isLoading = gallery.syncing,
                    padding = padding,
                    topBarScroll = topBarScroll,
                    onOpen = vm::openTopic,
                    onNewAlbum = onNewAlbum,
                )
            }

        else ->
            GalleryScreen(
                vm = vm,
                gallery = gallery,
                photos = photos,
                selectedTab = selectedTab,
                openTopicId = 0L,
                padding = padding,
                topBarScroll = topBarScroll,
                onItemClick = onOpenViewer,
            )
    }
}

/** The context-aware FAB that swaps by tab. */
@Composable
private fun AppFab(
    vm: AppViewModel,
    selectedTab: Int,
    inAlbum: Boolean,
    openTopicId: Long,
    onNewAlbum: () -> Unit,
) {
    when {
        selectedTab == AppViewModel.TAB_ALBUMS && inAlbum ->
            UploadFab(vm, inAlbum = true, openTopicId = openTopicId)

        selectedTab == AppViewModel.TAB_ALBUMS ->
            NewAlbumFab(onClick = onNewAlbum)

        else -> UploadFab(vm, inAlbum = false, openTopicId = 0L)
    }
}

@Composable
private fun BrandedLoading() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        BrandHeader()
        Spacer(Modifier.height(20.dp))
        LinearProgressIndicator(modifier = Modifier.width(160.dp))
        Spacer(Modifier.height(12.dp))
        Text("Loading library", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun NewAlbumFab(onClick: () -> Unit) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
        text = { Text("New album") },
    )
}

@Composable
private fun UploadFab(
    vm: AppViewModel,
    inAlbum: Boolean,
    openTopicId: Long,
) {
    val picker =
        rememberLauncherForActivityResult(
            ActivityResultContracts.PickMultipleVisualMedia(AppViewModel.PICK_LIMIT),
        ) { uris ->
            if (uris.isNotEmpty()) vm.upload(uris, openTopicId)
        }
    ExtendedFloatingActionButton(
        onClick = {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
        },
        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
        text = { Text(if (inAlbum) "Add from device" else "Add media") },
    )
}

/** Which chrome is visible in the current navigation state. */
private data class AppChrome(
    val showNav: Boolean,
    val showFab: Boolean,
    val handleBack: Boolean,
)

private fun appChrome(
    isReady: Boolean,
    selecting: Boolean,
    selectedTab: Int,
    inAlbum: Boolean,
): AppChrome {
    val onSettings = selectedTab == AppViewModel.TAB_SETTINGS
    return AppChrome(
        showNav = isReady && !selecting,
        showFab = isReady && !selecting && !onSettings,
        handleBack = isReady && (selecting || inAlbum || onSettings),
    )
}

@Composable
private fun topBarActions(
    vm: AppViewModel,
    photos: LazyPagingItems<TimelineRow>,
    selectedTab: Int,
) = TopBarActions(
    onCancelSelection = vm::exitSelectionMode,
    onSelectAll = { vm.selectAll(snapshotPhotos(photos)) },
    onBack = {
        if (selectedTab == AppViewModel.TAB_SETTINGS) {
            vm.selectTab(AppViewModel.TAB_PHOTOS)
        } else {
            vm.closeTopic()
        }
    },
)
