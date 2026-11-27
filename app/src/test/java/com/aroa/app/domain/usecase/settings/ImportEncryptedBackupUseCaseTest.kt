package com.aroa.app.domain.usecase.settings

import com.aroa.app.data.export.UnsupportedBackupException
import com.aroa.app.domain.model.enums.FlowIntensity
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class ImportEncryptedBackupUseCaseTest {
    @Test
    fun `legacy JSON accepts its numeric profile timestamp encoded as a string and omitted fields`() {
        val json = """
            {
              "app":"Aroa", "version":1,
              "profile":{"id":"p1","averageCycleLength":29,"averagePeriodDuration":6,"createdAt":"1700000000000"},
              "cycles":[{"id":"c1","startDate":"2026-01-01"}],
              "periodDays":[{"id":"p1","cycleId":"c1","date":"2026-01-01","flowIntensity":"HEAVY"}],
              "dailyLogs":[{"id":"d1","date":"2026-01-01","sleepHours":7.5}],
              "symptoms":[{"id":"s1","dailyLogId":"d1","symptomOptionId":"cramps_mild"}],
              "reminders":[{"id":"r1","type":"PERIOD_APPROACHING","isEnabled":true,"time":"09:00","daysBefore":2}]
            }
        """.trimIndent()

        val snapshot = parseBackupSnapshot(json)

        assertEquals(1, snapshot.version)
        assertEquals(1700000000000L, snapshot.profile?.createdAt)
        assertNull(snapshot.cycles.single().periodEndDate)
        assertEquals(FlowIntensity.HEAVY, snapshot.periodDays.single().flowIntensity)
        assertEquals(7.5f, snapshot.dailyLogs.single().sleepHours)
        assertNull(snapshot.dailyLogs.single().sleepQuality)
        assertEquals("d1", snapshot.symptoms.single().dailyLogId)
        assertEquals(2, snapshot.reminders.single().daysBefore)
    }

    @Test
    fun `malformed unknown trailing and excessively nested formats are rejected`() {
        val unsupported = listOf(
            "Not JSON",
            """{"app":"OtherApp","version":1}""",
            """{"app":"Aroa","version":3}""",
            """{"app":"Aroa","version":1.5}""",
            """{"app":"Aroa","version":1}{}""",
            """{"app":"Aroa","version":2,"dailyLogs":[{"id":"log","date":"invalid"}]}""",
            """{"app":"Aroa","version":2,"notes":${"[".repeat(50)}0${"]".repeat(50)}}"""
        )
        for (json in unsupported) {
            assertThrows(UnsupportedBackupException::class.java) { parseBackupSnapshot(json) }
        }
    }
}
