package com.aroa.app.data.export

import java.io.File
import java.nio.file.Path
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class ClinicalReportCleanupTest {
    @TempDir
    lateinit var cache: Path

    @Test
    fun `cleanup revokes app report grants and preserves files outside the report directory`() {
        val reports = File(cache.toFile(), "reports").apply { mkdir() }
        val pdf = File(reports, "Aroa_Clinical_Summary_synthetic.pdf").apply { writeText("synthetic") }
        val csv = File(reports, "Aroa_Cycle_History_synthetic.csv").apply { writeText("synthetic") }
        val external = File(cache.toFile(), "saved-by-user.csv").apply { writeText("saved copy") }
        var revocations = 0

        removeClinicalReportFiles(reports) {
            assertTrue(pdf.isFile && csv.isFile)
            revocations++
        }
        removeClinicalReportFiles(reports) { revocations++ }

        assertEquals(2, revocations)
        assertFalse(reports.exists())
        assertEquals("saved copy", external.readText())
    }

    @Test
    fun `failed revoke keeps the file for the next cleanup attempt`() {
        val reports = File(cache.toFile(), "reports").apply { mkdir() }
        val pdf = File(reports, "Aroa_Clinical_Summary_synthetic.pdf").apply { writeText("synthetic") }

        assertThrows(IllegalStateException::class.java) {
            removeClinicalReportFiles(reports) { error("Synthetic grant failure") }
        }
        assertTrue(pdf.exists())

        removeClinicalReportFiles(reports) {}
        assertFalse(reports.exists())
    }
}
