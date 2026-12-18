package com.dellanio.easyfileexplorer.data.device

import android.content.Context
import android.provider.MediaStore
import com.dellanio.easyfileexplorer.data.fs.Category
import com.dellanio.easyfileexplorer.util.categoryOf

/**
 * Bytes per category, summed from MediaStore.Files (fast: no disk walk) for every external volume
 * MediaStore knows, internal and microSD. Keyed by MediaStore volume name ("external_primary", uuid).
 */
class CategoryUsage(private val context: Context) {
    fun query(): Map<String, Map<Category, Long>> =
        MediaStore.getExternalVolumeNames(context).associateWith { queryVolume(it) }

    fun queryVolume(volumeName: String): Map<Category, Long> {
        val totals = mutableMapOf<Category, Long>()
        val uri = MediaStore.Files.getContentUri(volumeName)
        val cols = arrayOf(MediaStore.Files.FileColumns.DISPLAY_NAME, MediaStore.Files.FileColumns.MIME_TYPE, MediaStore.Files.FileColumns.SIZE)
        val where = "${MediaStore.Files.FileColumns.SIZE} > 0"
        runCatching {
            context.contentResolver.query(uri, cols, where, null, null)?.use { c ->
                val iName = c.getColumnIndexOrThrow(cols[0]); val iMime = c.getColumnIndexOrThrow(cols[1]); val iSize = c.getColumnIndexOrThrow(cols[2])
                while (c.moveToNext()) {
                    val cat = categoryOf(c.getString(iName) ?: "", c.getString(iMime))
                    totals[cat] = (totals[cat] ?: 0L) + c.getLong(iSize)
                }
            }
        }
        return totals
    }
}
