package com.aroa.app.domain.usecase.calendar

import com.aroa.app.data.local.db.entity.CycleEntity
import com.aroa.app.data.local.db.entity.PeriodDayEntity
import com.aroa.app.domain.model.enums.FlowIntensity
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PeriodHistoryTest {
    private val january = LocalDate.of(2026, 1, 1)
    private val earliest = cycle("first", january)
    private val february = january.plusDays(31)
    private val latest = cycle("latest", february)
    private var nextId = 0

    @Test
    fun `an earlier record closes before the next known cycle`() {
        val before = PeriodHistory(listOf(latest), listOf(day("feb", latest, february, FlowIntensity.MEDIUM)))
        val result = saved(before, january)
        val prior = result.history.cycles.first()

        assertTrue(result.startedNewCycle)
        assertEquals(january, prior.startDate)
        assertEquals(february.minusDays(1), prior.endDate)
        assertEquals(31, prior.cycleLength)
        assertNull(result.history.cycles.last().endDate)
        assertEquals(setOf(january, february), result.history.days.map { it.date }.toSet())
    }

    @Test
    fun `a historical split reuses observations without leaving multiple open cycles`() {
        val newer = cycle("march", january.plusDays(60))
        val split = january.plusDays(29)
        val following = day("following", earliest, split.plusDays(1), FlowIntensity.LIGHT)
        val before = PeriodHistory(
            listOf(earliest, newer), listOf(day("jan", earliest, january, FlowIntensity.HEAVY), following)
        )
        val result = saved(before, split)
        val byId = result.history.days.associateBy { it.id }

        assertTrue(result.startedNewCycle)
        assertEquals(result.day.cycleId, byId[following.id]?.cycleId)
        assertEquals(FlowIntensity.LIGHT, byId[following.id]?.flowIntensity)
        assertEquals(listOf(split.minusDays(1), newer.startDate.minusDays(1), null), result.history.cycles.map { it.endDate })
        assertEquals(1, result.history.cycles.count { it.endDate == null })
    }

    @Test
    fun `backdating a neighboring flow extends the existing episode without making a one day cycle`() {
        val before = PeriodHistory(listOf(earliest, latest), listOf(day("existing", latest, february, FlowIntensity.HEAVY)))
        val date = february.minusDays(1)
        val result = saved(before, date)

        assertFalse(result.startedNewCycle)
        assertEquals(2, result.history.cycles.size)
        assertEquals(latest.id, result.day.cycleId)
        assertEquals(date, result.history.cycles.last().startDate)
        assertEquals(2, result.history.cycles.last().periodDuration)
        assertEquals(date.minusDays(1), result.history.cycles.first().endDate)
    }

    @Test
    fun `a shorter separated entry warns before making changes and spotting stays in its cycle`() {
        val date = january.plusDays(12)
        val before = PeriodHistory(listOf(earliest), listOf(day("jan", earliest, january, FlowIntensity.HEAVY)))

        val warning = before.log(date, FlowIntensity.HEAVY, false, ::newId, 200)
        assertEquals(12, assertInstanceOf(PeriodHistoryEdit.Warning::class.java, warning).daysFromStart)
        assertEquals(0, nextId)

        val spotting = saved(before, date, FlowIntensity.SPOTTING)
        assertFalse(spotting.startedNewCycle)
        assertEquals(earliest.id, spotting.day.cycleId)
        assertEquals(FlowIntensity.SPOTTING, spotting.day.flowIntensity)

        val confirmed = saved(before, date, force = true)
        assertTrue(confirmed.startedNewCycle)
        assertEquals(2, confirmed.history.cycles.size)
    }

    @Test
    fun `spotting before regular flow does not hide a new cycle`() {
        val date = january.plusDays(28)
        val before = PeriodHistory(listOf(earliest), listOf(day("jan", earliest, january, FlowIntensity.MEDIUM)))
        val first = saved(saved(before, date, FlowIntensity.SPOTTING).history, date.plusDays(1), FlowIntensity.HEAVY)
        val laterFirst = saved(before, date.plusDays(1), FlowIntensity.HEAVY)
        val second = saved(laterFirst.history, date, FlowIntensity.SPOTTING)

        val expectedStarts = listOf(january, date.plusDays(1))
        assertEquals(expectedStarts, first.history.cycles.map { it.startDate })
        assertEquals(expectedStarts, second.history.cycles.map { it.startDate })
        assertTrue(first.startedNewCycle)
    }

    @Test
    fun `a removed leading date transfers unambiguous imported overlap to its existing cycle`() {
        val overlapping = day("retained", earliest, february.plusDays(1), FlowIntensity.LIGHT)
        val before = PeriodHistory(
            listOf(earliest, latest),
            listOf(day("delete", earliest, january, FlowIntensity.HEAVY),
                day("latest-start", latest, february, FlowIntensity.HEAVY), overlapping)
        )
        val after = before.remove(january, 200)

        assertEquals(listOf(latest.id), after.cycles.map { it.id })
        val preserved = after.days.single { it.id == overlapping.id }
        assertEquals(latest.id, preserved.cycleId)
        assertEquals(FlowIntensity.LIGHT, preserved.flowIntensity)
        assertEquals(2, after.cycles.single().periodDuration)
    }

    @Test
    fun `competing observations survive a leading date removal without contributing a phantom start`() {
        val overlapping = day("retained", earliest, february, FlowIntensity.LIGHT)
        val before = PeriodHistory(
            listOf(earliest, latest),
            listOf(day("remove", earliest, january, FlowIntensity.HEAVY),
                day("latest", latest, february, FlowIntensity.HEAVY), overlapping)
        )
        val after = before.remove(january, 200)

        assertTrue(after.cycles.first().isExcludedFromCalculations)
        assertEquals(0, after.cycles.first().periodDuration)
        assertEquals(setOf(FlowIntensity.LIGHT, FlowIntensity.HEAVY), after.days.map { it.flowIntensity }.toSet())
    }

    @Test
    fun `editing and removing a date address every imported day without reassigning unrelated observations`() {
        val date = february.plusDays(1)
        val overlap = day("overlap", earliest, date, FlowIntensity.LIGHT)
        val normal = day("day", latest, date, FlowIntensity.HEAVY)
        val retain = day("retain", latest, february, FlowIntensity.MEDIUM)
        val before = PeriodHistory(listOf(earliest, latest), listOf(overlap, normal, retain))
        val edit = saved(before, date)
        assertFalse(edit.startedNewCycle)
        assertEquals(2, edit.history.days.count { it.date == date && it.flowIntensity == FlowIntensity.MEDIUM })
        assertEquals(setOf(overlap.cycleId, normal.cycleId), edit.history.days.filter { it.date == date }.map { it.cycleId }.toSet())

        val remaining = edit.history.remove(date, 300)
        assertEquals(listOf(retain), remaining.days)
        assertEquals(listOf(earliest.id, latest.id), remaining.cycles.map { it.id })
        assertNull(remaining.cycles.last().endDate)
    }

    @Test
    fun `moving a first logged day repairs the preceding cycle boundary`() {
        val remaining = day("feb", latest, february.plusDays(1), FlowIntensity.LIGHT)
        val before = PeriodHistory(
            listOf(earliest, latest),
            listOf(day("start", latest, february, FlowIntensity.MEDIUM), remaining)
        )

        val after = before.remove(february, 200)
        assertEquals(february, after.cycles.first().endDate)
        assertEquals(32, after.cycles.first().cycleLength)
        assertEquals(february.plusDays(1), after.cycles.last().startDate)
        assertEquals(listOf(remaining), after.days)
    }

    @Test
    fun `removing the last day preserves an imported cycle note`() {
        val cycle = earliest.copy(notes = "Synthetic cycle note")
        val before = PeriodHistory(listOf(cycle), listOf(day("only", cycle, january, FlowIntensity.HEAVY)))

        val after = before.remove(january, 200)
        assertTrue(after.days.isEmpty())
        assertEquals("Synthetic cycle note", after.cycles.single().notes)
        assertEquals(0, after.cycles.single().periodDuration)
    }

    @Test
    fun `removing the sole observation at the period start removes an unannotated anchor`() {
        val before = PeriodHistory(listOf(earliest), listOf(day("only", earliest, january, FlowIntensity.HEAVY)))
        assertEquals(PeriodHistory(emptyList(), emptyList()), before.remove(january, 200))
    }

    private fun saved(
        before: PeriodHistory, date: LocalDate, intensity: FlowIntensity = FlowIntensity.MEDIUM, force: Boolean = false
    ): PeriodHistoryEdit.Saved =
        assertInstanceOf(PeriodHistoryEdit.Saved::class.java, before.log(date, intensity, force, ::newId, 200))

    private fun cycle(id: String, date: LocalDate) = CycleEntity(id, date, createdAt = 100, updatedAt = 100)
    private fun day(id: String, cycle: CycleEntity, date: LocalDate, intensity: FlowIntensity) =
        PeriodDayEntity(id, cycle.id, date, intensity, createdAt = 100, updatedAt = 100)

    private fun newId(): String = "generated-${nextId++}"
}
