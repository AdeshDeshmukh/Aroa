package com.aroa.app.domain.usecase.health

import com.aroa.app.domain.model.HealthCategory
import com.aroa.app.domain.model.HealthTopic
import com.aroa.app.domain.repository.HealthLibraryRepository
import kotlinx.coroutines.flow.Flow

class GetHealthTopicsUseCase(
    private val healthLibraryRepository: HealthLibraryRepository
) {
    operator fun invoke(category: HealthCategory? = null, searchQuery: String = ""): Flow<List<HealthTopic>> {
        return if (searchQuery.isNotBlank() || category != null) {
            healthLibraryRepository.searchTopics(searchQuery, category)
        } else {
            healthLibraryRepository.getAllTopics()
        }
    }
}
