package com.aroa.app.domain.usecase.nutrition

import com.aroa.app.domain.model.PhaseNutritionGuide
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.repository.NutritionGuideRepository

class GetPhaseNutritionGuideUseCase(
    private val nutritionGuideRepository: NutritionGuideRepository
) {
    operator fun invoke(phase: CyclePhase): PhaseNutritionGuide {
        return nutritionGuideRepository.getGuideForPhase(phase)
    }

    fun getAll(): List<PhaseNutritionGuide> {
        return nutritionGuideRepository.getAllGuides()
    }
}

