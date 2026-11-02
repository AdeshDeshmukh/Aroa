package com.aroa.domain.repository

import com.aroa.domain.model.SymptomCategory
import kotlinx.coroutines.flow.Flow

interface SymptomRepository {
    fun getCategoriesWithOptions(): Flow<List<SymptomCategory>>
}

