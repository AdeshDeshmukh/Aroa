package com.aroa.domain.usecase.nutrition

import com.aroa.domain.model.PhaseNutritionGuide
import com.aroa.domain.model.enums.CyclePhase
import com.aroa.domain.repository.NutritionGuideRepository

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

