package com.dellanio.easyfileexplorer.ui.clean

import com.dellanio.easyfileexplorer.data.clean.Candidate
import com.dellanio.easyfileexplorer.data.clean.CleanGroup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * What the user picked in the group under review. Starting the same group again (the screen is
 * recreated on rotation, theme or language change) keeps their choices; only another group, or a
 * finished removal, goes back to the default.
 */
class ReviewSelection {
    private val _picked = MutableStateFlow<Set<String>>(emptySet())
    val picked: StateFlow<Set<String>> = _picked.asStateFlow()
    private var current: CleanGroup? = null

    /** Default: everything but the kept copy of duplicates; large files and old downloads start unselected. */
    fun start(group: CleanGroup, list: List<Candidate>) {
        if (group == current) return
        current = group
        _picked.value = if (group == CleanGroup.LARGE_FILES || group == CleanGroup.OLD_DOWNLOADS) emptySet() else list.filterNot { it.keep }.map { it.path }.toSet()
    }

    fun toggle(path: String) { _picked.value = _picked.value.let { if (path in it) it - path else it + path } }

    fun selectAll(list: List<Candidate>, all: Boolean) {
        _picked.value = if (all) list.filterNot { it.keep }.map { it.path }.toSet() else emptySet()
    }

    fun finish() { current = null; _picked.value = emptySet() }
}
