package com.telestash

import com.telestash.util.Format
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.YearMonth
import java.util.Locale
import java.util.TimeZone

class FormatTest {
    @Before
    fun setUp() {
        Locale.setDefault(Locale.US)
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @Test
    fun sizesScaleToReadableUnits() {
        assertEquals("512 B", Format.size(512))
        assertTrue(Format.size(2_048).endsWith("KB"))
        assertTrue(Format.size(5 * 1024 * 1024).endsWith("MB"))
        assertTrue(Format.size(3L * 1024 * 1024 * 1024).endsWith("GB"))
    }

    @Test
    fun negativeSizesClampToZero() {
        assertEquals("0 B", Format.size(-5))
    }

    @Test
    fun datesFormatInTheLocalZone() {
        val epoch = Instant.parse("2026-09-14T12:00:00Z").epochSecond.toInt()
        assertEquals("Sep 14, 2026", Format.date(epoch))
        assertEquals("September 2026", Format.monthYear(epoch))
        assertEquals("SEP 2026", Format.monthCode(epoch))
        assertEquals(YearMonth.of(2026, 9), Format.monthKey(epoch))
    }
}
