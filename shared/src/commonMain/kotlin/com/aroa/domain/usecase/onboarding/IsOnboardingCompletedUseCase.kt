package com.aroa.domain.usecase.onboarding

import com.aroa.data.local.datastore.UserPreferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class IsOnboardingCompletedUseCase constructor(
    private val userPreferencesDataStore: UserPreferencesDataStore
) {
    operator fun invoke(): Flow<Boolean> {
        return userPreferencesDataStore.userPreferences.map { it.onboardingCompleted }
    }
}
