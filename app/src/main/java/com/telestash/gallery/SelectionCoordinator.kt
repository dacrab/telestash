package com.telestash.gallery

import com.telestash.GalleryUi
import com.telestash.data.AlbumEntity
import com.telestash.data.ItemDao
import com.telestash.data.ItemEntity
import com.telestash.device.MediaStoreSaver
import com.telestash.model.StashItem
import com.telestash.model.messageToEntity
import com.telestash.model.toStashItem
import com.telestash.td.TgClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi
import java.io.File

/** Multi-select actions — download, delete, move to album — each on IO. */
internal class SelectionCoordinator(
    private val scope: CoroutineScope,
    private val gallery: MutableStateFlow<GalleryUi>,
    private val dao: ItemDao,
    private val client: () -> TgClient?,
    private val saver: MediaStoreSaver,
    private val upsertRemote: suspend (List<ItemEntity>) -> Unit,
    private val indexRemote: suspend (List<TdApi.Message>, Long) -> Unit,
    private val toast: (String) -> Unit,
) {
    fun download(item: StashItem) = scope.launch(Dispatchers.IO) { downloadItems(listOf(item)) }

    fun downloadSelected() = scope.launch(Dispatchers.IO) { downloadItems(selectedItems()) }

    fun delete(item: StashItem) = scope.launch(Dispatchers.IO) { deleteItems(listOf(item)) }

    fun deleteSelected() = scope.launch(Dispatchers.IO) { deleteItems(selectedItems()) }

    fun addSelectedToAlbum(
        albumTopicId: Long,
        newAlbumName: String?,
    ) = scope.launch(Dispatchers.IO) {
        val c = client() ?: return@launch
        val selected = gallery.value.selected ?: return@launch
        if (selected.isEmpty()) return@launch
        try {
            val topicId = newAlbumName?.let { c.createAlbumTopic(it) } ?: albumTopicId
            val moved = c.moveToTopic(selected.toLongArray(), topicId)
            val accountId = c.currentUserId()
            dao.deleteLocal(accountId, selected.toList())
            indexRemote(moved, topicId)
            upsertRemote(moved.mapNotNull { messageToEntity(it, topicId = topicId) })
            if (newAlbumName != null) {
                dao.upsertAlbums(
                    listOf(AlbumEntity(topicId, newAlbumName, System.currentTimeMillis())),
                )
            }
            toast("Moved to album")
            finishSelection(selected)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            toast("Move failed: ${e.message}")
        }
    }

    fun toggleSelect(id: Long) {
        gallery.update { current ->
            val selected = current.selected
            if (selected == null) {
                current
            } else {
                val next = if (id in selected) selected - id else selected + id
                current.copy(selected = next.takeIf { it.isNotEmpty() })
            }
        }
    }

    fun enterSelection(id: Long) {
        gallery.update { it.copy(selected = setOf(id)) }
    }

    fun exitSelectionMode() {
        gallery.update { it.copy(selected = null) }
    }

    // Only the ids an operation handled leave the selection; anything the user
    // selected while it ran stays selected.
    private fun finishSelection(handled: Set<Long>) {
        gallery.update { current ->
            val selected = current.selected ?: return@update current
            current.copy(selected = (selected - handled).takeIf { it.isNotEmpty() })
        }
    }

    fun selectAll(loaded: List<StashItem>) {
        val ids = loaded.mapTo(mutableSetOf()) { it.messageId }
        gallery.update { it.copy(selected = ids.takeIf { set -> set.isNotEmpty() }) }
        if (ids.isNotEmpty()) toast("Selected ${ids.size} loaded items")
    }

    private suspend fun selectedItems(): List<StashItem> {
        val ids = gallery.value.selected ?: return emptyList()
        if (ids.isEmpty()) return emptyList()
        return dao.itemsByIds(ids.toList()).map { it.toStashItem() }
    }

    private suspend fun downloadItems(items: List<StashItem>) {
        if (items.isEmpty()) return
        val c = client() ?: return
        var saved = 0
        for (item in items) {
            if (downloadOne(c, item)) saved++
        }
        val failed = items.size - saved
        toast(
            when {
                items.size == 1 -> "Saved to gallery"
                failed == 0 -> "Saved $saved items to gallery"
                else -> "Saved $saved of ${items.size} items to gallery"
            },
        )
        if (failed == 0) finishSelection(items.mapTo(mutableSetOf()) { it.messageId })
    }

    private suspend fun downloadOne(
        c: TgClient,
        item: StashItem,
    ): Boolean =
        try {
            val path = c.download(item.fileId)
            saver.save(File(path), item.fileName, item.isVideo)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }

    private suspend fun deleteItems(items: List<StashItem>) {
        if (items.isEmpty()) return
        val c = client() ?: return
        try {
            val accountId = c.currentUserId()
            // Local rows go as each remote group succeeds, so a partial failure
            // can't leave ghost rows pointing at deleted messages.
            items.groupBy { it.chatId }.forEach { (chatId, group) ->
                val ids = group.map { it.messageId }
                c.deleteMessages(chatId, ids)
                dao.deleteLocal(accountId, ids)
            }
            toast(if (items.size == 1) "Deleted" else "Deleted ${items.size} items")
            finishSelection(items.mapTo(mutableSetOf()) { it.messageId })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            toast("Delete failed: ${e.message}")
        }
    }
}
