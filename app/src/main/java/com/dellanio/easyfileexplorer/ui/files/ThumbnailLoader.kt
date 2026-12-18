package com.dellanio.easyfileexplorer.ui.files

import android.content.Context
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.request.crossfade
import coil3.video.VideoFrameDecoder

/** App-wide Coil loader: photos plus a frame for videos, 25% of app memory, 256 MB on disk (cache dir). */
object ThumbnailLoader {
    fun create(context: Context): ImageLoader = ImageLoader.Builder(context)
        .components { add(VideoFrameDecoder.Factory()) }
        .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.25).build() }
        .diskCache { DiskCache.Builder().directory(context.cacheDir.resolve("thumbs")).maxSizeBytes(256L * 1024 * 1024).build() }
        .crossfade(true)
        .build()
}
