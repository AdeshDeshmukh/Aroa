package com.aroa.app.domain.usecase.onboarding

import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class IsOnboardingCompletedUseCase @Inject constructor(
    private val userPreferencesDataStore: UserPreferencesDataStore
) {
    operator fun invoke(): Flow<Boolean> {
        return userPreferencesDataStore.userPreferences.map { it.onboardingCompleted }
    }
}
