package com.dellanio.easyfileexplorer.ui.files

import com.dellanio.easyfileexplorer.data.storage.Volume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class VolumeBlocksTest {
    private fun v(id: String, removable: Boolean) = Volume(id, File("/storage/$id"), id, removable, 100, 50)

    @Test fun onlyInternal() {
        val b = VolumeBlocks.of(listOf(v("primary", false)))
        assertEquals("primary", b.internal?.id)
        assertEquals(emptyList<Volume>(), b.external)
    }

    @Test fun cardAndPenDriveAreBothExternal() {
        val b = VolumeBlocks.of(listOf(v("ABCD-1234", true), v("primary", false), v("EF01-5678", true)))
        assertEquals("primary", b.internal?.id)
        assertEquals(listOf("ABCD-1234", "EF01-5678"), b.external.map { it.id })
    }

    @Test fun noVolumesYet() {
        val b = VolumeBlocks.of(emptyList())
        assertNull(b.internal)
        assertEquals(emptyList<Volume>(), b.external)
    }
}
