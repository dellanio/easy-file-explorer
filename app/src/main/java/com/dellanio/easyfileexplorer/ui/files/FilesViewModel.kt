package com.dellanio.easyfileexplorer.ui.files

import com.dellanio.easyfileexplorer.data.trash.restoreAll
import android.app.Application
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dellanio.easyfileexplorer.EasyApp
import com.dellanio.easyfileexplorer.data.fs.FailReason
import com.dellanio.easyfileexplorer.data.fs.FileItem
import com.dellanio.easyfileexplorer.data.fs.FileLister
import com.dellanio.easyfileexplorer.data.fs.FileOps
import com.dellanio.easyfileexplorer.data.fs.ListResult
import com.dellanio.easyfileexplorer.data.fs.OpFailure
import com.dellanio.easyfileexplorer.data.fs.SearchIndex
import com.dellanio.easyfileexplorer.data.fs.SortOrder
import com.dellanio.easyfileexplorer.data.storage.Volume
import com.dellanio.easyfileexplorer.data.trash.TrashEntry
import com.dellanio.easyfileexplorer.data.trash.TrashStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Files picked with Copy or Move, waiting for "Paste here" in another folder. */
data class PendingTransfer(val sources: List<File>, val move: Boolean)

data class FilesUi(
    val dir: File? = null,                 // null = the volume home
    val result: ListResult? = null,
    val sort: SortOrder = SortOrder(),
    val selection: Set<String> = emptySet(),
    val searchOpen: Boolean = false,
    val query: String = "",
    val searchResults: List<FileItem> = emptyList(),
    val searchRunning: Boolean = false,
    val pending: PendingTransfer? = null,
)

sealed interface FilesEvent {
    data class Trashed(val entries: List<Pair<File, TrashEntry>>) : FilesEvent
    data class Failed(val reason: FailReason) : FilesEvent
    data object Busy : FilesEvent
}

/** The trash folder itself never shows in listings. */
private const val TRASH_DIR = ".EasyTrash"

class FilesViewModel(app: Application) : AndroidViewModel(app) {
    private val easy = app as EasyApp
    private val lister = FileLister()
    private val ops = FileOps()
    private val search = SearchIndex(lister)

    val volumes: StateFlow<List<Volume>> = easy.volumes.volumes
    val settings = easy.settingsStore.settings
    val favorites = easy.favorites.favorites
    val operations = easy.operations

    private val _ui = MutableStateFlow(FilesUi())
    val ui: StateFlow<FilesUi> = _ui.asStateFlow()
    private val _events = MutableSharedFlow<FilesEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<FilesEvent> = _events

    private var showHidden = false
    private var searchJob: Job? = null

    init {
        viewModelScope.launch { settings.collectLatest { showHidden = it.showHidden; reload() } }
        // Refresh the folder when an operation finishes, and leave a folder whose volume was removed.
        viewModelScope.launch { operations.state.collect { if (it?.running == false) reload() } }
        viewModelScope.launch { volumes.collect { reload() } }
    }

    fun open(dir: File) {
        _ui.update { it.copy(dir = dir, selection = emptySet(), searchOpen = false, query = "", searchResults = emptyList()) }
        reload()
    }

    fun openPath(path: String) = open(File(path))

    fun home() = _ui.update { it.copy(dir = null, result = null, selection = emptySet(), searchOpen = false) }

    /** System back: closes selection or search first, then goes up; false when already at home. */
    fun back(): Boolean {
        val s = _ui.value
        return when {
            s.selection.isNotEmpty() -> { clearSelection(); true }
            s.searchOpen -> { closeSearch(); true }
            s.dir == null -> false
            else -> {
                val root = volumeOf(s.dir)?.root
                val parent = s.dir.parentFile
                if (root == null || s.dir.absolutePath == root.absolutePath || parent == null) home() else open(parent)
                true
            }
        }
    }

    fun volumeOf(f: File): Volume? =
        volumes.value.filter { f.absolutePath == it.root.absolutePath || f.absolutePath.startsWith(it.root.absolutePath + "/") }
            .maxByOrNull { it.root.absolutePath.length }

    fun reload() {
        val dir = _ui.value.dir ?: return
        val sort = _ui.value.sort
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) {
                val v = volumeOf(dir)
                if (v == null && volumes.value.isNotEmpty()) ListResult.Missing
                else when (val res = lister.list(dir, sort, showHidden)) {
                    is ListResult.Ok -> ListResult.Ok(res.items.filterNot { it.name == TRASH_DIR })
                    else -> res
                }
            }
            if (_ui.value.dir == dir) _ui.update { s ->
                val alive = (r as? ListResult.Ok)?.items?.map { it.path }?.toSet().orEmpty()
                s.copy(result = r, selection = s.selection.intersect(alive))
            }
        }
    }

    fun setSort(sort: SortOrder) { _ui.update { it.copy(sort = sort) }; reload() }
    fun setGrid(v: Boolean) = viewModelScope.launch { easy.settingsStore.setGridView(v) }
    fun setShowHidden(v: Boolean) = viewModelScope.launch { easy.settingsStore.setShowHidden(v) }

    // Selection
    fun toggle(item: FileItem) = _ui.update { s ->
        s.copy(selection = if (item.path in s.selection) s.selection - item.path else s.selection + item.path)
    }
    fun selectAll() = _ui.update { s -> s.copy(selection = (s.result as? ListResult.Ok)?.items?.map { it.path }?.toSet().orEmpty()) }
    fun clearSelection() = _ui.update { it.copy(selection = emptySet()) }
    private fun selectedFiles() = _ui.value.selection.map { File(it) }

    // Search
    fun openSearch() = _ui.update { it.copy(searchOpen = true, selection = emptySet()) }
    fun closeSearch() { searchJob?.cancel(); _ui.update { it.copy(searchOpen = false, query = "", searchResults = emptyList(), searchRunning = false) } }
    fun setQuery(q: String) {
        _ui.update { it.copy(query = q) }
        searchJob?.cancel()
        val root = _ui.value.dir ?: return
        searchJob = viewModelScope.launch {
            delay(250)
            _ui.update { it.copy(searchResults = emptyList(), searchRunning = q.isNotBlank()) }
            val found = mutableListOf<FileItem>()
            withContext(Dispatchers.IO) {
                search.search(root, q).collect { item ->
                    found += item
                    if (found.size % 20 == 0) _ui.update { it.copy(searchResults = found.toList()) }
                }
            }
            _ui.update { it.copy(searchResults = found.toList(), searchRunning = false) }
        }
    }

    // Copy / move: pick now, paste in the folder the user opens next.
    fun startTransfer(move: Boolean) {
        _ui.update { it.copy(pending = PendingTransfer(selectedFiles(), move), selection = emptySet()) }
    }
    fun cancelTransfer() = _ui.update { it.copy(pending = null) }
    fun pasteHere() {
        val p = _ui.value.pending ?: return
        val dest = _ui.value.dir ?: return
        val started = if (p.move) operations.move(p.sources, dest) else operations.copy(p.sources, dest)
        if (started) _ui.update { it.copy(pending = null) } else _events.tryEmit(FilesEvent.Busy)
    }

    fun zipSelection() {
        val files = selectedFiles(); val dest = _ui.value.dir ?: return
        if (files.isEmpty()) return
        val base = if (files.size == 1) files[0].nameWithoutExtension else (dest.name.ifBlank { "archive" })
        if (operations.zip(files, dest, base)) clearSelection() else _events.tryEmit(FilesEvent.Busy)
    }

    fun extract(zip: File) {
        val dest = _ui.value.dir ?: zip.parentFile ?: return
        if (operations.unzip(zip, dest)) clearSelection() else _events.tryEmit(FilesEvent.Busy)
    }

    fun rename(item: FileItem, newName: String, done: (Boolean) -> Unit) = viewModelScope.launch {
        val r = withContext(Dispatchers.IO) { ops.rename(File(item.path), newName.trim()) }
        r.onFailure { e -> _events.tryEmit(FilesEvent.Failed((e as? OpFailure)?.reason ?: FailReason.IO_ERROR)) }
        done(r.isSuccess); clearSelection(); reload()
    }

    fun createFolder(name: String, done: (Boolean) -> Unit) = viewModelScope.launch {
        val dir = _ui.value.dir ?: return@launch
        val r = withContext(Dispatchers.IO) { ops.createFolder(dir, name.trim()) }
        r.onFailure { e -> _events.tryEmit(FilesEvent.Failed((e as? OpFailure)?.reason ?: FailReason.IO_ERROR)) }
        done(r.isSuccess); reload()
    }

    /** Moves the selection to the trash of each file's own volume (a rename: instant, even for big files). */
    fun trashSelection() = viewModelScope.launch {
        val files = selectedFiles()
        val trashed = withContext(Dispatchers.IO) {
            files.groupBy { volumeOf(it)?.root }.flatMap { (root, group) ->
                if (root == null) emptyList()
                else { val store = TrashStore(root); store.trash(group).map { root to it } }
            }
        }
        clearSelection(); reload()
        if (trashed.isNotEmpty()) _events.tryEmit(FilesEvent.Trashed(trashed))
        if (trashed.size < files.size) _events.tryEmit(FilesEvent.Failed(FailReason.IO_ERROR))
    }

    fun undoTrash(entries: List<Pair<File, TrashEntry>>) = viewModelScope.launch {
        val failed = withContext(Dispatchers.IO) { restoreAll(entries) }
        reload()
        if (failed > 0) _events.tryEmit(FilesEvent.Failed(FailReason.IO_ERROR))
    }

    fun toggleFavorite(path: String, isFav: Boolean) = viewModelScope.launch {
        if (isFav) easy.favorites.remove(path) else easy.favorites.add(path)
        clearSelection()
    }

    fun renameVolume(v: Volume, label: String) = viewModelScope.launch { easy.volumeLabels.setLabel(v.id, label) }

    /** Folder totals for Properties, counted off the main thread. */
    suspend fun countTree(f: File): Triple<Long, Int, Int> = withContext(Dispatchers.IO) {
        var bytes = 0L; var files = 0; var dirs = 0
        f.walkTopDown().onEnter { it.canRead() }.forEach { if (it.isFile) { bytes += it.length(); files++ } else if (it != f) dirs++ }
        Triple(bytes, files, dirs)
    }

    companion object {
        val QUICK_DIRS = listOf(
            Environment.DIRECTORY_DOWNLOADS, Environment.DIRECTORY_DCIM, Environment.DIRECTORY_PICTURES,
            Environment.DIRECTORY_DOCUMENTS, Environment.DIRECTORY_MUSIC, Environment.DIRECTORY_MOVIES,
        )
    }
}
