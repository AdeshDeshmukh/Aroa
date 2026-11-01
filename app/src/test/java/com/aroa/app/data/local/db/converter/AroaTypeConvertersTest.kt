package com.aroa.app.data.local.db.converter

import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.model.enums.GoalType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalTime

class AroaTypeConvertersTest {

    private lateinit var converters: AroaTypeConverters

    @BeforeEach
    fun setUp() {
        converters = AroaTypeConverters()
    }

    @Test
    fun `should round trip LocalDate correctly`() {
        val original = LocalDate.of(2026, 11, 1)
        val serialized = converters.fromLocalDate(original)
        val deserialized = converters.toLocalDate(serialized)

        assertEquals("2026-11-01", serialized)
        assertEquals(original, deserialized)
    }

    @Test
    fun `should handle null LocalDate gracefully`() {
        assertNull(converters.fromLocalDate(null))
        assertNull(converters.toLocalDate(null))
    }

    @Test
    fun `should round trip LocalTime correctly`() {
        val original = LocalTime.of(8, 30)
        val serialized = converters.fromLocalTime(original)
        val deserialized = converters.toLocalTime(serialized)

        assertEquals("08:30", serialized)
        assertEquals(original, deserialized)
    }

    @Test
    fun `should round trip FlowIntensity enum correctly`() {
        FlowIntensity.entries.forEach { flow ->
            val serialized = converters.fromFlowIntensity(flow)
            val deserialized = converters.toFlowIntensity(serialized)
            assertEquals(flow, deserialized)
        }
    }

    @Test
    fun `should round trip CyclePhase enum correctly`() {
        CyclePhase.entries.forEach { phase ->
            val serialized = converters.fromCyclePhase(phase)
            val deserialized = converters.toCyclePhase(serialized)
            assertEquals(phase, deserialized)
        }
    }

    @Test
    fun `should round trip GoalType enum correctly`() {
        GoalType.entries.forEach { goal ->
            val serialized = converters.fromGoalType(goal)
            val deserialized = converters.toGoalType(serialized)
            assertEquals(goal, deserialized)
        }
    }
}
