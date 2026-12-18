package com.dellanio.easyfileexplorer.data.find

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchExtrasTest {
    @Test fun otherAppsTrashFoldersAreNotSearchable() {
        assertTrue(SearchNoise.isTrash("/s/Android/.Trash/com.sec.android.gallery3d/x/DCIM/Camera/v.mp4"))
        assertTrue(SearchNoise.isTrash("/s/DCIM/Camera/.trashed-1767225600-IMG_1.jpg"))
        assertTrue(SearchNoise.isTrash("/s/.Trash-1000/files/a.pdf"))
        assertTrue(SearchNoise.isTrash("/s/Pictures/.recycle/a.jpg"))
        assertTrue(SearchNoise.isTrash("/s/.RecycleBin/a.jpg"))
        assertFalse(SearchNoise.isTrash("/s/Download/Trash talk.pdf"))
        assertFalse(SearchNoise.isTrash("/s/Documents/trash/notes.txt"))
        assertFalse(SearchNoise.isTrash("/s/.hidden/notes.txt"))
    }

    @Test fun searchReportsTheTotalBeyondTheLimit() {
        val idx = NameIndex((1..250).map { IndexedFile("/s/v$it.mp4", "v$it.mp4", 1, it.toLong()) })
        val r = idx.search("v", SearchFilter(), 0, limit = 200)
        assertEquals(200, r.items.size)
        assertEquals(250, r.total)
        assertEquals("v250.mp4", r.items.first().name)
    }
}
