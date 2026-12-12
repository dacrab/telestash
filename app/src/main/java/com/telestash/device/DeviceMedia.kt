package com.telestash.device

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.storage.StorageManager
import android.provider.MediaStore
import java.io.File

/** A device gallery folder (MediaStore bucket) with backup-able media. */
data class DeviceFolder(
    val name: String,
    val photoCount: Int,
    val videoCount: Int,
) {
    val totalCount: Int get() = photoCount + videoCount

    fun countLabel(): String =
        buildString {
            if (photoCount > 0) append("$photoCount photos")
            if (videoCount > 0) {
                if (isNotEmpty()) append(" · ")
                append("$videoCount videos")
            }
        }
}

/** A visible (non-trashed) device media item that hasn't been backed up yet. */
data class PendingMedia(
    val uri: Uri,
    val displayName: String,
    val isVideo: Boolean,
)

/**
 * Shared MediaStore queries for the backup worker, new-media watcher and folder
 * list. Trashed, pending, dot-hidden and `.nomedia`-guarded media is skipped.
 */
object DeviceMedia {
    /** All external volumes; [primaryOnly] restricts to the one the camera writes to. */
    private fun collection(
        images: Boolean,
        primaryOnly: Boolean = false,
    ): Uri {
        val volume = if (primaryOnly) MediaStore.VOLUME_EXTERNAL_PRIMARY else MediaStore.VOLUME_EXTERNAL
        return if (images) {
            MediaStore.Images.Media.getContentUri(volume)
        } else {
            MediaStore.Video.Media.getContentUri(volume)
        }
    }

    fun imageCollection(): Uri = collection(images = true)

    fun videoCollection(): Uri = collection(images = false)

    fun imageCollectionPrimary(): Uri = collection(images = true, primaryOnly = true)

    fun videoCollectionPrimary(): Uri = collection(images = false, primaryOnly = true)

    /** Folders containing at least one visible image or video, busiest first. */
    fun folders(context: Context): List<DeviceFolder> {
        val photos = safeBucketCounts(context, imageCollection(), isVideo = false)
        val videos = safeBucketCounts(context, videoCollection(), isVideo = true)
        return (photos.keys + videos.keys)
            .filter { it.isNotBlank() }
            .map { DeviceFolder(it, photos[it] ?: 0, videos[it] ?: 0) }
            .sortedWith(compareByDescending<DeviceFolder> { it.totalCount }.thenBy { it.name })
    }

    /**
     * Visible items in [allowedFolders] (all folders when empty) whose URIs are
     * not in [knownUris] yet — i.e. media waiting to be backed up.
     */
    fun pending(
        context: Context,
        knownUris: Set<String>,
        allowedFolders: Set<String>,
    ): List<PendingMedia> {
        val out = mutableListOf<PendingMedia>()
        for (isVideo in listOf(false, true)) {
            val collection = if (isVideo) videoCollection() else imageCollection()
            try {
                forEachVisible(context, collection, isVideo) { item, bucket ->
                    if (item != null && (allowedFolders.isEmpty() || bucket in allowedFolders)) out.add(item)
                }
            } catch (_: SecurityException) {
            }
        }
        return out.filter { it.uri.toString() !in knownUris }
    }

    private fun safeBucketCounts(
        context: Context,
        collection: Uri,
        isVideo: Boolean,
    ): Map<String, Int> =
        try {
            bucketCounts(context, collection, isVideo)
        } catch (_: SecurityException) {
            emptyMap()
        }

    private fun bucketCounts(
        context: Context,
        collection: Uri,
        isVideo: Boolean,
    ): Map<String, Int> {
        val counts = mutableMapOf<String, Int>()
        // Counting needs only the bucket, so rows (and their URIs) are never built.
        forEachVisible(context, collection, isVideo, buildItem = false) { _, bucket ->
            counts[bucket] = (counts[bucket] ?: 0) + 1
        }
        return counts
    }

    private fun visibilitySelection(): String =
        "${MediaStore.MediaColumns.IS_TRASHED} = 0 AND ${MediaStore.MediaColumns.IS_PENDING} = 0"

    /**
     * Query one collection, skipping trashed/pending/hidden rows. [onItem] gets the
     * bucket alongside the row; with [buildItem] false the row is null (counting only).
     */
    private fun forEachVisible(
        context: Context,
        collection: Uri,
        isVideo: Boolean,
        buildItem: Boolean = true,
        onItem: (PendingMedia?, String) -> Unit,
    ) {
        val projection =
            arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
                MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
                MediaStore.MediaColumns.RELATIVE_PATH,
                MediaStore.MediaColumns.VOLUME_NAME,
            )
        val selection = visibilitySelection()
        // .nomedia verdicts, cached per directory for the whole scan.
        val hiddenDirs = mutableMapOf<String, Boolean>()
        // Resolved once per scan instead of once per row.
        val primaryRoot = primaryVolumeRoot(context)
        context.contentResolver
            .query(collection, projection, selection, null, null)
            ?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
                val pathCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH)
                val volumeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.VOLUME_NAME)
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameCol)
                    val path = cursor.getString(pathCol).orEmpty()
                    val bucket = cursor.getString(bucketCol) ?: rootBucketLabel(path)
                    val volume = cursor.getString(volumeCol)
                    if (name != null && isVisibleBucket(bucket, path)) {
                        if (isNoMediaDir(path, volume, hiddenDirs, primaryRoot)) continue
                        val item =
                            if (buildItem) {
                                PendingMedia(
                                    uri = ContentUris.withAppendedId(collection, cursor.getLong(idCol)),
                                    displayName = name,
                                    isVideo = isVideo,
                                )
                            } else {
                                null
                            }
                        onItem(item, bucket)
                    }
                }
            }
    }

    private fun rootBucketLabel(path: String): String {
        val first = path.split('/').firstOrNull { it.isNotBlank() }
        return first ?: "(root)"
    }

    /**
     * True when the bucket isn't hidden (dot-prefixed: .thumbnails, pre-API .trashed,
     * etc.) and no path ancestor is hidden or trashed — the bucket name alone
     * can't see those (e.g. `.hidden/sub/photo.jpg` has bucket "sub").
     */
    private fun isVisibleBucket(
        bucket: String,
        path: String,
    ): Boolean {
        if (bucket.startsWith(".")) return false
        if (path.split('/').any { it.startsWith(".") && it.length > 1 }) return false
        return !path.contains(".trashed")
    }

    /**
     * True when a `.nomedia` in the row's own directory or any ancestor hides
     * it. Verdicts are cached per directory; unknown volumes resolve to false.
     */
    private fun isNoMediaDir(
        path: String,
        volume: String?,
        cache: MutableMap<String, Boolean>,
        primaryRoot: File?,
    ): Boolean {
        for (dir in ancestorDirs(path, volume, primaryRoot)) {
            val key = dir.absolutePath
            val hidden = cache.getOrPut(key) { File(dir, ".nomedia").exists() }
            if (hidden) return true
        }
        return false
    }

    /** Ancestor directories of this row, innermost first; empty on other volumes. */
    private fun ancestorDirs(
        path: String,
        volume: String?,
        primaryRoot: File?,
    ): List<File> {
        if (volume != null && volume != MediaStore.VOLUME_EXTERNAL_PRIMARY) return emptyList()
        val root = primaryRoot ?: return emptyList()
        val segs = path.split('/').filter { it.isNotBlank() }
        return segs.indices.map { i -> File(root, segs.take(i + 1).joinToString("/")) }
    }

    /** Primary shared-storage root, used to turn RELATIVE_PATH into real directories. */
    private fun primaryVolumeRoot(context: Context): File? {
        val storage = context.getSystemService(StorageManager::class.java) ?: return null
        return storage.storageVolumes.firstOrNull { it.isPrimary }?.directory
    }
}
