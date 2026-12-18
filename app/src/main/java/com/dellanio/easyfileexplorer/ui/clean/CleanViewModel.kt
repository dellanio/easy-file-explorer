package com.dellanio.easyfileexplorer.ui.clean

import com.dellanio.easyfileexplorer.data.trash.restoreAll
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dellanio.easyfileexplorer.EasyApp
import com.dellanio.easyfileexplorer.data.clean.Candidate
import com.dellanio.easyfileexplorer.data.clean.CleanGroup
import com.dellanio.easyfileexplorer.data.trash.TrashEntry
import com.dellanio.easyfileexplorer.data.trash.TrashStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class CleanViewModel(app: Application) : AndroidViewModel(app) {
    private val easy = app as EasyApp
    val state = easy.cleaner.state
    val settings = easy.settingsStore.settings

    private val _trash = MutableStateFlow<List<Pair<File, TrashEntry>>>(emptyList())
    val trash: StateFlow<List<Pair<File, TrashEntry>>> = _trash.asStateFlow()

    /** Paths picked in the group being reviewed. */
    private val selection = ReviewSelection()
    val picked: StateFlow<Set<String>> = selection.picked

    init { refreshTrash() }

    fun analyze() = easy.cleaner.analyze()

    fun refreshTrash() = viewModelScope.launch { _trash.value = easy.cleaner.trashEntries() }

    fun startReview(group: CleanGroup) = selection.start(group, state.value.groups[group].orEmpty())
    fun toggle(c: Candidate) = selection.toggle(c.path)
    fun selectAll(group: CleanGroup, all: Boolean) = selection.selectAll(state.value.groups[group].orEmpty(), all)

    fun remove(group: CleanGroup, permanent: Boolean, done: (Int) -> Unit) = viewModelScope.launch {
        val chosen = state.value.groups[group].orEmpty().filter { it.path in selection.picked.value }
        val n = easy.cleaner.remove(chosen, permanent)
        selection.finish()
        refreshTrash(); done(n)
    }

    private val _restoreFailed = MutableStateFlow(false)
    /** True after a restore failed, until the next restore attempt. */
    val restoreFailed: StateFlow<Boolean> = _restoreFailed.asStateFlow()

    fun restore(root: File, e: TrashEntry) = viewModelScope.launch {
        _restoreFailed.value = withContext(Dispatchers.IO) { restoreAll(listOf(root to e)) } > 0
        refreshTrash()
    }

    fun deleteForever(root: File, e: TrashEntry) = viewModelScope.launch {
        withContext(Dispatchers.IO) { TrashStore(root).deletePermanently(e) }; refreshTrash()
    }

    fun emptyTrash() = viewModelScope.launch {
        withContext(Dispatchers.IO) { _trash.value.map { it.first }.distinct().forEach { TrashStore(it).empty() } }; refreshTrash()
    }
}
