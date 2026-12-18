package com.dellanio.easyfileexplorer.data.find

import org.junit.Assert.assertEquals
import org.junit.Test

class NameIndexTest {
    private val idx = NameIndex(listOf(
        IndexedFile("/s/Download/Relatório Final.pdf", "Relatório Final.pdf", 300, 10),
        IndexedFile("/s/Docs/relatorio-old.pdf", "relatorio-old.pdf", 100, 30),
        IndexedFile("/s/Docs/meu relatorio.docx", "meu relatorio.docx", 500, 20),
        IndexedFile("/s/DCIM/IMG_0001.jpg", "IMG_0001.jpg", 999, 40),
    ))

    @Test fun accentAndCaseInsensitivePrefixFirstThenNewest() =
        assertEquals(listOf("relatorio-old.pdf", "Relatório Final.pdf", "meu relatorio.docx"), idx.find("RELATORIO").map { it.name })

    @Test fun everyWordMustMatch() = assertEquals(listOf("Relatório Final.pdf"), idx.find("final relat").map { it.name })

    @Test fun blankFindsNothing() = assertEquals(emptyList<IndexedFile>(), idx.find("   "))

    @Test fun limitIsRespected() = assertEquals(1, idx.find("r", limit = 1).size)
}
