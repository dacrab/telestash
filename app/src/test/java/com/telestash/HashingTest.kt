package com.telestash

import com.telestash.util.Hashing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

class HashingTest {
    /** Well-known SHA-256 digests, so a change in the hex encoding is caught. */
    @Test
    fun emptyAndKnownPayloadsHashToTheirPublishedDigests() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            Hashing.sha256(ByteArrayInputStream(ByteArray(0))),
        )
        assertEquals(
            "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824",
            Hashing.sha256(ByteArrayInputStream("hello".toByteArray())),
        )
    }

    @Test
    fun fileHashMatchesStreamHash() {
        val file = File.createTempFile("hashing", ".bin").apply { writeBytes("hello".toByteArray()) }
        try {
            assertEquals(
                "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824",
                Hashing.sha256(file),
            )
        } finally {
            file.delete()
        }
    }

    @Test
    fun copyingStreamAlsoCopiesItsBytes() {
        val out = ByteArrayOutputStream()
        val digest = Hashing.sha256(ByteArrayInputStream("hello".toByteArray()), out)
        assertEquals("hello", out.toString())
        assertEquals(
            "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824",
            digest,
        )
    }

    @Test
    fun hexIsLowercaseAndZeroPadded() {
        // 0x00 and 0x0f would pad or drop digits under a naive formatter.
        assertEquals("000fff", Hashing.hex(byteArrayOf(0, 0x0f, 0xff.toByte())))
    }

    @Test
    fun differentContentProducesDifferentHashes() {
        val a = Hashing.sha256(ByteArrayInputStream("photo-a".toByteArray()))
        val b = Hashing.sha256(ByteArrayInputStream("photo-b".toByteArray()))
        assertNotEquals(a, b)
    }
}
