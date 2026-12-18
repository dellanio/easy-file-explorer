package com.dellanio.easyfileexplorer

import android.app.Application
import com.dellanio.easyfileexplorer.data.clean.CleanRepository
import com.dellanio.easyfileexplorer.data.trash.TrashStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import com.dellanio.easyfileexplorer.ui.files.ThumbnailLoader
import com.dellanio.easyfileexplorer.data.fs.FavoritesStore
import com.dellanio.easyfileexplorer.data.settings.SettingsStore
import com.dellanio.easyfileexplorer.data.storage.VolumeLabels
import com.dellanio.easyfileexplorer.data.storage.VolumeRepository
import com.dellanio.easyfileexplorer.ops.OperationManager

/** Holds the app-wide singletons; there is no DI framework in a project this size. */
class EasyApp : Application(), SingletonImageLoader.Factory {
    override fun newImageLoader(context: PlatformContext): ImageLoader = ThumbnailLoader.create(this)

    val settingsStore by lazy { SettingsStore(this) }
    val volumeLabels by lazy { VolumeLabels(this) }
    val volumes by lazy { VolumeRepository(this, volumeLabels).also { it.refresh() } }
    val favorites by lazy { FavoritesStore(this) }
    val operations by lazy { OperationManager(this) }
    val cleaner by lazy { CleanRepository(this, volumes) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Purge trash older than the retention setting once volumes are known (spec: on app start).
        appScope.launch {
            val list = volumes.volumes.first { it.isNotEmpty() }
            val days = settingsStore.settings.first().trashRetentionDays
            list.forEach { runCatching { TrashStore(it.root).purgeOlderThan(days) } }
        }
    }
}
