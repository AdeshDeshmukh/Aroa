package com.aroa.app.di

import com.aroa.app.data.repository.CycleRepositoryImpl
import com.aroa.app.data.repository.PeriodDayRepositoryImpl
import com.aroa.app.data.repository.UserProfileRepositoryImpl
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.PeriodDayRepository
import com.aroa.app.domain.repository.UserProfileRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindUserProfileRepository(
        impl: UserProfileRepositoryImpl
    ): UserProfileRepository

    @Binds
    @Singleton
    abstract fun bindCycleRepository(
        impl: CycleRepositoryImpl
    ): CycleRepository

    @Binds
    @Singleton
    abstract fun bindPeriodDayRepository(
        impl: PeriodDayRepositoryImpl
    ): PeriodDayRepository
}
