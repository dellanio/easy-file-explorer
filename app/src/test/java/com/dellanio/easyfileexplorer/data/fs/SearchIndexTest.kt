package com.dellanio.easyfileexplorer.data.fs

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SearchIndexTest {
    @get:Rule val tmp = TemporaryFolder()
    private fun file(rel: String) = File(tmp.root, rel).apply { parentFile!!.mkdirs(); writeText("x") }

    @Test fun findsByNameIgnoringCaseAndAccents() = runTest {
        file("Fotos/Férias Natal.jpg"); file("docs/ferias-plano.pdf"); file("docs/outro.txt")
        val found = SearchIndex().search(tmp.root, "FERIAS").toList().map { it.name }.sorted()
        assertEquals(listOf("Férias Natal.jpg", "ferias-plano.pdf"), found)
    }

    @Test fun matchesFoldersToo() = runTest {
        File(tmp.root, "Viagem/2026").mkdirs()
        assertEquals(listOf("Viagem"), SearchIndex().search(tmp.root, "viag").toList().map { it.name })
    }

    @Test fun skipsHiddenFoldersAndRespectsLimit() = runTest {
        file(".thumbnails/match1.jpg")
        repeat(5) { file("m/match$it.txt") }
        val found = SearchIndex().search(tmp.root, "match", limit = 3).toList()
        assertEquals(3, found.size)
        assertEquals(true, found.none { it.path.contains(".thumbnails") })
    }

    @Test fun blankQueryFindsNothing() = runTest {
        file("a.txt")
        assertEquals(0, SearchIndex().search(tmp.root, "  ").toList().size)
    }
}
