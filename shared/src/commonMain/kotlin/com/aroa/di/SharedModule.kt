package com.aroa.di

import com.aroa.domain.calculator.CycleCalculator
import com.aroa.sync.SyncClient
import com.aroa.sync.SyncManager
import org.koin.dsl.module

val sharedModule = module {
    single { CycleCalculator }
    single { SyncClient() }
    single { SyncManager(get()) }
    single<com.aroa.domain.repository.NutritionGuideRepository> { com.aroa.data.repository.NutritionGuideRepositoryImpl() }
    single<com.aroa.domain.repository.HygieneRepository> { com.aroa.data.repository.HygieneRepositoryImpl() }
    single { com.aroa.domain.usecase.sleep.GetSleepGuidanceUseCase() }
    single { com.aroa.domain.usecase.nutrition.GetPhaseNutritionGuideUseCase(get()) }
    single { com.aroa.domain.usecase.hygiene.GetDailyHygieneTipUseCase(get()) }
    single { com.aroa.domain.usecase.hygiene.GetHygieneProductsUseCase(get()) }
    single { com.aroa.domain.usecase.nutrition.GetSeedCyclingProtocolUseCase() }
}
