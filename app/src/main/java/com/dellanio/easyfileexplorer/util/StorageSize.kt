package com.dellanio.easyfileexplorer.util

object StorageSize {
    private const val GIB = 1L shl 30

    /**
     * Android's StorageStatsManager.getTotalBytes() rounds the primary volume up to a power of two in
     * GiB (256 GiB = 274.9 GB), while Settings › Storage and the box say "256 GB". Converts such a
     * value to the advertised decimal size; anything else is returned as is.
     */
    fun advertisedTotal(bytes: Long): Long {
        if (bytes <= 0 || bytes % GIB != 0L) return bytes
        val gib = bytes / GIB
        return if (gib and (gib - 1) == 0L) gib * 1_000_000_000L else bytes
    }
}
