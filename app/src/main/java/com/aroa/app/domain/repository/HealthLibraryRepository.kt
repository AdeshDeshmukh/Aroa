package com.aroa.app.domain.repository

import com.aroa.app.domain.model.HealthCategory
import com.aroa.app.domain.model.HealthTopic
import kotlinx.coroutines.flow.Flow

interface HealthLibraryRepository {
    fun getAllTopics(): Flow<List<HealthTopic>>
    fun getTopicsByCategory(category: HealthCategory?): Flow<List<HealthTopic>>
    fun searchTopics(query: String, category: HealthCategory? = null): Flow<List<HealthTopic>>
    fun getTopicById(id: String): Flow<HealthTopic?>
}
