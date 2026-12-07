package com.telestash

import com.telestash.data.ItemDao
import com.telestash.data.SettingsRepository
import com.telestash.td.TgClient

/** Keeps the local index tied to one Telegram account. */
object AccountGuard {
    /** Records the current user as owner and clears data from another account. */
    suspend fun ensureOwnedBy(
        client: TgClient,
        settings: SettingsRepository,
        dao: ItemDao,
    ): Pair<Long, Boolean> {
        val userId = client.currentUserId()
        val previousUserId = settings.telegramUserId()
        val reset =
            (previousUserId != 0L && previousUserId != userId) ||
                (previousUserId == 0L && hasUnclaimedData(dao))
        if (reset) {
            dao.clearAllAccountData()
            settings.clearSyncWatermarks()
        }
        settings.setTelegramUserId(userId)
        return userId to reset
    }

    /** EXISTS queries only: loading the ledger's columns to test emptiness is not free. */
    private suspend fun hasUnclaimedData(dao: ItemDao): Boolean =
        dao.hasGalleryItems() || dao.hasRemoteMedia() || dao.hasUploads()
}
