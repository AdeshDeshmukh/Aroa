package com.aroa.app.domain.repository

import com.aroa.app.domain.model.PhaseNutritionGuide
import com.aroa.app.domain.model.enums.CyclePhase

interface NutritionGuideRepository {
    fun getGuideForPhase(phase: CyclePhase): PhaseNutritionGuide
    fun getAllGuides(): List<PhaseNutritionGuide>
}

