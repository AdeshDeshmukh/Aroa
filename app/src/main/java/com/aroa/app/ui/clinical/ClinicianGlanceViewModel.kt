package com.aroa.app.ui.clinical

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aroa.app.data.export.ClinicalReportExporter
import com.aroa.app.domain.usecase.clinical.GetClinicalReportUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ClinicianGlanceViewModel(
    private val getClinicalReportUseCase: GetClinicalReportUseCase
) : ViewModel() {

    private val _selectedMonths = MutableStateFlow(6)
    private val _isGeneratingPdf = MutableStateFlow(false)
    private val _isGeneratingCsv = MutableStateFlow(false)

    val uiState: StateFlow<ClinicianGlanceUiState> = combine(
        _selectedMonths,
        _selectedMonths.flatMapLatest { getClinicalReportUseCase(it) },
        _isGeneratingPdf,
        _isGeneratingCsv
    ) { months, summary, isPdf, isCsv ->
        ClinicianGlanceUiState(
            selectedMonths = months,
            summary = summary,
            isGeneratingPdf = isPdf,
            isGeneratingCsv = isCsv,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ClinicianGlanceUiState(isLoading = true)
    )

    fun onSelectEvaluationPeriod(months: Int) {
        _selectedMonths.value = months
    }

    fun onSharePdf(context: Context) {
        val summary = uiState.value.summary ?: return
        viewModelScope.launch {
            _isGeneratingPdf.value = true
            try {
                val file = ClinicalReportExporter.generateClinicalPdf(context, summary)
                ClinicalReportExporter.shareReport(context, file, "application/pdf", "Share Clinical PDF with Doctor")
            } finally {
                _isGeneratingPdf.value = false
            }
        }
    }

    fun onShareCsv(context: Context) {
        val summary = uiState.value.summary ?: return
        viewModelScope.launch {
            _isGeneratingCsv.value = true
            try {
                val file = ClinicalReportExporter.generateRawCsv(context, summary)
                ClinicalReportExporter.shareReport(context, file, "text/csv", "Export Raw CSV for Doctor")
            } finally {
                _isGeneratingCsv.value = false
            }
        }
    }
}

