package com.dellanio.easyfileexplorer.data.trash

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class RestoreAllTest {
    private fun entry(id: String) = TrashEntry(id, "/s/$id", 0L, 1L, false)

    @Test fun countsEveryRestoreThatFailed() {
        val root = File("/s")
        val failed = restoreAll(listOf(root to entry("a"), root to entry("b"), root to entry("c"))) { _, e ->
            if (e.id == "b") Result.failure(IllegalStateException("payload missing")) else Result.success(File(e.originalPath))
        }
        assertEquals(1, failed)
    }

    @Test fun anExceptionCountsAsAFailureAndTheRestStillRun() {
        val root = File("/s"); var ran = 0
        val failed = restoreAll(listOf(root to entry("a"), root to entry("b"))) { _, e -> ran++; if (e.id == "a") error("boom") else Result.success(File(e.originalPath)) }
        assertEquals(1, failed); assertEquals(2, ran)
    }
}
