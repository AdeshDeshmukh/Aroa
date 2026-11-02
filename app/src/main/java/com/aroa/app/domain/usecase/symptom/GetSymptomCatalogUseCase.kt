package com.aroa.app.domain.usecase.symptom

import com.aroa.app.domain.model.SymptomCategory
import com.aroa.app.domain.repository.SymptomRepository
import kotlinx.coroutines.flow.Flow

class GetSymptomCatalogUseCase constructor(
    private val symptomRepository: SymptomRepository
) {
    operator fun invoke(): Flow<List<SymptomCategory>> {
        return symptomRepository.getCategoriesWithOptions()
    }
}

