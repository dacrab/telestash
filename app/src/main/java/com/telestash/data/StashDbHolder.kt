package com.telestash.data

import android.content.Context
import androidx.room.Room

object StashDbHolder {
    @Volatile private var database: StashDb? = null

    fun db(context: Context): StashDb =
        database ?: synchronized(this) {
            database ?: Room
                .databaseBuilder(
                    context.applicationContext,
                    StashDb::class.java,
                    "stash.db",
                )
                // Only schemas older than the last released version are discarded;
                // newer upgrades keep the upload ledger and cached gallery rows.
                .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3, 4, 5, 6, 7, 8)
                .build()
                .also { database = it }
        }
}
