package com.telestash.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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

private val RowShape = RoundedCornerShape(16.dp)
private val CardShape = RoundedCornerShape(20.dp)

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
            description = "Upload the chosen folders and keep new media coming",
            checked = autoBackup,
            onCheckedChange = { on ->
                if (on) onRequestNotificationPermission()
                vm.setAutoBackup(on, wifiOnly, chargingOnly)
            },
        )
    }
    if (autoBackup && notificationPermissionDenied) {
        item {
            NotificationPermissionCard(
                onRequestPermission = onRequestNotificationPermission,
                onOpenAppSettings = onOpenAppSettings,
            )
        }
    }
    item {
        SettingsRow(
            label = "Wi-Fi only",
            description = "Upload over unmetered connections",
            checked = wifiOnly,
            enabled = autoBackup,
            onCheckedChange = { on -> vm.setAutoBackup(autoBackup, on, chargingOnly) },
        )
    }
    item {
        SettingsRow(
            label = "Only while charging",
            description = "Wait for a charger on large uploads",
            checked = chargingOnly,
            enabled = autoBackup,
            onCheckedChange = { on -> vm.setAutoBackup(autoBackup, wifiOnly, on) },
        )
    }
    item {
        SettingsRow(
            label = "Upload new media instantly",
            description = "Start as soon as new media is detected",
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
            InfoCard(
                title = "Partial photo access",
                body = "TeleStash can back up the items you selected. Open app settings to choose more.",
            ) {
                TextButton(onClick = onLaunchSettings) { Text("Open app settings") }
            }
        }
    }
    if (!autoBackup) {
        item {
            Text(
                "Turn on backup to choose folders",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }
    } else if (!hasMediaPermission) {
        item {
            InfoCard(
                title = "Photo access needed",
                body = "TeleStash needs access to your photos and videos to back them up.",
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = onRequestPermission,
                        shape = MaterialTheme.shapes.medium,
                    ) { Text("Allow photo access") }
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = onLaunchSettings) { Text("Open settings") }
                }
            }
        }
    } else if (foldersLoading) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            ) {
                AppLoadingIndicator(size = 18.dp)
                Spacer(Modifier.width(12.dp))
                Text("Scanning folders", style = MaterialTheme.typography.bodyMedium)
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
    val (title, subtitle) =
        when {
            uploadProgress != null ->
                "Uploading ${uploadProgress.safeDone} of ${uploadProgress.safeTotal}" to
                    "Sending to your Saved Messages"
            !autoBackup ->
                "Backup is off" to
                    "Your photos stay on this device until you turn it on"
            !hasMediaPermission ->
                "Photo access needed" to
                    "Allow photo and video access to back up your device"
            hasPartialMediaPermission ->
                "Partial photo access" to
                    "Only the photos and videos you selected can be backed up"
            waitReason != null ->
                "Backup paused · $waitReason" to
                    "${itemCount(pendingCount)} still waiting"
            pendingCount > 0 ->
                "${itemCount(pendingCount)} waiting to back up" to
                    "Starts automatically on the schedule"
            else ->
                "No items currently waiting" to
                    "Run a backup to check your device again"
        }
    val actionLabel = if (waitReason != null) "Back up anyway" else "Back up now"
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier =
                        Modifier
                            .size(42.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.CloudUpload,
                        contentDescription = null,
                        tint =
                            if (uploadProgress != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (uploadProgress != null) {
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { uploadProgress.fraction },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }
            if (autoBackup) {
                Spacer(Modifier.height(16.dp))
                FilledTonalButton(
                    onClick = onBackupNow,
                    shape = MaterialTheme.shapes.medium,
                    colors =
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(actionLabel) }
            }
        }
    }
}

@Composable
private fun InfoCard(
    title: String,
    body: String,
    actions: @Composable () -> Unit,
) {
    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            actions()
        }
    }
}

@Composable
private fun NotificationPermissionCard(
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "Allow notifications to see backup progress",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Backups still run without them, but progress stays in the app",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onRequestPermission,
                    shape = MaterialTheme.shapes.medium,
                ) { Text("Allow") }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = onOpenAppSettings) { Text("Open settings") }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
            Modifier
                .padding(start = 4.dp, top = 18.dp, bottom = 2.dp)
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
    val labelColor =
        MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.42f)
    val descriptionColor =
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.42f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RowShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    shape = RowShape,
                ).toggleable(
                    value = checked,
                    onValueChange = onCheckedChange,
                    enabled = enabled,
                    role = if (switchStyle) Role.Switch else Role.Checkbox,
                ).padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                color = labelColor,
                maxLines = labelMaxLines,
            )
            if (description != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = descriptionColor,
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
    item { SectionHeader("Library") }
    item {
        SettingsRow(
            label = "Skip duplicate media",
            description = "Skip files with the same SHA-256 content",
            checked = dedupe,
            onCheckedChange = vm::setDedupe,
        )
    }
    item {
        TextButton(
            onClick = onToggleAdvanced,
            modifier = Modifier.padding(start = 4.dp),
        ) {
            Text(if (advancedOpen) "Hide advanced tools" else "Show advanced tools")
        }
    }
    if (!advancedOpen) return
    item {
        SettingsRow(
            label = "Check Saved Messages",
            description =
                "Compare main-library uploads with existing Saved Messages media; " +
                    "candidates may be downloaded once for an exact check",
            checked = remoteDedupe,
            enabled = dedupe,
            onCheckedChange = vm::setRemoteDedupe,
        )
    }
    item { SectionHeader("Maintenance") }
    item { CleanupSection(vm) }
}

private fun LazyListScope.accountSection(onLogout: () -> Unit) {
    item { SectionHeader("Account") }
    item {
        Surface(
            shape = CardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(16.dp),
            ) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Telegram connected", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Media goes directly to your Saved Messages",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = onLogout,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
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

    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                cleanupSummary(cleaning, health, scanError),
                style = MaterialTheme.typography.bodySmall,
                color =
                    if (scanError == null) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (scanning) {
                    AppLoadingIndicator(size = 20.dp)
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
        cleaning -> "Removing exact duplicates"
        scanError != null -> "Scan failed: ${scanError.orEmpty()}"
        health == null -> "Find exact SHA-256 duplicates and remove the extras from Telegram"
        health.removableCount == 0 -> "Gallery is clean: no exact SHA-256 duplicates found"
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
    shape = MaterialTheme.shapes.extraLarge,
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
