package com.telestash.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.telestash.AppViewModel
import com.telestash.backup.BackupGate
import com.telestash.backup.UploadProgress
import com.telestash.device.DeviceFolder
import com.telestash.device.DeviceMedia
import com.telestash.gallery.GalleryHealth
import com.telestash.ui.components.AppLoadingIndicator
import com.telestash.ui.counted
import com.telestash.ui.itemCount
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    vm: AppViewModel,
    padding: PaddingValues,
    onLogout: () -> Unit,
) {
    val autoBackup by vm.autoBackup.collectAsStateWithLifecycle(initialValue = false)
    val wifiOnly by vm.wifiOnly.collectAsStateWithLifecycle(initialValue = true)
    val chargingOnly by vm.chargingOnly.collectAsStateWithLifecycle(initialValue = false)
    val dedupe by vm.dedupeEnabled.collectAsStateWithLifecycle(initialValue = true)
    val remoteDedupe by vm.remoteDedupeEnabled.collectAsStateWithLifecycle(initialValue = false)
    val instant by vm.instantUpload.collectAsStateWithLifecycle(initialValue = false)
    val savedFolders by vm.backupFolders.collectAsStateWithLifecycle(initialValue = emptySet())
    val gallery by vm.gallery.collectAsStateWithLifecycle()
    val uploadProgress by vm.uploadProgress.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val deviceFolders = remember { mutableStateListOf<DeviceFolder>() }
    var foldersLoading by remember { mutableStateOf(false) }
    var advancedOpen by remember { mutableStateOf(false) }
    val permissions = rememberGalleryPermissions()

    LaunchedEffect(permissions.hasMediaAccess) {
        if (!permissions.hasMediaAccess) return@LaunchedEffect
        foldersLoading = true
        try {
            val folders = withContext(Dispatchers.IO) { DeviceMedia.folders(context) }
            deviceFolders.clear()
            deviceFolders.addAll(folders)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            deviceFolders.clear()
        } finally {
            foldersLoading = false
        }
    }

    val waitReason =
        remember(wifiOnly, chargingOnly) {
            BackupGate.waitReason(context, wifiOnly, chargingOnly)
        }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(padding),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            modifier =
                Modifier
                    .fillMaxHeight()
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                BackupStatusCard(
                    autoBackup = autoBackup,
                    hasMediaPermission = permissions.hasMediaAccess,
                    hasPartialMediaPermission = permissions.isPartial,
                    uploadProgress = uploadProgress,
                    pendingCount = gallery.newMediaCount,
                    waitReason = waitReason,
                    onBackupNow = { vm.backupNow() },
                )
            }

            item { SectionHeader("Backup") }

            backupSection(
                vm = vm,
                autoBackup = autoBackup,
                wifiOnly = wifiOnly,
                chargingOnly = chargingOnly,
                instant = instant,
                notificationPermissionDenied = permissions.notificationsDenied,
                onRequestNotificationPermission = permissions::requestNotifications,
                onOpenAppSettings = permissions::openAppSettings,
            )

            foldersSection(
                vm = vm,
                autoBackup = autoBackup,
                hasMediaPermission = permissions.hasMediaAccess,
                hasPartialMediaPermission = permissions.isPartial,
                foldersLoading = foldersLoading,
                savedFolders = savedFolders,
                deviceFolders = deviceFolders,
                onRequestPermission = permissions::requestBackupAccess,
                onLaunchSettings = permissions::openAppSettings,
            )

            mediaSection(
                vm = vm,
                dedupe = dedupe,
                remoteDedupe = remoteDedupe,
                advancedOpen = advancedOpen,
                onToggleAdvanced = { advancedOpen = !advancedOpen },
            )
            accountSection(onLogout)
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

private fun LazyListScope.backupSection(
    vm: AppViewModel,
    autoBackup: Boolean,
    wifiOnly: Boolean,
    chargingOnly: Boolean,
    instant: Boolean,
    notificationPermissionDenied: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    item {
        SettingsRow(
            label = "Back up my device",
            description = "Uploads the photos and videos in the chosen folders, then keeps new ones coming.",
            checked = autoBackup,
            onCheckedChange = { on ->
                if (on) onRequestNotificationPermission()
                vm.setAutoBackup(on, wifiOnly, chargingOnly)
            },
        )
    }
    if (autoBackup) {
        item {
            NotificationPermissionCard(
                denied = notificationPermissionDenied,
                onRequestPermission = onRequestNotificationPermission,
                onOpenAppSettings = onOpenAppSettings,
            )
        }
    }
    item {
        SettingsRow(
            label = "Wi-Fi only",
            description = "Saves your mobile data by uploading over unmetered connections.",
            checked = wifiOnly,
            enabled = autoBackup,
            onCheckedChange = { on -> vm.setAutoBackup(autoBackup, on, chargingOnly) },
        )
    }
    item {
        SettingsRow(
            label = "Only while charging",
            description = "Backs up when plugged in — keeps the battery healthy on big uploads.",
            checked = chargingOnly,
            enabled = autoBackup,
            onCheckedChange = { on -> vm.setAutoBackup(autoBackup, wifiOnly, on) },
        )
    }
    item {
        SettingsRow(
            label = "Upload new media instantly",
            description = "Starts the moment a new photo or video is detected, instead of on the schedule.",
            checked = instant,
            enabled = autoBackup,
            onCheckedChange = { vs -> vm.setInstantUpload(vs) },
        )
    }
}

private fun LazyListScope.foldersSection(
    vm: AppViewModel,
    autoBackup: Boolean,
    hasMediaPermission: Boolean,
    hasPartialMediaPermission: Boolean,
    foldersLoading: Boolean,
    savedFolders: Set<String>,
    deviceFolders: List<DeviceFolder>,
    onRequestPermission: () -> Unit,
    onLaunchSettings: () -> Unit,
) {
    val allFolders = deviceFolders.mapTo(mutableSetOf()) { it.name }
    val allSelected = savedFolders.isEmpty() || (allFolders.isNotEmpty() && savedFolders.containsAll(allFolders))
    item { SectionHeader("Folders to back up") }
    if (hasPartialMediaPermission) {
        item {
            Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Photo access is partial. TeleStash can back up the items you selected.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Open app settings to choose more photos and videos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onLaunchSettings) { Text("Open app settings") }
                }
            }
        }
    }
    if (!autoBackup) {
        item {
            Text(
                "Turn on backup above to choose folders.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else if (!hasMediaPermission) {
        item {
            Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "TeleStash needs access to your photos and videos to back them up.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onRequestPermission) { Text("Allow photo access") }
                    TextButton(onClick = onLaunchSettings) { Text("Open app settings") }
                }
            }
        }
    } else if (foldersLoading) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppLoadingIndicator(size = 20.dp)
                Spacer(Modifier.width(12.dp))
                Text("Scanning folders…", style = MaterialTheme.typography.bodyMedium)
            }
        }
    } else {
        item {
            SettingsRow(
                label = "All folders",
                description = "Everything on this device",
                enabled = autoBackup,
                checked = allSelected,
                switchStyle = false,
                labelMaxLines = 1,
                onCheckedChange = { checked ->
                    vm.setBackupFolders(if (checked) emptySet() else allFolders)
                },
            )
        }
        items(deviceFolders, key = { it.name }) { folder ->
            SettingsRow(
                label = folder.name,
                description = folder.countLabel(),
                enabled = autoBackup,
                checked = allSelected || folder.name in savedFolders,
                switchStyle = false,
                labelMaxLines = 1,
                onCheckedChange = { checked ->
                    val updated =
                        if (allSelected) {
                            if (checked) allFolders else allFolders - folder.name
                        } else if (checked) {
                            savedFolders + folder.name
                        } else if (savedFolders.size > 1) {
                            savedFolders - folder.name
                        } else {
                            savedFolders
                        }
                    vm.setBackupFolders(updated)
                },
            )
        }
    }
}

@Composable
private fun BackupStatusCard(
    autoBackup: Boolean,
    hasMediaPermission: Boolean,
    hasPartialMediaPermission: Boolean,
    uploadProgress: UploadProgress?,
    pendingCount: Int,
    waitReason: String?,
    onBackupNow: () -> Unit,
) {
    val (title, subtitle, color) =
        when {
            uploadProgress != null -> {
                Triple(
                    "Uploading ${uploadProgress.safeDone} of ${uploadProgress.safeTotal}",
                    "Uploading to your Telegram…",
                    MaterialTheme.colorScheme.primary,
                )
            }
            !autoBackup ->
                Triple(
                    "Backup is off",
                    "Your photos stay on your device until you turn it on.",
                    MaterialTheme.colorScheme.onSurfaceVariant,
                )
            !hasMediaPermission ->
                Triple(
                    "Photo access needed",
                    "Allow photo and video access to back up your device.",
                    MaterialTheme.colorScheme.onSurfaceVariant,
                )
            hasPartialMediaPermission ->
                Triple(
                    "Partial photo access",
                    "Only the photos and videos you selected can be backed up.",
                    MaterialTheme.colorScheme.onSurfaceVariant,
                )
            waitReason != null ->
                Triple(
                    "Backup paused · $waitReason",
                    "${itemCount(pendingCount)} still waiting.",
                    MaterialTheme.colorScheme.onSecondaryContainer,
                )
            pendingCount > 0 ->
                Triple(
                    "${itemCount(pendingCount)} waiting to back up",
                    "Started automatically on the schedule.",
                    MaterialTheme.colorScheme.primary,
                )
            else ->
                Triple(
                    "No items currently waiting",
                    "Run a backup to check your device again.",
                    MaterialTheme.colorScheme.primary,
                )
        }

    val actionLabel = if (waitReason != null) "Back up anyway" else "Back up now"
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
            ),
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.CloudUpload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        color = color,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }
                if (autoBackup) {
                    TextButton(onClick = onBackupNow) {
                        Icon(
                            Icons.AutoMirrored.Filled.Login,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(actionLabel)
                    }
                }
            }
            if (uploadProgress != null) {
                Spacer(Modifier.height(12.dp))
                LinearWavyProgressIndicator(
                    progress = { uploadProgress.fraction },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun NotificationPermissionCard(
    denied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(
                if (denied) {
                    "Notifications are off. Backups can still run, but progress may be less visible."
                } else {
                    "Allow notifications to see backup progress."
                },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Spacer(Modifier.height(8.dp))
            Row {
                OutlinedButton(onClick = onRequestPermission) { Text("Allow notifications") }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = onOpenAppSettings) { Text("Open app settings") }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier =
            Modifier
                .padding(top = 16.dp, bottom = 4.dp)
                .semantics { heading() },
    )
}

@Composable
private fun SettingsRow(
    label: String,
    description: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    switchStyle: Boolean = true,
    labelMaxLines: Int = Int.MAX_VALUE,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .toggleable(
                    value = checked,
                    onValueChange = onCheckedChange,
                    enabled = enabled,
                    role = if (switchStyle) Role.Switch else Role.Checkbox,
                ).padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, maxLines = labelMaxLines)
            if (description != null) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        if (switchStyle) {
            Switch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
                modifier = Modifier.clearAndSetSemantics {},
            )
        } else {
            Checkbox(
                enabled = enabled,
                checked = checked,
                onCheckedChange = null,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

private fun LazyListScope.mediaSection(
    vm: AppViewModel,
    dedupe: Boolean,
    remoteDedupe: Boolean,
    advancedOpen: Boolean,
    onToggleAdvanced: () -> Unit,
) {
    item { SectionHeader("Photos") }
    item {
        SettingsRow(
            label = "Skip duplicate media",
            description = "Skips items with the same exact SHA-256 content and uploads only one copy.",
            checked = dedupe,
            onCheckedChange = vm::setDedupe,
        )
    }
    item {
        TextButton(onClick = onToggleAdvanced) {
            Text(if (advancedOpen) "Hide advanced tools" else "Advanced tools")
        }
    }
    if (!advancedOpen) return
    item {
        SettingsRow(
            label = "Check Saved Messages",
            description =
                "Compares automatic main-library uploads with existing Saved Messages media; " +
                    "candidate files may be downloaded once to verify an exact match; " +
                    "album copies remain independent.",
            checked = remoteDedupe,
            enabled = dedupe,
            onCheckedChange = vm::setRemoteDedupe,
        )
    }
    item { SectionHeader("Advanced maintenance") }
    item { CleanupSection(vm) }
}

private fun LazyListScope.accountSection(onLogout: () -> Unit) {
    item { SectionHeader("Account") }
    item {
        Card(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(16.dp),
            ) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Telegram connected", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Media is sent directly to your Telegram Saved Messages.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onLogout) {
                    Icon(
                        Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Log out")
                }
            }
        }
    }
}

@Composable
private fun CleanupSection(vm: AppViewModel) {
    val scope = rememberCoroutineScope()
    var scanning by remember { mutableStateOf(false) }
    var cleaning by remember { mutableStateOf(false) }
    var health by remember { mutableStateOf<GalleryHealth?>(null) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    Text(
        cleanupSummary(cleaning, health, scanError),
        style = MaterialTheme.typography.bodySmall,
        color = if (scanError == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
    Spacer(Modifier.height(4.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (scanning) {
            AppLoadingIndicator(size = 24.dp)
        } else {
            TextButton(
                enabled = !cleaning,
                onClick = {
                    scanning = true
                    cleaning = false
                    health = null
                    scanError = null
                    scope.launch {
                        try {
                            health = vm.scanGalleryHealth()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            scanError = e.message ?: "unknown error"
                        } finally {
                            scanning = false
                        }
                    }
                },
            ) { Text("Scan now") }
            if (!cleaning && (health?.removableCount ?: 0) > 0) {
                TextButton(onClick = { confirmDelete = true }) { Text("Remove") }
            }
        }
    }

    if (confirmDelete) {
        val target = health
        CleanupConfirmDialog(
            removalCount = target?.removableCount ?: 0,
            onConfirm = {
                confirmDelete = false
                val removal = target ?: return@CleanupConfirmDialog
                health = null
                cleaning = true
                scope.launch {
                    try {
                        vm.cleanGallery(removal)
                    } finally {
                        cleaning = false
                    }
                }
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

private fun cleanupSummary(
    cleaning: Boolean,
    health: GalleryHealth?,
    scanError: String?,
): String =
    when {
        cleaning -> "Removing exact duplicates…"
        scanError != null -> "Scan failed: ${scanError.orEmpty()}"
        health == null -> "Finds exact SHA-256 duplicate files and removes extras from Telegram."
        health.removableCount == 0 -> "Gallery is clean: no exact SHA-256 duplicates found."
        else ->
            "Found ${counted(health.removableCount, "exact SHA-256 duplicate", "exact SHA-256 duplicates")} in " +
                "${counted(health.duplicateGroups.size, "group", "groups")}. The oldest copy of each is kept."
    }

@Composable
private fun CleanupConfirmDialog(
    removalCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Remove ${counted(removalCount, "item", "items")}?") },
    text = {
        Text(
            "This permanently deletes them from your Telegram cloud. " +
                "The oldest copy of each exact SHA-256 duplicate is kept. This can't be undone.",
        )
    },
    confirmButton = {
        TextButton(onClick = onConfirm) { Text("Delete", color = MaterialTheme.colorScheme.error) }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
)
