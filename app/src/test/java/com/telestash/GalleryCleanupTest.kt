package com.telestash

import com.telestash.data.ExactHashCandidate
import com.telestash.gallery.duplicateGroups
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GalleryCleanupTest {
    @Test
    fun duplicateGroupsKeepsOldestItemAndDropsUniqueHashes() {
        val groups =
            duplicateGroups(
                listOf(
                    ExactHashCandidate(messageId = 30L, chatId = 1L, contentHash = "same"),
                    ExactHashCandidate(messageId = 10L, chatId = 1L, contentHash = "same"),
                    ExactHashCandidate(messageId = 20L, chatId = 1L, contentHash = "same"),
                    ExactHashCandidate(messageId = 5L, chatId = 1L, contentHash = "unique"),
                ),
            )

        assertEquals(1, groups.size)
        assertEquals(10L, groups.single().keepMessageId)
        assertEquals(listOf(30L, 10L, 20L), groups.single().items.map { it.messageId })
    }

    @Test
    fun duplicateGroupsIgnoresEmptyInput() {
        assertTrue(duplicateGroups(emptyList()).isEmpty())
    }
}
