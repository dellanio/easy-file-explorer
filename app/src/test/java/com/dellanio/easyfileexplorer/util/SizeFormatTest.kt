package com.dellanio.easyfileexplorer.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class SizeFormatTest {
    @Test fun zeroBytes() = assertEquals("0 B", formatSize(0, Locale.US))
    @Test fun bytesBelowOneKb() = assertEquals("999 B", formatSize(999, Locale.US))
    @Test fun decimalKilobytes() = assertEquals("1.5 KB", formatSize(1536, Locale.US))
    @Test fun largeGigabytesInPortugueseUseNoDecimals() = assertEquals("165 GB", formatSize(165_000_000_000, Locale.forLanguageTag("pt-BR")))
    @Test fun portugueseUsesCommaDecimal() = assertEquals("2,4 MB", formatSize(2_400_000, Locale.forLanguageTag("pt-BR")))
    @Test fun terabytes() = assertEquals("1.2 TB", formatSize(1_200_000_000_000, Locale.US))
    @Test fun splitGivesNumberAndUnit() = assertEquals("165" to "GB", splitSize(165_000_000_000, Locale.US))
}
