package com.aroa.di

import com.aroa.domain.calculator.CycleCalculator
import com.aroa.domain.usecase.calendar.LogPeriodDayUseCase
import com.aroa.domain.usecase.calendar.RemovePeriodDayUseCase
import com.aroa.domain.usecase.dashboard.GetDashboardDataUseCase
import com.aroa.domain.usecase.reminder.GetRemindersUseCase
import com.aroa.domain.usecase.reminder.ToggleReminderUseCase
import com.aroa.domain.usecase.reminder.UpdateDiscreetModeUseCase
import com.aroa.domain.usecase.reminder.UpdateReminderTimeUseCase
import com.aroa.domain.usecase.statistics.GetCycleHistoryUseCase
import com.aroa.domain.usecase.statistics.GetCycleStatisticsUseCase
import com.aroa.domain.usecase.statistics.ToggleExcludeCycleUseCase
import com.aroa.domain.usecase.symptom.GetDailyLogUseCase
import com.aroa.domain.usecase.symptom.GetSymptomCatalogUseCase
import com.aroa.domain.usecase.symptom.SaveDailyLogDetailsUseCase
import com.aroa.domain.usecase.symptom.ToggleSymptomUseCase
import org.koin.dsl.module

val sharedModule = module {
    // Pure Domain Engine
    single { CycleCalculator }

    // Use cases (Common to all platforms: Android, iOS, Desktop, Web)
    single { LogPeriodDayUseCase(get(), get()) }
    single { RemovePeriodDayUseCase(get(), get()) }
    single { GetDashboardDataUseCase(get(), get(), get(), get()) }
    single { ToggleSymptomUseCase(get()) }
    single { SaveDailyLogDetailsUseCase(get()) }
    single { GetSymptomCatalogUseCase(get()) }
    single { GetDailyLogUseCase(get()) }
    single { GetCycleHistoryUseCase(get()) }
    single { GetCycleStatisticsUseCase(get()) }
    single { ToggleExcludeCycleUseCase(get()) }
    single { GetRemindersUseCase(get()) }
    single { ToggleReminderUseCase(get()) }
    single { UpdateReminderTimeUseCase(get()) }
    single { UpdateDiscreetModeUseCase(get()) }

    // Multiplatform Sync Engine
    single { com.aroa.sync.SyncClient() }
}

