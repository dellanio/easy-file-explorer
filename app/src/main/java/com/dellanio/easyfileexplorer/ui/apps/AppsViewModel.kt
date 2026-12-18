package com.dellanio.easyfileexplorer.ui.apps

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dellanio.easyfileexplorer.data.apps.AppInfo
import com.dellanio.easyfileexplorer.data.apps.AppList
import com.dellanio.easyfileexplorer.data.apps.AppRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class AppsState(
    val loading: Boolean = true,
    val all: List<AppInfo> = emptyList(),
    val showSystem: Boolean = false,
    val usageAccess: Boolean = false,
) {
    val shown: List<AppInfo> get() = AppList.arrange(all, showSystem)
}

class AppsViewModel(app: Application) : AndroidViewModel(app) {
    val repo = AppRepository(app)
    private val _state = MutableStateFlow(AppsState())
    val state: StateFlow<AppsState> = _state.asStateFlow()

    /** Reloads on every return to the screen: an uninstall or a new usage grant changes the list. */
    fun refresh() = viewModelScope.launch {
        val access = repo.hasUsageAccess()
        if (_state.value.all.isEmpty()) _state.value = _state.value.copy(loading = true)
        val apps = withContext(Dispatchers.IO) { repo.load() }
        _state.value = _state.value.copy(loading = false, all = apps, usageAccess = access)
    }

    fun setShowSystem(show: Boolean) { _state.value = _state.value.copy(showSystem = show) }

    fun saveApk(app: AppInfo, done: (File?) -> Unit) = viewModelScope.launch {
        done(withContext(Dispatchers.IO) { repo.saveApk(app) })
    }
}
