package com.dellanio.easyfileexplorer.ui.live

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dellanio.easyfileexplorer.data.find.MediaEntry
import com.dellanio.easyfileexplorer.data.find.MediaQueries
import com.dellanio.easyfileexplorer.data.find.VolumeFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Every photo and video, newest first, loaded a page at a time as the bubbles scroll. */
class LiveViewModel(app: Application) : AndroidViewModel(app) {
    private val _items = MutableStateFlow<List<MediaEntry>>(emptyList())
    val items: StateFlow<List<MediaEntry>> = _items.asStateFlow()
    private val _filter = MutableStateFlow(VolumeFilter.ALL)
    val filter: StateFlow<VolumeFilter> = _filter.asStateFlow()
    private val _loaded = MutableStateFlow(false)
    /** True once the first page has arrived (it may be empty). */
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private var loading = false
    private var end = false
    private var generation = 0

    init { loadMore() }

    fun setFilter(f: VolumeFilter) {
        if (f == _filter.value) return
        _filter.value = f; generation++; _items.value = emptyList(); end = false; loading = false; _loaded.value = false
        loadMore()
    }

    fun loadMore() {
        if (loading || end) return
        loading = true
        val gen = generation; val offset = _items.value.size; val f = _filter.value
        viewModelScope.launch {
            val page = withContext(Dispatchers.IO) { MediaQueries.media(getApplication(), offset, PAGE, f) }
            if (gen != generation) return@launch
            _items.value = _items.value + page
            if (page.size < PAGE) end = true
            loading = false; _loaded.value = true
        }
    }

    companion object { const val PAGE = 120 }
}
