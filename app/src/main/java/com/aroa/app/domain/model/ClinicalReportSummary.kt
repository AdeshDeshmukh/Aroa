package com.aroa.app.domain.model

import com.aroa.app.domain.model.enums.CycleRegularity
import java.time.LocalDate

data class ClinicalCycleStrip(
    val cycleNumber: Int,
    val monthLabel: String,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val periodDuration: Int?,
    val cycleLength: Int?,
    val isExcluded: Boolean = false
)

data class ClinicalSymptomFrequency(
    val symptomId: String,
    val symptomName: String,
    val loggedDays: Int,
    val affectedCycles: Int,
    val timingSummary: String
) {
    val frequencyLabel: String
        get() = "$loggedDays ${if (loggedDays == 1) "day" else "days"} · " +
            "$affectedCycles ${if (affectedCycles == 1) "cycle" else "cycles"}"
}

data class ClinicalReportSummary(
    val patientId: String = "Aroa-Patient",
    val evaluationMonths: Int = 6,
    val generatedDate: LocalDate = LocalDate.now(),
    val lastMenstrualPeriod: LocalDate? = null,
    val completedCycleCount: Int = 0,
    val lengthSampleCount: Int = 0,
    val durationSampleCount: Int = 0,
    val averageCycleLength: Double? = null,
    val cycleLengthVariance: Double? = null,
    val regularity: CycleRegularity? = null,
    val averagePeriodDuration: Double? = null,
    val minCycleLength: Int? = null,
    val maxCycleLength: Int? = null,
    val intermenstrualSpottingCount: Int = 0,
    val cycleStrips: List<ClinicalCycleStrip> = emptyList(),
    val topSymptoms: List<ClinicalSymptomFrequency> = emptyList()
)
