package com.aroa.app.ui.symptom

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aroa.app.domain.model.DailyLog
import com.aroa.app.domain.model.DailyLogChange
import com.aroa.app.domain.model.enums.SleepQuality
import com.aroa.app.domain.usecase.symptom.GetDailyLogUseCase
import com.aroa.app.domain.usecase.symptom.GetSymptomCatalogUseCase
import com.aroa.app.domain.usecase.symptom.SaveDailyLogDetailsUseCase
import com.aroa.app.domain.usecase.symptom.ToggleSymptomUseCase
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class SymptomViewModel(
    getSymptomCatalogUseCase: GetSymptomCatalogUseCase,
    private val getDailyLogUseCase: GetDailyLogUseCase,
    private val toggleSymptomUseCase: ToggleSymptomUseCase,
    private val saveDailyLogDetailsUseCase: SaveDailyLogDetailsUseCase
) : ViewModel() {

    private data class DatedLog(val date: LocalDate, val log: DailyLog?, val loading: Boolean = false)
    private data class Draft(val date: LocalDate, val notes: String? = null, val temperature: String? = null)

    private val targetDate = MutableStateFlow(LocalDate.now())
    private val draft = MutableStateFlow(Draft(targetDate.value))
    private val writeError = MutableStateFlow<SymptomSaveError?>(null)
    private val logForDate = targetDate.flatMapLatest { date ->
        getDailyLogUseCase(date).map { DatedLog(date, it) }
            .onStart { emit(DatedLog(date, null, loading = true)) }
    }

    val uiState: StateFlow<SymptomUiState> = combine(
        getSymptomCatalogUseCase(),
        logForDate,
        draft,
        writeError
    ) { categories, dated, editing, error ->
        val log = dated.log
        val currentDraft = editing.takeIf { it.date == dated.date }
        SymptomUiState(
            date = dated.date,
            categories = categories,
            selectedSymptomIds = log?.selectedSymptomOptionIds.orEmpty(),
            notes = currentDraft?.notes ?: log?.notes.orEmpty(),
            bbt = currentDraft?.temperature ?: log?.basalBodyTemperature?.toString().orEmpty(),
            sleepHours = log?.sleepHours,
            sleepQuality = log?.sleepQuality,
            waterIntakeMl = log?.waterIntakeMl ?: 0,
            isLoading = dated.loading,
            saveError = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SymptomUiState(isLoading = true)
    )

    fun onDateSelected(date: LocalDate) {
        if (targetDate.value == date) return
        draft.value = Draft(date)
        writeError.value = null
        targetDate.value = date
    }

    fun onToggleSymptom(symptomOptionId: String) {
        val date = editableDate() ?: return
        write(date) { toggleSymptomUseCase(date, symptomOptionId) }
    }

    fun onNotesChanged(notes: String) {
        val date = editableDate() ?: return
        draft.update { if (it.date == date) it.copy(notes = notes) else it }
    }

    fun onBbtChanged(bbt: String) {
        val date = editableDate() ?: return
        draft.update { if (it.date == date) it.copy(temperature = bbt) else it }
    }

    fun onIncrementWater() = adjustWater(250)

    fun onDecrementWater() {
        if (uiState.value.waterIntakeMl >= 250) adjustWater(-250)
    }

    private fun adjustWater(delta: Int) {
        val date = editableDate() ?: return
        saveChanges(date, listOf(DailyLogChange.Water(delta)))
    }

    fun onSleepHoursChanged(hours: Float?) {
        val date = editableDate() ?: return
        recordSleepHours(date, hours)
    }

    fun recordSleepHours(date: LocalDate, hours: Float?) {
        if (hours != null && hours !in 0f..24f) return
        saveChanges(date, listOf(DailyLogChange.SleepDuration(hours)))
    }

    fun recordSleepQuality(date: LocalDate, quality: SleepQuality, onSaved: () -> Unit = {}) {
        write(date, errorOnFailure = SymptomSaveError.SLEEP_QUALITY_WRITE_FAILED) {
            saveDailyLogDetailsUseCase(date, listOf(DailyLogChange.SleepRating(quality)))
            onSaved()
        }
    }

    fun saveVitals(onSaved: () -> Unit = {}, onFailure: () -> Unit = {}) {
        val editing = draft.value
        val changes = buildList {
            editing.notes?.let { add(DailyLogChange.Notes(it.ifBlank { null })) }
            editing.temperature?.let { text ->
                val value = text.trim().replace(',', '.').toFloatOrNull()
                if (text.isNotBlank() && (value == null || !value.isFinite())) {
                    writeError.value = SymptomSaveError.INVALID_TEMPERATURE
                    onFailure()
                    return
                }
                add(DailyLogChange.Temperature(value))
            }
        }
        if (changes.isEmpty()) {
            onSaved()
            return
        }

        write(editing.date, onFailure) {
            saveDailyLogDetailsUseCase(editing.date, changes)
            if (draft.value == editing) {
                draft.value = Draft(editing.date)
                onSaved()
            } else {
                onFailure()
            }
        }
    }

    private fun editableDate(): LocalDate? {
        val state = uiState.value
        return state.date.takeIf { !state.isLoading && it == targetDate.value }
    }

    private fun saveChanges(date: LocalDate, changes: List<DailyLogChange>) {
        write(date) { saveDailyLogDetailsUseCase(date, changes) }
    }

    private fun write(
        date: LocalDate,
        onFailure: () -> Unit = {},
        errorOnFailure: SymptomSaveError = SymptomSaveError.WRITE_FAILED,
        operation: suspend () -> Unit
    ) {
        writeError.value = null
        viewModelScope.launch {
            try {
                operation()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (targetDate.value == date) {
                    writeError.value = errorOnFailure
                    onFailure()
                }
            }
        }
    }
}
