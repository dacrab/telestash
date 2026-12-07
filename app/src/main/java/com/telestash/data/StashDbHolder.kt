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
                ).fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                .also { database = it }
        }
}
