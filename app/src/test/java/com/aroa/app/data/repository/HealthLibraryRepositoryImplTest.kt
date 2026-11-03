package com.aroa.app.data.repository

import com.aroa.app.domain.model.HealthCategory
import kotlinx.coroutines.flow.first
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
        val topics = repository.getAllTopics().first()
        assertEquals(7, topics.size)
        assertTrue(topics.all { it.sections.isNotEmpty() })
        assertTrue(topics.all { it.clinicalTakeaway.isNotBlank() })
    }

    @Test
    fun `getTopicById with valid id returns complete topic`() = runTest {
        val topic = repository.getTopicById("topic_spotting_vs_period").first()
        assertNotNull(topic)
        assertEquals("topic_spotting_vs_period", topic?.id)
        assertTrue(topic?.title?.contains("Spotting vs. Period Flow") == true)
        assertTrue(topic?.sections?.isNotEmpty() == true)
        assertTrue(topic?.clinicalTakeaway?.isNotBlank() == true)
    }

    @Test
    fun `getTopicById with non-existent id returns null`() = runTest {
        val topic = repository.getTopicById("unknown_fake_id").first()
        assertNull(topic)
    }

    @Test
    fun `getTopicsByCategory returns only matching category`() = runTest {
        val fertTopics = repository.getTopicsByCategory(HealthCategory.FERTILITY).first()
        assertTrue(fertTopics.isNotEmpty())
        assertTrue(fertTopics.all { it.category == HealthCategory.FERTILITY })

        val clinicalTopics = repository.getTopicsByCategory(HealthCategory.CLINICAL_GUIDES).first()
        assertTrue(clinicalTopics.isNotEmpty())
        assertTrue(clinicalTopics.all { it.category == HealthCategory.CLINICAL_GUIDES })
    }

    @Test
    fun `searchTopics filters by title, subtitle, or tags`() = runTest {
        val cortisolResults = repository.searchTopics("cortisol").first()
        assertTrue(cortisolResults.any { it.id == "topic_cortisol_delayed_ovulation" })

        val bbtResults = repository.searchTopics("3-over-6").first()
        assertTrue(bbtResults.any { it.id == "topic_bbt_3_over_6_rule" })

        val cervicalResults = repository.searchTopics("cervical").first()
        assertTrue(cervicalResults.any { it.id == "topic_cervical_mucus_grading" })

        val emptyResults = repository.searchTopics("completely_irrelevant_query_12345").first()
        assertTrue(emptyResults.isEmpty())
    }
}
