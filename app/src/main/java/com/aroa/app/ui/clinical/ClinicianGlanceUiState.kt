package com.aroa.app.ui.clinical

import com.aroa.app.domain.model.ClinicalReportSummary

data class ClinicianGlanceUiState(
    val selectedMonths: Int = 6,
    val summary: ClinicalReportSummary? = null,
    val isGeneratingPdf: Boolean = false,
    val isGeneratingCsv: Boolean = false,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

