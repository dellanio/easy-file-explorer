package com.dellanio.easyfileexplorer.data.trash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TrashBatchTest {
    @get:Rule val tmp = TemporaryFolder()
    private fun store() = TrashStore(tmp.root, { 1_000L })

    @Test fun manyFilesAreAllRecordedAndProgressIsReported() {
        val files = (1..300).map { File(tmp.root, "w/f$it.jpg").apply { parentFile!!.mkdirs(); writeText("x") } }
        val seen = ArrayList<Int>()
        val added = store().trash(files) { seen += it }
        assertEquals(300, added.size)
        assertEquals(300, store().list().size)
        assertEquals(300, seen.last())
        assertEquals(seen.sorted(), seen)
    }

    @Test fun aPayloadMissingFromTheIndexIsListedAsRecovered() {
        val s = store()
        s.trash(listOf(File(tmp.root, "a.txt").apply { writeText("a") }))
        File(tmp.root, ".EasyTrash/orphan1234").writeText("lost")   // moved, then the app died before the index was written
        val list = s.list()
        assertEquals(2, list.size)
        val orphan = list.single { it.id == "orphan1234" }
        assertTrue(orphan.originalPath.endsWith("Recovered from trash" + File.separator + "orphan1234"))
        assertEquals(4L, orphan.size)
    }
}
