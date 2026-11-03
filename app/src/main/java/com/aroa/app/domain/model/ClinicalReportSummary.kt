package com.aroa.app.domain.model

import com.aroa.app.domain.model.enums.CycleRegularity
import java.time.LocalDate

data class ClinicalCycleStrip(
    val cycleNumber: Int,
    val monthLabel: String,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val periodDuration: Int,
    val cycleLength: Int
)

data class ClinicalSymptomFrequency(
    val symptomId: String,
    val symptomName: String,
    val occurrences: Int,
    val totalCycles: Int,
    val typicalTimingPhase: String
)

data class ClinicalReportSummary(
    val patientId: String = "Aroa-Patient",
    val evaluationMonths: Int = 6,
    val generatedDate: LocalDate = LocalDate.now(),
    val lastMenstrualPeriod: LocalDate? = null,
    val completedCycleCount: Int = 0,
    val averageCycleLength: Double = 28.0,
    val cycleLengthVariance: Double = 0.0,
    val regularity: CycleRegularity = CycleRegularity.REGULAR,
    val averagePeriodDuration: Double = 5.0,
    val minCycleLength: Int = 28,
    val maxCycleLength: Int = 28,
    val intermenstrualSpottingCount: Int = 0,
    val cycleStrips: List<ClinicalCycleStrip> = emptyList(),
    val topSymptoms: List<ClinicalSymptomFrequency> = emptyList()
)

