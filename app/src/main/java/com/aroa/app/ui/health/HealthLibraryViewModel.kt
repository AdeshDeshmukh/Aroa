package com.aroa.app.ui.health

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aroa.app.domain.model.HealthCategory
import com.aroa.app.domain.model.HealthTopic
import com.aroa.app.domain.usecase.health.GetHealthTopicsUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class HealthLibraryViewModel(
    private val getHealthTopicsUseCase: GetHealthTopicsUseCase
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow<HealthCategory?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedTopic = MutableStateFlow<HealthTopic?>(null)

    val uiState: StateFlow<HealthLibraryUiState> = combine(
        _selectedCategory,
        _searchQuery,
        _selectedTopic
    ) { category, query, topic ->
        Triple(category, query, topic)
    }.flatMapLatest { (category, query, topic) ->
        getHealthTopicsUseCase(category, query).combine(MutableStateFlow(topic)) { topics, activeTopic ->
            HealthLibraryUiState(
                topics = topics,
                selectedCategory = category,
                searchQuery = query,
                selectedTopic = activeTopic,
                isLoading = false
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HealthLibraryUiState(isLoading = true)
    )

    fun onCategorySelected(category: HealthCategory?) {
        _selectedCategory.value = if (_selectedCategory.value == category) null else category
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onTopicSelected(topic: HealthTopic?) {
        _selectedTopic.value = topic
    }
}
