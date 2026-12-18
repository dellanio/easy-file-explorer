package com.dellanio.easyfileexplorer.data.storage

import java.io.File

/** A mounted storage volume. [id] is "primary" for internal storage, else the volume UUID. */
data class Volume(
    val id: String,
    val root: File,
    val label: String,
    val removable: Boolean,
    val totalBytes: Long,
    val freeBytes: Long,
) {
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0)
    val usedFraction: Float get() = if (totalBytes > 0) usedBytes.toFloat() / totalBytes else 0f
}
