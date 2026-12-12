package com.telestash

import com.telestash.backup.UploadProgress
import org.junit.Assert.assertEquals
import org.junit.Test

class UploadProgressTest {
    /** A provider that over-reports must not push the bar past full or the label past 100%. */
    @Test
    fun progressClampsOutOfRangeCounters() {
        val over = UploadProgress(done = 15, total = 10)
        assertEquals(10, over.safeDone)
        assertEquals("100%", over.percentLabel)
        assertEquals(1f, over.fraction)

        val under = UploadProgress(done = -3, total = 10)
        assertEquals(0, under.safeDone)
        assertEquals("0%", under.percentLabel)
    }

    /** Nothing to divide by reads as an empty label, not a crash or "NaN%". */
    @Test
    fun emptyTotalDegradesGracefully() {
        val empty = UploadProgress(done = 0, total = 0)
        assertEquals("", empty.percentLabel)
        assertEquals(0f, empty.fraction)
    }
}
