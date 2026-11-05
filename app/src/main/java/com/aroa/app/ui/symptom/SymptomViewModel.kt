package com.aroa.app.ui.symptom

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aroa.app.domain.model.enums.SleepQuality
import com.aroa.app.domain.usecase.symptom.GetDailyLogUseCase
import com.aroa.app.domain.usecase.symptom.GetSymptomCatalogUseCase
import com.aroa.app.domain.usecase.symptom.SaveDailyLogDetailsUseCase
import com.aroa.app.domain.usecase.symptom.ToggleSymptomUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class SymptomViewModel(
    getSymptomCatalogUseCase: GetSymptomCatalogUseCase,
    private val getDailyLogUseCase: GetDailyLogUseCase,
    private val toggleSymptomUseCase: ToggleSymptomUseCase,
    private val saveDailyLogDetailsUseCase: SaveDailyLogDetailsUseCase
) : ViewModel() {

    private val _targetDate = MutableStateFlow(LocalDate.now())
    private val _notes = MutableStateFlow("")
    private val _waterIntakeMl = MutableStateFlow(0)
    private val _sleepHours = MutableStateFlow(7.5f)
    private val _sleepQuality = MutableStateFlow<SleepQuality?>(null)
    private val _bbt = MutableStateFlow("")
    private val _weight = MutableStateFlow("")

    val uiState: StateFlow<SymptomUiState> = combine(
        _targetDate,
        getSymptomCatalogUseCase(),
        _targetDate.flatMapLatest { getDailyLogUseCase(it) }
    ) { date, categories, dailyLog ->
        SymptomUiState(
            date = date,
            categories = categories,
            selectedSymptomIds = dailyLog?.selectedSymptomOptionIds ?: emptySet(),
            notes = dailyLog?.notes ?: _notes.value,
            bbt = dailyLog?.basalBodyTemperature?.toString() ?: _bbt.value,
            weight = dailyLog?.weight?.toString() ?: _weight.value,
            sleepHours = dailyLog?.sleepHours ?: _sleepHours.value,
            sleepQuality = dailyLog?.sleepQuality ?: _sleepQuality.value,
            waterIntakeMl = dailyLog?.waterIntakeMl ?: _waterIntakeMl.value
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SymptomUiState()
    )

    init {
        viewModelScope.launch {
            _targetDate.flatMapLatest { getDailyLogUseCase(it) }.collect { dailyLog ->
                if (dailyLog != null) {
                    dailyLog.waterIntakeMl?.let { _waterIntakeMl.value = it }
                    dailyLog.notes?.let { _notes.value = it }
                    dailyLog.sleepHours?.let { _sleepHours.value = it }
                    dailyLog.sleepQuality?.let { _sleepQuality.value = it }
                    dailyLog.basalBodyTemperature?.let { _bbt.value = it.toString() }
                    dailyLog.weight?.let { _weight.value = it.toString() }
                }
            }
        }
    }

    fun onDateSelected(date: LocalDate) {
        _targetDate.value = date
    }

    fun onToggleSymptom(symptomOptionId: String) {
        viewModelScope.launch {
            toggleSymptomUseCase(_targetDate.value, symptomOptionId)
        }
    }

    fun onNotesChanged(notes: String) {
        _notes.value = notes
    }

    fun onIncrementWater() {
        _waterIntakeMl.value += 250
        saveVitals()
    }

    fun onDecrementWater() {
        if (_waterIntakeMl.value >= 250) {
            _waterIntakeMl.value -= 250
            saveVitals()
        }
    }

    fun onSleepHoursChanged(hours: Float) {
        _sleepHours.value = hours
        saveVitals()
    }

    fun onBbtChanged(bbt: String) {
        _bbt.value = bbt
        saveVitals()
    }

    fun onWeightChanged(weight: String) {
        _weight.value = weight
        saveVitals()
    }

    fun onSleepQualityChanged(quality: SleepQuality) {
        _sleepQuality.value = quality
        saveVitals()
    }

    fun saveVitals() {
        viewModelScope.launch {
            val bbtFloat = _bbt.value.toFloatOrNull()
            val weightFloat = _weight.value.toFloatOrNull()
            saveDailyLogDetailsUseCase(
                date = _targetDate.value,
                notes = _notes.value.ifBlank { null },
                bbt = bbtFloat,
                weight = weightFloat,
                sleepHours = _sleepHours.value,
                waterMl = _waterIntakeMl.value,
                sleepQuality = _sleepQuality.value
            )
        }
    }
}
