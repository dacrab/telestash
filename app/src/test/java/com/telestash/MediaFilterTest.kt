package com.telestash

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaFilterTest {
    @Test
    fun sqlValuesMatchTheDaoContract() {
        assertEquals(-1, MediaFilter.ALL.sqlValue)
        assertEquals(0, MediaFilter.PHOTOS.sqlValue)
        assertEquals(1, MediaFilter.VIDEOS.sqlValue)
    }
}
