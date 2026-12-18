package com.dellanio.easyfileexplorer.ui.files

import com.dellanio.easyfileexplorer.data.storage.Volume

/** The Files home shows two blocks: internal storage, and every removable volume (microSD, USB drive). */
data class VolumeBlocks(val internal: Volume?, val external: List<Volume>) {
    companion object {
        fun of(volumes: List<Volume>) = VolumeBlocks(
            internal = volumes.firstOrNull { !it.removable },
            external = volumes.filter { it.removable },
        )
    }
}
