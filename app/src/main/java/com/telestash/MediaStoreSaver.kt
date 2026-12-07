package com.telestash

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import com.telestash.data.ItemDao
import com.telestash.data.UploadedEntity
import com.telestash.device.DeviceMedia
import com.telestash.util.FileTypes
import com.telestash.util.Hashing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/** Writes downloaded media into the device gallery via MediaStore. */
internal class MediaStoreSaver(
    context: Context,
    private val dao: ItemDao,
) {
    private val app = context.applicationContext

    /**
     * Copies a downloaded file into the gallery and records its hash, so the
     * exact bytes are never uploaded back to Telegram.
     */
    suspend fun save(
        source: File,
        displayName: String,
        isVideo: Boolean,
    ) = withContext(Dispatchers.IO) {
        val resolver = app.contentResolver
        val collection =
            if (isVideo) {
                DeviceMedia.videoCollectionPrimary()
            } else {
                DeviceMedia.imageCollectionPrimary()
            }
        val values = contentValues(displayName, isVideo)
        val uri =
            resolver.insert(collection, values)
                ?: error("Could not create MediaStore entry")
        var published = false
        try {
            val contentHash = copyAndHash(resolver, uri, source)
            publish(resolver, uri)
            published = true
            dao.upsertUploaded(
                listOf(
                    UploadedEntity(
                        contentHash = contentHash,
                        deviceUri = uri.toString(),
                    ),
                ),
            )
        } catch (e: Exception) {
            if (!published) deletePartial(resolver, uri)
            throw e
        }
    }

    private fun contentValues(
        displayName: String,
        isVideo: Boolean,
    ): ContentValues =
        ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, FileTypes.sanitizeName(displayName))
            put(
                MediaStore.MediaColumns.MIME_TYPE,
                if (isVideo) FileTypes.videoMime(displayName) else FileTypes.imageMime(displayName),
            )
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

    private fun copyAndHash(
        resolver: ContentResolver,
        uri: Uri,
        source: File,
    ): String {
        val digest = MessageDigest.getInstance("SHA-256")
        resolver.openOutputStream(uri)?.use { output ->
            source.inputStream().use { input -> Hashing.copy(input, output, digest) }
        } ?: error("Could not open output stream")
        return Hashing.hex(digest.digest())
    }

    private fun publish(
        resolver: ContentResolver,
        uri: Uri,
    ) {
        val published =
            ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
        if (resolver.update(uri, published, null, null) != 1) {
            error("Could not publish MediaStore entry")
        }
    }

    private fun deletePartial(
        resolver: ContentResolver,
        uri: Uri,
    ) {
        // On the error path, so never let cleanup replace the original error.
        runCatching { resolver.delete(uri, null, null) }
            .onFailure { Log.w("MediaStoreSaver", "Could not remove partial entry $uri", it) }
    }
}
