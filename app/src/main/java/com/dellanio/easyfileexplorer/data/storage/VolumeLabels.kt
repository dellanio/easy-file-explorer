package com.dellanio.easyfileexplorer.data.storage

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.labelStore by preferencesDataStore(name = "volume_labels")

/** Names the user gave to volumes ("microSD"), remembered by volume id. */
class VolumeLabels(private val context: Context) {
    val labels: Flow<Map<String, String>> = context.labelStore.data.map { p ->
        p.asMap().entries.associate { (k, v) -> k.name to v.toString() }
    }

    suspend fun setLabel(volumeId: String, label: String) {
        context.labelStore.edit { p ->
            val key = stringPreferencesKey(volumeId)
            if (label.isBlank()) p.remove(key) else p[key] = label.trim().take(40)
        }
    }
}
