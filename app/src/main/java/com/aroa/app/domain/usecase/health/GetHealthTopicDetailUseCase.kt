package com.aroa.app.domain.usecase.health

import com.aroa.app.domain.model.HealthTopic
import com.aroa.app.domain.repository.HealthLibraryRepository
import kotlinx.coroutines.flow.Flow

class GetHealthTopicDetailUseCase(
    private val healthLibraryRepository: HealthLibraryRepository
) {
    operator fun invoke(topicId: String): Flow<HealthTopic?> {
        return healthLibraryRepository.getTopicById(topicId)
    }
}
