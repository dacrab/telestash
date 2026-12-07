package com.telestash

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.request.crossfade
import org.drinkless.tdlib.TdApi

/** Share of the heap the bitmap cache may use before entries are evicted. */
private const val IMAGE_CACHE_HEAP_FRACTION = 0.25

/** Application entry point and process-wide Coil [ImageLoader] factory. */
class TeleStashApplication :
    Application(),
    SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        // TDLib loads tdjni from TdApi's static initializer. Touching it on the
        // main thread first avoids a deadlock with background Client.create().
        TdApi::class.java
    }

    // Coil's disk cache would only duplicate files this app already stores: every
    // source is a downloaded media file or TDLib minithumbnail bytes.
    override fun newImageLoader(context: Context): ImageLoader {
        val memoryCache =
            MemoryCache
                .Builder()
                // Grid cells decode to 512px, so a quarter of the heap outlasts
                // several screenfuls of scrolling.
                .maxSizePercent(context, IMAGE_CACHE_HEAP_FRACTION)
                .build()

        return ImageLoader
            .Builder(context)
            .memoryCache(memoryCache)
            .diskCache(null)
            .crossfade(true)
            .build()
    }
}
