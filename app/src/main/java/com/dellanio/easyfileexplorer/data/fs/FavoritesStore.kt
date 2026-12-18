package com.dellanio.easyfileexplorer.data.fs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.favStore by preferencesDataStore(name = "favorites")

class FavoritesStore(private val context: Context) {
    private val key = stringSetPreferencesKey("paths")
    val favorites: Flow<List<String>> = context.favStore.data.map { (it[key] ?: emptySet()).sortedBy { p -> p.substringAfterLast('/').lowercase() } }
    suspend fun add(path: String) = context.favStore.edit { it[key] = (it[key] ?: emptySet()) + path }
    suspend fun remove(path: String) = context.favStore.edit { it[key] = (it[key] ?: emptySet()) - path }
}
