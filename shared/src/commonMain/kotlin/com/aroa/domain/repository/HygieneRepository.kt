package com.aroa.domain.repository

import com.aroa.domain.model.HygieneProductGuide
import com.aroa.domain.model.HygieneTip
import com.aroa.domain.model.enums.CyclePhase

interface HygieneRepository {
    fun getDailyHygieneTip(phase: CyclePhase, cycleDay: Int = 1): HygieneTip
    fun getAllTips(): List<HygieneTip>
    fun getProductGuides(): List<HygieneProductGuide>
}
