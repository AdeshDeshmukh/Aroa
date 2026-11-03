package com.aroa.app.ui.health

import com.aroa.app.domain.model.HealthCategory
import com.aroa.app.domain.model.HealthTopic

data class HealthLibraryUiState(
    val topics: List<HealthTopic> = emptyList(),
    val selectedCategory: HealthCategory? = null,
    val searchQuery: String = "",
    val selectedTopic: HealthTopic? = null,
    val isLoading: Boolean = false
)
