package com.dellanio.easyfileexplorer.ui.usage

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dellanio.easyfileexplorer.EasyApp
import com.dellanio.easyfileexplorer.data.scan.DirNode
import com.dellanio.easyfileexplorer.data.scan.ScanCache
import com.dellanio.easyfileexplorer.data.scan.ScanResult
import com.dellanio.easyfileexplorer.data.scan.ScanWorker
import com.dellanio.easyfileexplorer.data.scan.UsageTree
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UsageUi(
    val loaded: Boolean = false,
    val result: ScanResult? = null,
    val trail: List<DirNode> = emptyList(),   // root .. current folder
    val showLargest: Boolean = false,
) {
    val current: DirNode? get() = trail.lastOrNull()
}

class DiskUsageViewModel(app: Application) : AndroidViewModel(app) {
    private val cache = ScanCache(ScanWorker.cacheDir(app))
    val volumes = (app as EasyApp).volumes.volumes
    private val _ui = MutableStateFlow(UsageUi())
    val ui: StateFlow<UsageUi> = _ui.asStateFlow()

    fun load(volumeId: String, path: String?) = viewModelScope.launch {
        if (_ui.value.loaded) return@launch
        val r = withContext(Dispatchers.IO) { cache.load(volumeId) }
        val trail = r?.let { res -> path?.let { UsageTree.pathTo(res.tree, it) } ?: listOf(res.tree) }.orEmpty()
        _ui.value = UsageUi(true, r, trail)
    }

    fun open(node: DirNode) { _ui.value = _ui.value.copy(trail = _ui.value.trail + node, showLargest = false) }
    fun openAt(index: Int) { _ui.value = _ui.value.copy(trail = _ui.value.trail.take(index + 1)) }
    fun back(): Boolean {
        val s = _ui.value
        if (s.trail.size <= 1) return false
        _ui.value = s.copy(trail = s.trail.dropLast(1)); return true
    }
    fun setLargest(v: Boolean) { _ui.value = _ui.value.copy(showLargest = v) }
}
