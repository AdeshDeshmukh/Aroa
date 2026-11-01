package com.aroa.app.domain.repository

import com.aroa.app.domain.model.SymptomCategory
import kotlinx.coroutines.flow.Flow

interface SymptomRepository {
    fun getCategoriesWithOptions(): Flow<List<SymptomCategory>>
}

