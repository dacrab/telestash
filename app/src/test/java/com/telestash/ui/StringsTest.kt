package com.telestash.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class StringsTest {
    @Test
    fun countedUsesSingularForOne() {
        assertEquals("1 album", counted(1, "album", "albums"))
        assertEquals("3 albums", counted(3, "album", "albums"))
        assertEquals("1 item", itemCount(1))
        assertEquals("0 items", itemCount(0))
    }
}
