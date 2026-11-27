package com.aroa.app.domain.usecase.onboarding

import androidx.room.withTransaction
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.data.local.db.AroaDatabase
import com.aroa.app.data.local.db.entity.CycleEntity
import com.aroa.app.data.local.db.entity.UserProfileEntity
import com.aroa.app.domain.model.enums.GoalType
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CancellationException

class CompleteOnboardingUseCase(
    private val database: AroaDatabase,
    private val preferences: UserPreferencesDataStore
) {
    suspend operator fun invoke(
        goal: GoalType,
        lastPeriodStartDate: LocalDate?,
        averageCycleLength: Int,
        averagePeriodDuration: Int,
        enableBiometricLock: Boolean
    ): Result<Unit> = try {
        require(lastPeriodStartDate == null || lastPeriodStartDate <= LocalDate.now())
        val draftId = preferences.onboardingDraftId()
        val profileDao = database.userProfileDao()
        val cycleDao = database.cycleDao()
        database.withTransaction {
            val profile = profileDao.getUserProfileOnce() ?: UserProfileEntity(id = UUID.randomUUID().toString())
            profileDao.insertOrUpdate(
                profile.copy(
                    onboardingGoal = goal,
                    averageCycleLength = averageCycleLength,
                    averagePeriodDuration = averagePeriodDuration,
                    updatedAt = System.currentTimeMillis()
                )
            )

            val existing = cycleDao.getAllCyclesOnce()
            val draft = existing.singleOrNull()?.takeIf { it.id == draftId }
            if (draft != null && database.periodDayDao().getPeriodDaysForCycleOnce(draft.id).isEmpty()) {
                if (lastPeriodStartDate == null) {
                    cycleDao.delete(draft)
                } else if (draft.startDate != lastPeriodStartDate) {
                    cycleDao.update(draft.copy(startDate = lastPeriodStartDate, updatedAt = System.currentTimeMillis()))
                }
            } else if (lastPeriodStartDate != null && existing.isEmpty()) {
                cycleDao.insertNew(CycleEntity(id = draftId, startDate = lastPeriodStartDate))
            }
        }
        preferences.finishOnboarding(enableBiometricLock)
        Result.success(Unit)
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }
}
