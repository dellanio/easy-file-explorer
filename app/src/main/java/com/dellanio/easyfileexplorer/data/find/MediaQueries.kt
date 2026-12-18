package com.dellanio.easyfileexplorer.data.find

import android.content.ContentResolver
import android.content.Context
import android.os.Bundle
import android.provider.MediaStore
import com.dellanio.easyfileexplorer.util.categoryOf
import java.io.File

enum class VolumeFilter { ALL, INTERNAL, EXTERNAL }

data class MediaEntry(val path: String, val isVideo: Boolean, val modified: Long)

/** A download place and how many files it holds; [files] is null while they are still being counted. */
data class PlaceInfo(val place: Place, val files: Int?, val newest: Long)

/** The places to show at once, before their files are counted. */
fun List<Place>.uncounted(): List<PlaceInfo> = map { PlaceInfo(it, null, 0L) }

/** Puts a finished count in its place's row, keeping the order of the list. */
fun List<PlaceInfo>.withCounted(info: PlaceInfo): List<PlaceInfo> = map { if (it.place.folder == info.place.folder) info else it }

/**
 * Reads from MediaStore, Android's index of every file on shared storage (all volumes): photos and
 * videos for Live mode, file names for the search box and the newest files for "Recently added".
 */
object MediaQueries {
    private val files = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
    private const val PRIMARY = "external_primary"

    private fun notTrash() = "${MediaStore.MediaColumns.DATA} NOT LIKE '%/.EasyTrash/%'"

    /** One page of photos and videos, newest first. */
    fun media(context: Context, offset: Int, limit: Int, filter: VolumeFilter): List<MediaEntry> {
        val sel = StringBuilder("${MediaStore.Files.FileColumns.MEDIA_TYPE} IN (?, ?) AND ${notTrash()}")
        val args = arrayListOf(MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(), MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString())
        when (filter) {
            VolumeFilter.ALL -> Unit
            VolumeFilter.INTERNAL -> { sel.append(" AND ${MediaStore.MediaColumns.VOLUME_NAME} = ?"); args += PRIMARY }
            VolumeFilter.EXTERNAL -> { sel.append(" AND ${MediaStore.MediaColumns.VOLUME_NAME} != ?"); args += PRIMARY }
        }
        val q = Bundle().apply {
            putString(ContentResolver.QUERY_ARG_SQL_SELECTION, sel.toString())
            putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, args.toTypedArray())
            putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER, "${MediaStore.MediaColumns.DATE_MODIFIED} DESC")
            putInt(ContentResolver.QUERY_ARG_LIMIT, limit)
            putInt(ContentResolver.QUERY_ARG_OFFSET, offset)
        }
        val proj = arrayOf(MediaStore.MediaColumns.DATA, MediaStore.Files.FileColumns.MEDIA_TYPE, MediaStore.MediaColumns.DATE_MODIFIED)
        val out = ArrayList<MediaEntry>(limit)
        runCatching {
            context.contentResolver.query(files, proj, q, null)?.use { c ->
                while (c.moveToNext()) {
                    val path = c.getString(0) ?: continue
                    out += MediaEntry(path, c.getInt(1) == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO, c.getLong(2) * 1000)
                }
            }
        }
        return out
    }

    /** Every file name MediaStore knows, for the search box. Folders are left out. */
    fun nameIndex(context: Context, max: Int = 500_000): NameIndex {
        val proj = arrayOf(MediaStore.MediaColumns.DATA, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.SIZE, MediaStore.MediaColumns.DATE_MODIFIED, MediaStore.MediaColumns.MIME_TYPE)
        val sel = "${MediaStore.MediaColumns.MIME_TYPE} IS NOT NULL AND ${notTrash()}"
        val out = ArrayList<IndexedFile>()
        runCatching {
            context.contentResolver.query(files, proj, sel, null, null)?.use { c ->
                while (c.moveToNext() && out.size < max) {
                    val path = c.getString(0) ?: continue
                    if (SearchNoise.isTrash(path)) continue
                    val name = c.getString(1) ?: File(path).name
                    out += IndexedFile(path, name, c.getLong(2), c.getLong(3) * 1000, categoryOf(name, c.getString(4)))
                }
            }
        }
        return NameIndex(out)
    }

    /** The newest files added to the phone, wherever they went. */
    fun recent(context: Context, limit: Int = 50): List<IndexedFile> {
        val proj = arrayOf(MediaStore.MediaColumns.DATA, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.SIZE, MediaStore.MediaColumns.DATE_ADDED)
        val q = Bundle().apply {
            putString(ContentResolver.QUERY_ARG_SQL_SELECTION, "${MediaStore.MediaColumns.MIME_TYPE} IS NOT NULL AND ${notTrash()} AND ${MediaStore.MediaColumns.DISPLAY_NAME} NOT LIKE '.%'")
            putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER, "${MediaStore.MediaColumns.DATE_ADDED} DESC")
            putInt(ContentResolver.QUERY_ARG_LIMIT, limit * 4) // room for the app files filtered out below
        }
        val out = ArrayList<IndexedFile>()
        runCatching {
            context.contentResolver.query(files, proj, q, null)?.use { c ->
                while (c.moveToNext()) {
                    val path = c.getString(0) ?: continue
                    if (RecentNoise.isNoise(path)) continue
                    out += IndexedFile(path, c.getString(1) ?: File(path).name, c.getLong(2), c.getLong(3) * 1000)
                    if (out.size == limit) break
                }
            }
        }
        return out
    }

    /** How many files a place holds (three levels deep, like WhatsApp's Media/<type>/<file>) and its newest one. */
    fun placeInfo(p: Place): PlaceInfo {
        var n = 0; var newest = 0L
        p.folder.walkTopDown().maxDepth(3).filter { it.isFile && !it.name.startsWith(".") }.forEach { n++; if (it.lastModified() > newest) newest = it.lastModified() }
        return PlaceInfo(p, n, newest)
    }
}
