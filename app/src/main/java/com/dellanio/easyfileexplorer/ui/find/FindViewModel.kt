package com.dellanio.easyfileexplorer.ui.find

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dellanio.easyfileexplorer.EasyApp
import com.dellanio.easyfileexplorer.data.find.DownloadPlaces
import com.dellanio.easyfileexplorer.data.find.IndexedFile
import com.dellanio.easyfileexplorer.data.find.MediaQueries
import com.dellanio.easyfileexplorer.data.find.NameIndex
import com.dellanio.easyfileexplorer.data.find.PlaceInfo
import com.dellanio.easyfileexplorer.data.find.uncounted
import com.dellanio.easyfileexplorer.data.find.withCounted
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Search tab: where downloads land, what was added lately, and a name search over the whole disk. */
@OptIn(FlowPreview::class)
class FindViewModel(app: Application) : AndroidViewModel(app) {
    private val easy = app as EasyApp

    private val _places = MutableStateFlow<List<PlaceInfo>?>(null)
    val places: StateFlow<List<PlaceInfo>?> = _places.asStateFlow()
    private val _recent = MutableStateFlow<List<IndexedFile>>(emptyList())
    val recent: StateFlow<List<IndexedFile>> = _recent.asStateFlow()
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()
    private val _results = MutableStateFlow<List<IndexedFile>?>(null)
    /** null while nothing is typed. */
    val results: StateFlow<List<IndexedFile>?> = _results.asStateFlow()
    private val _searching = MutableStateFlow(false)
    val searching: StateFlow<Boolean> = _searching.asStateFlow()

    /** Loaded once in the background as soon as the tab opens, so typing finds things at once. */
    private val index: Deferred<NameIndex> = viewModelScope.async(Dispatchers.IO) { MediaQueries.nameIndex(app) }

    init {
        viewModelScope.launch {
            easy.volumes.volumes.filter { it.isNotEmpty() }.distinctUntilChanged().collectLatest { refresh() }
        }
        viewModelScope.launch {
            _query.debounce(250).distinctUntilChanged().collectLatest { q ->
                if (q.isBlank()) { _results.value = null; return@collectLatest }
                _searching.value = true
                _results.value = withContext(Dispatchers.Default) { index.await().find(q) }
                _searching.value = false
            }
        }
    }

    fun setQuery(q: String) { _query.value = q }

    fun refresh() = viewModelScope.launch {
        val vols = easy.volumes.volumes.value
        val internal = vols.firstOrNull { !it.removable }?.root ?: return@launch
        withContext(Dispatchers.IO) {
            // Show the places at once; counting a big WhatsApp folder takes seconds, so each count fills in when ready.
            val found = DownloadPlaces.existing(internal, vols.filter { it.removable }.map { it.root })
            _places.value = found.uncounted()
            _recent.value = MediaQueries.recent(getApplication())
            found.forEach { p -> val info = MediaQueries.placeInfo(p); _places.value = _places.value.orEmpty().withCounted(info) }
        }
    }
}
