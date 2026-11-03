package com.aroa.app.ui.health

import com.aroa.app.domain.model.HealthCategory
import com.aroa.app.domain.model.HealthTopic
import com.aroa.app.domain.usecase.health.GetHealthTopicsUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HealthLibraryViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val getHealthTopicsUseCase: GetHealthTopicsUseCase = mockk(relaxed = true)
    private lateinit var viewModel: HealthLibraryViewModel

    private val mockTopic = HealthTopic(
        id = "test_topic",
        title = "Test Guide",
        subtitle = "Test Subtitle",
        category = HealthCategory.HORMONES,
        readTimeMinutes = 4,
        sections = emptyList(),
        clinicalTakeaway = "Test clinical takeaway",
        whenToConsultDoctor = "Contact doctor when needed",
        tags = listOf("tag1")
    )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { getHealthTopicsUseCase(null, "") } returns flowOf(listOf(mockTopic))
        viewModel = HealthLibraryViewModel(getHealthTopicsUseCase)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state loads topics successfully`() = runTest {
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.topics.size)
        assertEquals("test_topic", state.topics.first().id)
        assertNull(state.selectedCategory)
        assertEquals("", state.searchQuery)
        assertNull(state.selectedTopic)
    }

    @Test
    fun `onCategorySelected toggles category selection`() = runTest {
        every { getHealthTopicsUseCase(HealthCategory.HORMONES, "") } returns flowOf(listOf(mockTopic))

        viewModel.onCategorySelected(HealthCategory.HORMONES)
        assertEquals(HealthCategory.HORMONES, viewModel.uiState.value.selectedCategory)

        // Toggling same category unselects it (turns into null)
        viewModel.onCategorySelected(HealthCategory.HORMONES)
        assertNull(viewModel.uiState.value.selectedCategory)
    }

    @Test
    fun `onSearchQueryChanged updates query`() = runTest {
        every { getHealthTopicsUseCase(null, "cortisol") } returns flowOf(listOf(mockTopic))

        viewModel.onSearchQueryChanged("cortisol")
        assertEquals("cortisol", viewModel.uiState.value.searchQuery)
    }

    @Test
    fun `onTopicSelected sets active topic and clears`() = runTest {
        viewModel.onTopicSelected(mockTopic)
        assertEquals(mockTopic, viewModel.uiState.value.selectedTopic)

        viewModel.onTopicSelected(null)
        assertNull(viewModel.uiState.value.selectedTopic)
    }
}
