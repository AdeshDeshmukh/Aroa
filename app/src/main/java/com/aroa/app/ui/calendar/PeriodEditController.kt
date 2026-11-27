package com.aroa.app.ui.calendar

import com.aroa.app.domain.model.enums.FlowIntensity
import com.aroa.app.domain.usecase.calendar.LogPeriodDayUseCase
import com.aroa.app.domain.usecase.calendar.LogPeriodResult
import com.aroa.app.domain.usecase.calendar.PeriodHistoryUndo
import com.aroa.app.domain.usecase.calendar.RemovePeriodDayUseCase
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal enum class PeriodEditOutcome { SAVED, REMOVED, UNDONE, STALE_UNDO, FAILED }

internal data class PendingPeriodLog(val date: LocalDate, val intensity: FlowIntensity, val daysElapsed: Int)

internal data class PeriodEditState(
    val isWriting: Boolean = false,
    val pending: PendingPeriodLog? = null,
    val outcome: PeriodEditOutcome? = null,
    val undo: PeriodHistoryUndo? = null
)

internal class PeriodEditController(
    private val scope: CoroutineScope,
    private val logPeriodDay: LogPeriodDayUseCase,
    private val onLogResult: (LogPeriodResult) -> Unit
) {
    private val mutableState = MutableStateFlow(PeriodEditState())
    val state = mutableState.asStateFlow()

    fun log(date: LocalDate, intensity: FlowIntensity) = write { save(date, intensity, false) }

    fun confirm(asSpotting: Boolean) {
        val pending = state.value.pending ?: return
        write {
            val intensity = if (asSpotting) FlowIntensity.SPOTTING else pending.intensity
            save(pending.date, intensity, !asSpotting)
        }
    }

    fun dismissWarning() {
        if (!state.value.isWriting) mutableState.update { it.copy(pending = null) }
    }

    fun remove(date: LocalDate, removePeriodDay: RemovePeriodDayUseCase, onRemoved: () -> Unit) = write {
        val undo = removePeriodDay(date)
        if (undo != null) mutableState.update { it.copy(outcome = PeriodEditOutcome.REMOVED, undo = undo) }
        onRemoved()
    }

    fun undo() {
        val token = state.value.undo ?: return
        write {
            val restored = logPeriodDay.undo(token)
            val outcome = if (restored) PeriodEditOutcome.UNDONE else PeriodEditOutcome.STALE_UNDO
            mutableState.update { it.copy(outcome = outcome, undo = null) }
        }
    }

    private suspend fun save(date: LocalDate, intensity: FlowIntensity, force: Boolean) {
        val result = logPeriodDay(date, intensity, forceCreateCycle = force)
        mutableState.update {
            when (result) {
                is LogPeriodResult.Success -> it.copy(
                    pending = null,
                    outcome = PeriodEditOutcome.SAVED,
                    undo = result.undo ?: it.undo
                )
                is LogPeriodResult.ShortCycleWarning -> it.copy(pending = PendingPeriodLog(date, intensity, result.daysElapsed))
            }
        }
        onLogResult(result)
    }

    private fun write(block: suspend () -> Unit) {
        scope.launch {
            if (state.value.isWriting) return@launch
            mutableState.update { it.copy(isWriting = true) }
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutableState.update { it.copy(pending = null, outcome = PeriodEditOutcome.FAILED) }
            } finally {
                mutableState.update { it.copy(isWriting = false) }
            }
        }
    }
}
