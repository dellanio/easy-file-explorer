package com.dellanio.easyfileexplorer.data.scan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UsageTreeTest {
    private val b = DirNode("/v/a/b", 3_000_000, 2, emptyList())
    private val a = DirNode("/v/a", 5_000_000, 5, listOf(b))
    private val root = DirNode("/v", 9_000_000, 9, listOf(a))

    @Test fun findsNestedNode() = assertEquals(b, UsageTree.find(root, "/v/a/b"))
    @Test fun findsRoot() = assertEquals(root, UsageTree.find(root, "/v"))
    @Test fun unknownPathIsNull() = assertNull(UsageTree.find(root, "/v/zzz"))
    @Test fun restIsWhatChildrenDoNotCover() = assertEquals(2_000_000L, UsageTree.rest(a))
    @Test fun restNeverNegative() = assertEquals(0L, UsageTree.rest(DirNode("/x", 1, 1, listOf(DirNode("/x/y", 5, 1, emptyList())))))
    @Test fun pathFromRoot() = assertEquals(listOf(root, a, b), UsageTree.pathTo(root, "/v/a/b"))
}
