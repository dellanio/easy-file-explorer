package com.dellanio.easyfileexplorer.util

import com.dellanio.easyfileexplorer.data.fs.Category
import org.junit.Assert.assertEquals
import org.junit.Test

class MimeCategoryTest {
    @Test fun imageIsCaseInsensitive() = assertEquals(Category.IMAGE, categoryOf("a.JPG"))
    @Test fun heicIsImage() = assertEquals(Category.IMAGE, categoryOf("photo.heic"))
    @Test fun mp4IsVideo() = assertEquals(Category.VIDEO, categoryOf("clip.mp4"))
    @Test fun opusIsAudio() = assertEquals(Category.AUDIO, categoryOf("voice.opus"))
    @Test fun pdfIsDocument() = assertEquals(Category.DOCUMENT, categoryOf("report.pdf"))
    @Test fun apk() = assertEquals(Category.APK, categoryOf("x.apk"))
    @Test fun tarGzIsArchive() = assertEquals(Category.ARCHIVE, categoryOf("y.tar.gz"))
    @Test fun noExtensionIsOther() = assertEquals(Category.OTHER, categoryOf("README"))
}
