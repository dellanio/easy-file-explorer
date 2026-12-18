package com.dellanio.easyfileexplorer.util

import org.junit.Assert.assertEquals
import org.junit.Test

/** StorageStatsManager reports the primary total as a power of two in GiB; Settings shows it as "256 GB". */
class StorageSizeTest {
    private val gib = 1L shl 30

    @Test fun powerOfTwoGibBecomesMarketingGb() = assertEquals(256_000_000_000L, StorageSize.advertisedTotal(256 * gib))
    @Test fun smallerCards() = assertEquals(128_000_000_000L, StorageSize.advertisedTotal(128 * gib))
    @Test fun terabyte() = assertEquals(1_024_000_000_000L, StorageSize.advertisedTotal(1024 * gib))
    @Test fun nonPowerOfTwoIsUntouched() = assertEquals(222_000_000_000L, StorageSize.advertisedTotal(222_000_000_000L))
    @Test fun zeroStaysZero() = assertEquals(0L, StorageSize.advertisedTotal(0))
}
