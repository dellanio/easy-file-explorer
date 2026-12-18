package com.dellanio.easyfileexplorer.data.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dellanio.easyfileexplorer.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class Settings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val showHidden: Boolean = false,
    val gridView: Boolean = false,
    val trashRetentionDays: Int = 30,
    val confirmPermanentDelete: Boolean = true,
)

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsStore(private val context: Context) {
    private object K {
        val theme = stringPreferencesKey("theme")
        val hidden = booleanPreferencesKey("show_hidden")
        val grid = booleanPreferencesKey("grid_view")
        val retention = intPreferencesKey("trash_retention_days")
        val confirm = booleanPreferencesKey("confirm_permanent_delete")
    }

    val settings: Flow<Settings> = context.dataStore.data.map { p -> p.toSettings() }

    private fun Preferences.toSettings() = Settings(
        themeMode = this[K.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
        showHidden = this[K.hidden] ?: false,
        gridView = this[K.grid] ?: false,
        trashRetentionDays = this[K.retention] ?: 30,
        confirmPermanentDelete = this[K.confirm] ?: true,
    )

    suspend fun setThemeMode(v: ThemeMode) = context.dataStore.edit { it[K.theme] = v.name }
    suspend fun setShowHidden(v: Boolean) = context.dataStore.edit { it[K.hidden] = v }
    suspend fun setGridView(v: Boolean) = context.dataStore.edit { it[K.grid] = v }
    suspend fun setTrashRetentionDays(v: Int) = context.dataStore.edit { it[K.retention] = v.coerceIn(1, 365) }
    suspend fun setConfirmPermanentDelete(v: Boolean) = context.dataStore.edit { it[K.confirm] = v }
}
