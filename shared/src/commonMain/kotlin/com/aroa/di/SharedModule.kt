package com.aroa.di

import com.aroa.domain.calculator.CycleCalculator
import com.aroa.sync.SyncClient
import com.aroa.sync.SyncManager
import org.koin.dsl.module

val sharedModule = module {
    single { CycleCalculator }
    single { SyncClient() }
    single { SyncManager(get()) }
}
