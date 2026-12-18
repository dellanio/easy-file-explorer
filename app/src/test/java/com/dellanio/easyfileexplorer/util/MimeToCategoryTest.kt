package com.dellanio.easyfileexplorer.util

import com.dellanio.easyfileexplorer.data.fs.Category
import org.junit.Assert.assertEquals
import org.junit.Test

/** MediaStore rows carry a MIME type (sometimes null); the category must agree with the file-name rule. */
class MimeToCategoryTest {
    @Test fun imageMime() = assertEquals(Category.IMAGE, categoryOf("x", "image/jpeg"))
    @Test fun videoMime() = assertEquals(Category.VIDEO, categoryOf("x", "video/mp4"))
    @Test fun audioMime() = assertEquals(Category.AUDIO, categoryOf("x", "audio/ogg"))
    @Test fun pdfMime() = assertEquals(Category.DOCUMENT, categoryOf("x", "application/pdf"))
    @Test fun apkMime() = assertEquals(Category.APK, categoryOf("x", "application/vnd.android.package-archive"))
    @Test fun zipMime() = assertEquals(Category.ARCHIVE, categoryOf("x", "application/zip"))
    @Test fun nullMimeFallsBackToName() = assertEquals(Category.IMAGE, categoryOf("a.heic", null))
    @Test fun genericMimeFallsBackToName() = assertEquals(Category.DOCUMENT, categoryOf("notes.md", "application/octet-stream"))
}
