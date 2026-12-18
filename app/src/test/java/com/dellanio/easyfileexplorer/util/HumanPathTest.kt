package com.dellanio.easyfileexplorer.util

import org.junit.Assert.assertEquals
import org.junit.Test

class HumanPathTest {
    private val roots = listOf("/storage/emulated/0" to "Internal", "/storage/1234-5678" to "SD card")

    @Test fun volumeRootBecomesItsNameAndFoldersAreJoined() {
        assertEquals("Internal › Download", humanPath("/storage/emulated/0/Download", roots))
        assertEquals("SD card › DCIM › Camera", humanPath("/storage/1234-5678/DCIM/Camera", roots))
        assertEquals("Internal", humanPath("/storage/emulated/0", roots))
    }

    @Test fun appMediaFolderShowsTheAppsOwnFolders() {
        assertEquals("Internal › WhatsApp › Media", humanPath("/storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media", roots))
    }

    @Test fun pathOutsideKnownVolumesIsUnchanged() {
        assertEquals("/data/local/tmp", humanPath("/data/local/tmp", roots))
    }

    @Test fun similarPrefixIsNotAVolume() {
        assertEquals("/storage/emulated/01/x", humanPath("/storage/emulated/01/x", roots))
    }
}
