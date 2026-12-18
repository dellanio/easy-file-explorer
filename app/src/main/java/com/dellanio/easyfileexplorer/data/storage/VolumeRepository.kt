package com.dellanio.easyfileexplorer.data.storage

import android.app.usage.StorageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import androidx.core.content.ContextCompat
import com.dellanio.easyfileexplorer.util.StorageSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Every mounted volume (internal, microSD through a reader, USB drive), refreshed when one is
 * mounted or removed. Android cannot tell a microSD reader from a pen drive, so removable volumes
 * use the system description until the user renames them.
 */
class VolumeRepository(private val context: Context, private val labels: VolumeLabels) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _volumes = MutableStateFlow<List<Volume>>(emptyList())
    val volumes: StateFlow<List<Volume>> = _volumes.asStateFlow()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) = refresh()
    }

    init {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_MEDIA_MOUNTED)
            addAction(Intent.ACTION_MEDIA_UNMOUNTED)
            addAction(Intent.ACTION_MEDIA_REMOVED)
            addAction(Intent.ACTION_MEDIA_EJECT)
            addAction(Intent.ACTION_MEDIA_BAD_REMOVAL)
            addDataScheme("file")
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        scope.launch { labels.labels.collect { refresh() } }
    }

    fun refresh() {
        scope.launch {
            val custom = labels.labels.first()
            val sm = context.getSystemService(StorageManager::class.java)
            val stats = context.getSystemService(StorageStatsManager::class.java)
            _volumes.value = sm.storageVolumes.mapNotNull { v ->
                val dir = v.directory ?: return@mapNotNull null
                if (v.state != Environment.MEDIA_MOUNTED && v.state != Environment.MEDIA_MOUNTED_READ_ONLY) return@mapNotNull null
                val id = if (v.isPrimary) PRIMARY else (v.uuid ?: dir.name)
                val (total, free) = if (v.isPrimary) {
                    // Same numbers as Android's Settings › Storage.
                    runCatching { StorageSize.advertisedTotal(stats.getTotalBytes(StorageManager.UUID_DEFAULT)) to stats.getFreeBytes(StorageManager.UUID_DEFAULT) }
                        .getOrElse { statFs(dir.path) }
                } else statFs(dir.path)
                Volume(id, dir, custom[id] ?: v.getDescription(context), v.isRemovable, total, free)
            }.sortedBy { it.removable }
        }
    }

    private fun statFs(path: String): Pair<Long, Long> =
        runCatching { StatFs(path).let { it.totalBytes to it.availableBytes } }.getOrDefault(0L to 0L)

    companion object { const val PRIMARY = "primary" }
}
