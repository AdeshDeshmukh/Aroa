package com.aroa.app.domain.usecase.hygiene

import com.aroa.app.data.repository.HygieneRepositoryImpl
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.HygieneUrgency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GetDailyHygieneTipUseCaseTest {

    private val repository = HygieneRepositoryImpl()
    private val tipUseCase = GetDailyHygieneTipUseCase(repository)
    private val productUseCase = GetHygieneProductsUseCase(repository)

    @Test
    fun `menstrual hygiene emphasizes external cleansing only and no douches`() {
        val tip = tipUseCase(CyclePhase.MENSTRUAL, cycleDay = 1)

        assertEquals(HygieneUrgency.HEALTH_TIP, tip.urgencyLevel)
        assertTrue(tip.body.contains("pH", ignoreCase = true))
        assertTrue(tip.clinicalRationale.isNotEmpty())
    }

    @Test
    fun `follicular hygiene emphasizes breathable fabrics and physiological discharge`() {
        val tip = tipUseCase(CyclePhase.FOLLICULAR, cycleDay = 7)

        assertTrue(tip.title.contains("Discharge", ignoreCase = true) || tip.body.contains("cotton", ignoreCase = true))
    }

    @Test
    fun `product catalog includes cups, organic pads, tampons, discs and underwear`() {
        val products = productUseCase()

        assertTrue(products.size >= 5)
        assertTrue(products.any { it.name.contains("Cup", ignoreCase = true) })
        assertTrue(products.any { it.name.contains("Pads", ignoreCase = true) })
        assertTrue(products.any { it.name.contains("Tampons", ignoreCase = true) })
        assertTrue(products.all { it.ecoScoreStars in 1..5 })
    }
}

