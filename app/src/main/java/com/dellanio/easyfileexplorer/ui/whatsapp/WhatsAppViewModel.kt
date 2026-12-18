package com.dellanio.easyfileexplorer.ui.whatsapp

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dellanio.easyfileexplorer.EasyApp
import com.dellanio.easyfileexplorer.data.clean.WaAge
import com.dellanio.easyfileexplorer.data.clean.WaFile
import com.dellanio.easyfileexplorer.data.clean.WaType
import com.dellanio.easyfileexplorer.data.clean.WhatsAppMedia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class WaState(val loading: Boolean = true, val files: List<WaFile> = emptyList(), val age: WaAge = WaAge.ALL)

/** WhatsApp media by kind, for the cleaner. Shared by the summary and the review of one kind. */
class WhatsAppViewModel(app: Application) : AndroidViewModel(app) {
    private val easy = app as EasyApp
    private val _state = MutableStateFlow(WaState())
    val state: StateFlow<WaState> = _state.asStateFlow()
    private val _picked = MutableStateFlow<Set<String>>(emptySet())
    val picked: StateFlow<Set<String>> = _picked.asStateFlow()

    init { load() }

    private fun roots(): List<File> = easy.volumes.volumes.value.map { it.root }

    fun load() = viewModelScope.launch {
        _state.value = _state.value.copy(loading = true)
        val files = withContext(Dispatchers.IO) { WhatsAppMedia.scan(roots().flatMap(WhatsAppMedia::mediaRoots)) }
        _state.value = _state.value.copy(loading = false, files = files)
    }

    fun setAge(age: WaAge) { _state.value = _state.value.copy(age = age); _picked.value = emptySet() }

    /** One kind's files at the chosen age, largest first. */
    fun filesOf(type: WaType, now: Long = System.currentTimeMillis()): List<WaFile> =
        _state.value.files.filter { it.type == type && _state.value.age.accepts(it.modified, now) }.sortedByDescending { it.size }

    fun toggle(path: String) { _picked.value = _picked.value.let { if (path in it) it - path else it + path } }
    fun selectAll(list: List<WaFile>, all: Boolean) { _picked.value = if (all) list.map { it.path }.toSet() else emptySet() }
    fun clearPicked() { _picked.value = emptySet() }

    /** Moves the picked files of [type] to the trash; [done] gets how many moved. */
    /** Files handled and files chosen while a move to the trash runs; null when idle. */
    private val _progress = MutableStateFlow<Pair<Int, Int>?>(null)
    val progress: StateFlow<Pair<Int, Int>?> = _progress.asStateFlow()

    fun trash(type: WaType, done: (Int) -> Unit) = viewModelScope.launch {
        if (_progress.value != null) return@launch
        val chosen = filesOf(type).filter { it.path in _picked.value }
        _progress.value = 0 to chosen.size
        val n = withContext(Dispatchers.IO) { WhatsAppMedia.trash(chosen, roots()) { _progress.value = it to chosen.size } }
        _progress.value = null
        val gone = withContext(Dispatchers.IO) { chosen.filterNot { File(it.path).exists() }.map { it.path }.toSet() }
        _state.value = _state.value.copy(files = _state.value.files.filterNot { it.path in gone })
        _picked.value = emptySet()
        done(n)
    }
}
