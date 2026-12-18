package com.dellanio.easyfileexplorer.ui.cockpit

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.dellanio.easyfileexplorer.EasyApp
import com.dellanio.easyfileexplorer.data.device.CategoryUsage
import com.dellanio.easyfileexplorer.data.device.DeviceSnapshot
import com.dellanio.easyfileexplorer.data.device.DeviceStats
import com.dellanio.easyfileexplorer.data.fs.Category
import com.dellanio.easyfileexplorer.data.scan.ScanCache
import com.dellanio.easyfileexplorer.data.scan.ScanResult
import com.dellanio.easyfileexplorer.data.scan.ScanWorker
import com.dellanio.easyfileexplorer.data.storage.Volume
import com.dellanio.easyfileexplorer.data.storage.VolumeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Scan state of one volume: the cached result and, while a scan runs, how many files it has seen. */
data class ScanState(val result: ScanResult?, val running: Boolean, val filesSeen: Int)

class CockpitViewModel(app: Application) : AndroidViewModel(app) {
    private val easy = app as EasyApp
    private val stats = DeviceStats(app)
    private val usage = CategoryUsage(app)
    private val cache = ScanCache(ScanWorker.cacheDir(app))
    private val work = WorkManager.getInstance(app)

    val volumes: StateFlow<List<Volume>> = easy.volumes.volumes

    private val _selected = MutableStateFlow<String?>(null)
    val selected: StateFlow<String?> = _selected.asStateFlow()

    private val _device = MutableStateFlow<DeviceSnapshot?>(null)
    val device: StateFlow<DeviceSnapshot?> = _device.asStateFlow()

    /** Bytes per category for each volume id. */
    private val _categories = MutableStateFlow<Map<String, Map<Category, Long>>>(emptyMap())
    val categories: StateFlow<Map<String, Map<Category, Long>>> = _categories.asStateFlow()

    /** Bytes the cleaner could free, or null until it has analyzed. */
    val freeable: StateFlow<Long?> = easy.cleaner.state.map { if (it.analyzed) it.estimate else null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _cached = MutableStateFlow<Map<String, ScanResult?>>(emptyMap())

    @OptIn(ExperimentalCoroutinesApi::class)
    val scan: StateFlow<ScanState> = _selected.flatMapLatest { id ->
        if (id == null) flowOf(ScanState(null, false, 0))
        else work.getWorkInfosForUniqueWorkFlow(ScanWorker.uniqueName(id)).map { infos ->
            val info = infos.firstOrNull()
            val running = info?.state == WorkInfo.State.RUNNING || info?.state == WorkInfo.State.ENQUEUED
            if (info?.state == WorkInfo.State.SUCCEEDED) reloadCache(id)
            ScanState(_cached.value[id] ?: withContext(Dispatchers.IO) { cache.load(id) }, running, info?.progress?.getInt(ScanWorker.KEY_FILES, 0) ?: 0)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScanState(null, false, 0))

    init {
        viewModelScope.launch {
            volumes.collect { list ->
                if (_selected.value == null || list.none { it.id == _selected.value }) _selected.value = list.firstOrNull()?.id
                refreshCategories(list)
                autoScanStale(list)
                if (list.isNotEmpty() && !easy.cleaner.state.value.analyzed) easy.cleaner.analyze()
            }
        }
        // RAM and battery change; refresh them while the cockpit is on screen.
        viewModelScope.launch {
            while (isActive) {
                _device.value = withContext(Dispatchers.IO) { stats.snapshot() }
                delay(5_000)
            }
        }
    }

    fun select(id: String) { _selected.value = id }

    fun scanNow() {
        val v = volumes.value.firstOrNull { it.id == _selected.value } ?: return
        ScanWorker.enqueue(getApplication(), v.id, v.root)
    }

    private suspend fun reloadCache(id: String) {
        val r = withContext(Dispatchers.IO) { cache.load(id) }
        _cached.update { it + (id to r) }
    }

    /** Scans every volume whose last scan is missing or older than a day (spec: on demand + auto when stale). */
    private suspend fun autoScanStale(list: List<Volume>) {
        val now = System.currentTimeMillis()
        list.forEach { v ->
            val r = withContext(Dispatchers.IO) { cache.load(v.id) }
            if (r == null || ScanCache.isStale(r, now)) ScanWorker.enqueue(getApplication(), v.id, v.root)
        }
    }

    private suspend fun refreshCategories(list: List<Volume>) {
        val byMediaStore = withContext(Dispatchers.IO) { runCatching { usage.query() }.getOrDefault(emptyMap()) }
        _categories.value = list.associate { v ->
            val name = if (v.id == VolumeRepository.PRIMARY) "external_primary" else v.id.lowercase()
            v.id to (byMediaStore[name] ?: emptyMap())
        }
    }
}
