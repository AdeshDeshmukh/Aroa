package com.aroa.app.domain.usecase.hygiene

import com.aroa.app.domain.model.HygieneProductGuide
import com.aroa.app.domain.model.HygieneTip
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.repository.HygieneRepository

class GetDailyHygieneTipUseCase(
    private val hygieneRepository: HygieneRepository
) {
    operator fun invoke(phase: CyclePhase, cycleDay: Int = 1): HygieneTip {
        return hygieneRepository.getDailyHygieneTip(phase, cycleDay)
    }

    fun getAllTips(): List<HygieneTip> {
        return hygieneRepository.getAllTips()
    }
}

class GetHygieneProductsUseCase(
    private val hygieneRepository: HygieneRepository
) {
    operator fun invoke(): List<HygieneProductGuide> {
        return hygieneRepository.getProductGuides()
    }
}

