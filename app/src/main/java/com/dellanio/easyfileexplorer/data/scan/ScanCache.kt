package com.dellanio.easyfileexplorer.data.scan

import kotlinx.serialization.json.Json
import java.io.File

/** Last scan per volume, as JSON files in the app's private storage. */
class ScanCache(private val dir: File) {
    private val json = Json { ignoreUnknownKeys = true }

    private fun fileFor(volumeId: String): File {
        val safe = volumeId.replace(Regex("[^A-Za-z0-9_-]"), "_").take(40)
        return File(dir, "scan-$safe-${volumeId.hashCode().toUInt().toString(16)}.json")
    }

    fun load(volumeId: String): ScanResult? {
        val f = fileFor(volumeId)
        if (!f.exists()) return null
        return runCatching { json.decodeFromString(ScanResult.serializer(), f.readText()) }.getOrNull()
    }

    fun save(volumeId: String, result: ScanResult) {
        dir.mkdirs()
        val f = fileFor(volumeId)
        val tmp = File(dir, f.name + ".tmp")
        tmp.writeText(json.encodeToString(ScanResult.serializer(), result))
        if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f) }
    }

    companion object {
        const val DAY_MS = 24L * 60 * 60 * 1000
        fun isStale(result: ScanResult, now: Long, maxAgeMs: Long = DAY_MS): Boolean = now - result.scannedAt > maxAgeMs
    }
}
