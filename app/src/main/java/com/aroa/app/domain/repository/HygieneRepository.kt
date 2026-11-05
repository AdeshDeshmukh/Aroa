package com.aroa.app.domain.repository

import com.aroa.app.domain.model.HygieneProductGuide
import com.aroa.app.domain.model.HygieneTip
import com.aroa.app.domain.model.enums.CyclePhase

interface HygieneRepository {
    fun getDailyHygieneTip(phase: CyclePhase, cycleDay: Int = 1): HygieneTip
    fun getAllTips(): List<HygieneTip>
    fun getProductGuides(): List<HygieneProductGuide>
}

