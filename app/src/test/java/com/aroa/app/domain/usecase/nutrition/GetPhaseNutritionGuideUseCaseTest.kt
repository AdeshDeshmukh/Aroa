package com.aroa.app.domain.usecase.nutrition

import com.aroa.app.data.repository.NutritionGuideRepositoryImpl
import com.aroa.app.domain.model.enums.CyclePhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GetPhaseNutritionGuideUseCaseTest {

    private val repository = NutritionGuideRepositoryImpl()
    private val useCase = GetPhaseNutritionGuideUseCase(repository)

    @Test
    fun `menstrual guide targets iron and cramp relief`() {
        val guide = useCase(CyclePhase.MENSTRUAL)

        assertEquals(CyclePhase.MENSTRUAL, guide.phase)
        assertTrue(guide.keyFoods.any { it.name.contains("Lentils", ignoreCase = true) || it.name.contains("Spinach", ignoreCase = true) })
        assertTrue(guide.whatToNourish.isNotEmpty())
        assertTrue(guide.whatToMinimize.isNotEmpty())
    }

    @Test
    fun `follicular guide focuses on cruciferous and gut estrobolome`() {
        val guide = useCase(CyclePhase.FOLLICULAR)

        assertEquals(CyclePhase.FOLLICULAR, guide.phase)
        assertTrue(guide.keyFoods.any { it.category.contains("DIM", ignoreCase = true) || it.category.contains("Probiotics", ignoreCase = true) })
    }

    @Test
    fun `luteal guide targets slow complex carbs and PMS mood stabilization`() {
        val guide = useCase(CyclePhase.LUTEAL)

        assertEquals(CyclePhase.LUTEAL, guide.phase)
        assertTrue(guide.keyFoods.any { it.name.contains("Chocolate", ignoreCase = true) || it.name.contains("Sweet Potato", ignoreCase = true) })
    }

    @Test
    fun `getAll returns all 4 comprehensive guides`() {
        val all = useCase.getAll()
        assertEquals(4, all.size)
    }
}

