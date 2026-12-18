package com.dellanio.easyfileexplorer.data.clean

import android.content.Context
import com.dellanio.easyfileexplorer.util.PackageCompat
import com.dellanio.easyfileexplorer.data.storage.VolumeRepository
import com.dellanio.easyfileexplorer.data.trash.TrashStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CleanState(
    val analyzing: Boolean = false,
    val analyzed: Boolean = false,
    val estimate: Long = 0,
    val groups: Map<CleanGroup, List<Candidate>> = emptyMap(),
)

/** App-wide cleaner: one analysis shared by the cockpit's "Free up" card and the Clean tab. */
class CleanRepository(private val context: Context, private val volumes: VolumeRepository) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(CleanState())
    val state: StateFlow<CleanState> = _state.asStateFlow()
    private var cleaner: Cleaner? = null
    private var job: Job? = null

    private val installed = object : InstalledPackages {
        override fun versionOf(pkg: String): Long? = runCatching {
            PackageCompat.packageInfo(context.packageManager, pkg).longVersionCode
        }.getOrNull()
    }

    private fun readApk(f: java.io.File): ApkInfo? =
        PackageCompat.archiveInfo(context.packageManager, f.path)?.let { ApkInfo(it.packageName, it.longVersionCode) }

    private val cache = CleanCache(java.io.File(context.filesDir, "scans"))

    /**
     * Uses the last analysis while it is under a day old and the same volumes are mounted; otherwise
     * walks the volumes again. [force] always walks (the user asked to analyze again).
     */
    fun analyze(force: Boolean = false) {
        if (job?.isActive == true) return
        job = scope.launch {
            _state.value = _state.value.copy(analyzing = true)
            val roots = volumes.volumes.value.map { it.root }
            val c = Cleaner(roots, installed, ::readApk)
            val cached = if (force) null else cache.load()
            if (cached != null && cached.isFresh(System.currentTimeMillis(), roots.map { it.path })) {
                c.restore(cached)
            } else {
                c.analyze { !isActive }
                if (!isActive) return@launch
                runCatching { cache.save(c.snapshot()) }
            }
            cleaner = c
            publish(c)
        }
    }

    suspend fun remove(chosen: List<Candidate>, permanent: Boolean): Int = withContext(Dispatchers.IO) {
        val c = cleaner ?: return@withContext 0
        val n = c.remove(chosen, permanent)
        runCatching { cache.save(c.snapshot()) }
        publish(c); n
    }

    private fun publish(c: Cleaner) {
        _state.value = CleanState(false, true, c.estimate(), CleanGroup.entries.associateWith { c.candidates(it) })
    }

    /** Trash of every mounted volume, newest first, with its volume root. */
    suspend fun trashEntries() = withContext(Dispatchers.IO) {
        volumes.volumes.value.flatMap { v -> TrashStore(v.root).list().map { v.root to it } }.sortedByDescending { it.second.deletedAt }
    }

    suspend fun purgeTrash(days: Int) = withContext(Dispatchers.IO) {
        volumes.volumes.value.sumOf { runCatching { TrashStore(it.root).purgeOlderThan(days) }.getOrDefault(0) }
    }
}
