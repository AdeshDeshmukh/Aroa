package com.aroa.domain.repository

import com.aroa.domain.model.PhaseNutritionGuide
import com.aroa.domain.model.enums.CyclePhase

interface NutritionGuideRepository {
    fun getGuideForPhase(phase: CyclePhase): PhaseNutritionGuide
    fun getAllGuides(): List<PhaseNutritionGuide>
}
