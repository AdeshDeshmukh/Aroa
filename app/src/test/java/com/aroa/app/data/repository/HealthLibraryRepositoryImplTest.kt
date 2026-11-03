package com.aroa.app.data.repository

import com.aroa.app.domain.model.HealthCategory
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class HealthLibraryRepositoryImplTest {

    private lateinit var repository: HealthLibraryRepositoryImpl

    @BeforeEach
    fun setUp() {
        repository = HealthLibraryRepositoryImpl()
    }

    @Test
    fun `getAllTopics returns all 7 curated medical guides`() = runTest {
        val topics = repository.getAllTopics()
        assertEquals(7, topics.size)
        assertTrue(topics.all { it.sections.isNotEmpty() })
        assertTrue(topics.all { it.citations.isNotEmpty() })
    }

    @Test
    fun `getTopicById with valid id returns complete topic`() = runTest {
        val topic = repository.getTopicById("spotting_vs_period")
        assertNotNull(topic)
        assertEquals("spotting_vs_period", topic?.id)
        assertEquals("Spotting vs. Period Bleeding: Clinical Distinctions", topic?.title)
        assertTrue(topic?.sections?.isNotEmpty() == true)
        assertTrue(topic?.citations?.isNotEmpty() == true)
    }

    @Test
    fun `getTopicById with non-existent id returns null`() = runTest {
        val topic = repository.getTopicById("unknown_fake_id")
        assertNull(topic)
    }

    @Test
    fun `getTopicsByCategory returns only matching category`() = runTest {
        val fertTopics = repository.getTopicsByCategory(HealthCategory.FERTILITY_CONCEPTION)
        assertTrue(fertTopics.isNotEmpty())
        assertTrue(fertTopics.all { it.category == HealthCategory.FERTILITY_CONCEPTION })

        val conditionTopics = repository.getTopicsByCategory(HealthCategory.CONDITIONS_ADVOCACY)
        assertTrue(conditionTopics.isNotEmpty())
        assertTrue(conditionTopics.all { it.category == HealthCategory.CONDITIONS_ADVOCACY })
    }

    @Test
    fun `searchTopics filters by title, subtitle, summary or tags`() = runTest {
        val cortisolResults = repository.searchTopics("cortisol")
        assertTrue(cortisolResults.any { it.id == "stress_cortisol_ovulation" })

        val bbtResults = repository.searchTopics("3-over-6")
        assertTrue(bbtResults.any { it.id == "bbt_3_over_6_rule" })

        val cervicalResults = repository.searchTopics("egg-white")
        assertTrue(cervicalResults.any { it.id == "cervical_mucus_grading" })

        val emptyResults = repository.searchTopics("completely_irrelevant_query_12345")
        assertTrue(emptyResults.isEmpty())
    }
}
