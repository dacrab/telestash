package com.telestash

import com.telestash.util.FileTypes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileTypesTest {
    @Test
    fun videoNamesUseTheirContainerMimeType() {
        assertTrue(FileTypes.isVideoName("clip.MOV"))
        assertEquals("video/quicktime", FileTypes.videoMime("clip.MOV"))
        assertEquals("video/x-matroska", FileTypes.videoMime("clip.mkv"))
        assertEquals("video/mp4", FileTypes.videoMime("clip.mp4"))
    }

    @Test
    fun imageNamesAreRecognizedByExtension() {
        assertTrue(FileTypes.isImageName("photo.HEIC"))
        assertFalse(FileTypes.isImageName("clip.mp4"))
    }

    @Test
    fun imageNamesUseTheirImageMimeType() {
        assertEquals("image/png", FileTypes.imageMime("photo.PNG"))
        assertEquals("image/heic", FileTypes.imageMime("photo.heic"))
        assertEquals("image/jpeg", FileTypes.imageMime("photo.unknown"))
    }

    @Test
    fun sanitizeNameStripsPathsAndKeepsTheSuffix() {
        assertEquals("IMG_0001.jpg", FileTypes.sanitizeName("DCIM/Camera/IMG_0001.jpg", ".jpg"))
        // The suffix must survive the unsafe-character pass even if it holds one.
        assertEquals("my_video.mp4", FileTypes.sanitizeName("my video.mp4", ".mp4"))
    }

    @Test
    fun sanitizeNameTruncatesTheBaseButKeepsTheSuffix() {
        val long = "a".repeat(FileTypes.MAX_NAME_LENGTH * 2) + ".jpg"
        val safe = FileTypes.sanitizeName(long, ".jpg")
        assertEquals(FileTypes.MAX_NAME_LENGTH, safe.length)
        assertTrue(safe.endsWith(".jpg"))
    }

    @Test
    fun sanitizeNameFallsBackWhenNothingSurvives() {
        assertEquals("media", FileTypes.sanitizeName(""))
        assertEquals("media", FileTypes.sanitizeName("///"))
    }
}
