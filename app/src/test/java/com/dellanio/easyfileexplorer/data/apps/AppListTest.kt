package com.dellanio.easyfileexplorer.data.apps

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AppListTest {
    @get:Rule val tmp = TemporaryFolder()
    private fun app(pkg: String, label: String, system: Boolean = false, app: Long = 0, data: Long = 0, cache: Long = 0) =
        AppInfo(pkg, label, "1.0", system, "/data/app/$pkg/base.apk", 0, AppSizes(app, data, cache))

    @Test fun userAppsLargestFirstSystemHiddenByDefault() {
        val list = listOf(app("a", "Alpha", app = 10), app("b", "Beta", app = 50, data = 20), app("s", "System", system = true, app = 999))
        assertEquals(listOf("b", "a"), AppList.arrange(list, showSystem = false).map { it.packageName })
        assertEquals(listOf("s", "b", "a"), AppList.arrange(list, showSystem = true).map { it.packageName })
    }

    @Test fun withoutSizesAppsAreAlphabetical() {
        val list = listOf(app("z", "zeta"), app("a", "Ápice"), app("m", "Meta"))
        assertEquals(listOf("Ápice", "Meta", "zeta"), AppList.arrange(list.map { it.copy(sizes = null) }, showSystem = false).map { it.label })
    }

    @Test fun totalAddsAppDataAndCache() = assertEquals(35L, AppSizes(10, 20, 5).total)

    @Test fun exportNameIsSafeForAnyFileSystem() {
        assertEquals("WhatsApp Business_2.26.1.apk", AppList.exportName("WhatsApp Business", "2.26.1"))
        assertEquals("A_B_C_1.0.apk", AppList.exportName("A/B:C", "1.0"))
        assertEquals("app_unknown.apk", AppList.exportName("  ", null))
    }

    @Test fun exportNeverOverwrites() {
        val dir = tmp.newFolder("out")
        File(dir, "X_1.apk").writeText("old")
        assertEquals(File(dir, "X_1 (1).apk"), AppList.target(dir, "X_1.apk"))
        assertEquals(File(dir, "Y_1.apk"), AppList.target(dir, "Y_1.apk"))
    }
}

class SafeCopyTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun copyLeavesNoPartialFileOnFailure() {
        val dir = tmp.newFolder("d")
        val out = File(dir, "x.apk")
        val ok = AppList.copySafely(File(dir, "missing.apk"), out)
        assertEquals(false, ok)
        assertEquals(0, dir.listFiles()!!.size)
    }

    @Test fun copyWritesTheWholeFile() {
        val dir = tmp.newFolder("e")
        val src = File(dir, "src.bin").apply { writeBytes(ByteArray(1000) { it.toByte() }) }
        val out = File(dir, "x.apk")
        assertEquals(true, AppList.copySafely(src, out))
        assertEquals(src.readBytes().toList(), out.readBytes().toList())
        assertEquals(setOf("src.bin", "x.apk"), dir.list()!!.toSet())
    }
}
