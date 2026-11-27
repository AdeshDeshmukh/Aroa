package com.aroa.app.domain.model

import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PillPackHistoryTest {
    private val date = LocalDate.of(2031, 12, 31)
    private val pack = PillPackHistory(anchor = date, anchorDay = 28, takenDates = emptySet())

    @Test
    fun `repeated marks and undo affect only their date`() {
        val tomorrow = date.plusDays(1)
        val logged = pack.record(date, true).record(date, true).record(tomorrow, true)
        assertEquals(setOf(date, tomorrow), logged.takenDates)
        assertEquals(28, logged.packDay(date))
        assertEquals(1, logged.packDay(tomorrow))

        val undone = logged.record(tomorrow, false)
        assertTrue(undone.isTakenOn(date))
        assertFalse(undone.isTakenOn(tomorrow))
        assertEquals(1, undone.packDay(tomorrow))
    }

    @Test
    fun `calendar gaps advance the pack and correction keeps history`() {
        val later = date.plusDays(5)
        val logged = pack.record(date, true)
        assertEquals(5, logged.packDay(later))
        assertFalse(logged.isTakenOn(later))

        val corrected = logged.adjustPackDay(later, 13)
        assertEquals(13, corrected.packDay(later))
        assertEquals(14, corrected.packDay(later.plusDays(1)))
        assertTrue(corrected.isTakenOn(date))
        assertEquals(corrected, PillPackHistory.fromStored(later.toString(), 13, corrected.encodedDoses()))
    }
}
