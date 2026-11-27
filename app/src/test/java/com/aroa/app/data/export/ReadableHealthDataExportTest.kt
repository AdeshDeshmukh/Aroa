package com.aroa.app.data.export

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ReadableHealthDataExportTest {
    @Test
    fun `writes UTF-8 JSON and closes the destination before returning`() {
        val json = """{"notes":"sommeil réparateur"}"""
        var closed = false
        val destination = object : ByteArrayOutputStream() {
            override fun close() {
                closed = true
                super.close()
            }
        }

        writeReadableHealthDataExport(json) { destination }

        assertEquals(json, destination.toByteArray().toString(Charsets.UTF_8))
        assertTrue(closed)
    }

    @Test
    fun `missing payload leaves the destination unopened`() {
        var opened = false

        assertThrows(IOException::class.java) {
            writeReadableHealthDataExport(null) {
                opened = true
                ByteArrayOutputStream()
            }
        }

        assertFalse(opened)
    }

    @Test
    fun `unavailable destination fails`() {
        assertThrows(IOException::class.java) {
            writeReadableHealthDataExport("{}") { null }
        }
    }

    @Test
    fun `write failure closes the destination and propagates`() {
        var closed = false
        val destination = object : OutputStream() {
            override fun write(value: Int) {
                throw IOException("Storage unavailable")
            }

            override fun close() {
                closed = true
            }
        }

        assertThrows(IOException::class.java) {
            writeReadableHealthDataExport("{}") { destination }
        }
        assertTrue(closed)
    }

    @Test
    fun `close failure propagates`() {
        val destination = object : ByteArrayOutputStream() {
            override fun close() {
                throw IOException("Could not finish writing")
            }
        }

        assertThrows(IOException::class.java) {
            writeReadableHealthDataExport("{}") { destination }
        }
    }
}
