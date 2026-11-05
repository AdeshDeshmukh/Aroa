package com.aroa.domain.usecase.hygiene

import com.aroa.domain.model.HygieneProductGuide
import com.aroa.domain.model.HygieneTip
import com.aroa.domain.model.enums.CyclePhase
import com.aroa.domain.repository.HygieneRepository

class GetDailyHygieneTipUseCase(
    private val hygieneRepository: HygieneRepository
) {
    operator fun invoke(phase: CyclePhase, cycleDay: Int = 1): HygieneTip {
        return hygieneRepository.getDailyHygieneTip(phase, cycleDay)
    }
}

class GetHygieneProductsUseCase(
    private val hygieneRepository: HygieneRepository
) {
    operator fun invoke(): List<HygieneProductGuide> {
        return hygieneRepository.getProductGuides()
    }
}

