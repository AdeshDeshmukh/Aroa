package com.aroa.app.domain.usecase.dashboard

import com.aroa.app.domain.model.DailyHormonalInsight
import com.aroa.app.domain.model.HormonalLevelEstimates
import com.aroa.app.domain.model.enums.CyclePhase

class GetDailyHormonalInsightUseCase {

    operator fun invoke(
        cycleDay: Int,
        totalCycleDays: Int = 28,
        periodDuration: Int = 5,
        lutealPhaseLength: Int = 14
    ): DailyHormonalInsight {
        val safeCycleLength = totalCycleDays.coerceAtLeast(20)
        val safePeriodDuration = periodDuration.coerceIn(1, 10)
        val safeLutealLength = lutealPhaseLength.coerceIn(10, 16)
        val safeDay = cycleDay.coerceAtLeast(1)

        val ovulationDay = (safeCycleLength - safeLutealLength + 1).coerceAtLeast(safePeriodDuration + 1)
        val ovulatoryStart = ovulationDay - 1
        val ovulatoryEnd = ovulationDay + 1
        val lateLutealStart = safeCycleLength - 4

        return when {
            // Stage 1: Menstrual Phase (Days 1 .. periodDuration)
            safeDay <= safePeriodDuration -> {
                DailyHormonalInsight(
                    cycleDay = safeDay,
                    cycleLength = safeCycleLength,
                    phase = CyclePhase.MENSTRUAL,
                    subPhaseTitle = "Menstrual Renewal",
                    headline = "Gentle Reset: Prioritizing Deep Nourishment & Rest",
                    energyNarrative = "Your body is dedicating significant metabolic resources to uterine shedding. Progesterone and estrogen are resting at their baseline levels, making this an intuitive, inward-turning phase of clarity.",
                    bodySignal = "Lower resting core body temperature and heightened sensitivity to external stressors.",
                    nutritionTip = "Replenish iron and key trace minerals with warm broths, lentils, dark leafy greens, pumpkin seeds, and warm lemon water.",
                    movementTip = "Choose restorative movement: gentle yin yoga, light walks in nature, or permission to completely rest.",
                    hormonalLevels = HormonalLevelEstimates(
                        estrogenPercent = 18,
                        progesteronePercent = 8,
                        lhPercent = 10,
                        fshPercent = 25
                    )
                )
            }

            // Stage 2: Follicular Phase (periodDuration + 1 .. ovulationDay - 2)
            safeDay < ovulatoryStart -> {
                val progress = (safeDay - safePeriodDuration).toFloat() / (ovulatoryStart - safePeriodDuration).coerceAtLeast(1)
                val estrogenEstimate = (25 + (progress * 50)).toInt().coerceIn(25, 75)

                DailyHormonalInsight(
                    cycleDay = safeDay,
                    cycleLength = safeCycleLength,
                    phase = CyclePhase.FOLLICULAR,
                    subPhaseTitle = "Follicular Awakening",
                    headline = "Estrogen Ascending: Neuroplasticity & Creative Focus",
                    energyNarrative = "Rising estradiol enhances dopamine receptor sensitivity, boosting cognitive sharpness, mental resilience, and social energy. This is your premier window for strategic planning and initiating bold projects.",
                    bodySignal = "Natural stamina increases; cervical fluid transitions from dry to lightly creamy.",
                    nutritionTip = "Support healthy liver estrogen clearance with cruciferous veggies (broccoli, cauliflower, arugula), fermented foods, and healthy omegas.",
                    movementTip = "Ideal time to learn new movement skills, initiate progressive weight training, and push steady cardiovascular endurance.",
                    hormonalLevels = HormonalLevelEstimates(
                        estrogenPercent = estrogenEstimate,
                        progesteronePercent = 10,
                        lhPercent = 22,
                        fshPercent = 45
                    )
                )
            }

            // Stage 3: Ovulatory Surge (ovulationDay - 1 .. ovulationDay + 1)
            safeDay <= ovulatoryEnd -> {
                DailyHormonalInsight(
                    cycleDay = safeDay,
                    cycleLength = safeCycleLength,
                    phase = CyclePhase.OVULATORY,
                    subPhaseTitle = "Peak Ovulatory Radiance",
                    headline = "Peak Ovulatory Surge: Maximum Stamina & Magnetic Vitality",
                    energyNarrative = "Estrogen reaches its apex alongside a brief testosterone micro-surge, unlocking peak verbal fluency, confident expression, and cellular strength.",
                    bodySignal = "Egg-white, clear stretchy cervical mucus (spinnbarkeit); peak conception probability beacon.",
                    nutritionTip = "Fuel your elevated metabolic turnover with antioxidant-rich berries, lean proteins, hydrating electrolytes, and zinc-rich foods.",
                    movementTip = "Power through your highest-intensity workouts, personal best strength lifts, and dynamic athletic sessions.",
                    hormonalLevels = HormonalLevelEstimates(
                        estrogenPercent = 95,
                        progesteronePercent = 25,
                        lhPercent = 95,
                        fshPercent = 70
                    )
                )
            }

            // Stage 4: Mid Luteal Phase (ovulatoryEnd + 1 .. safeCycleLength - 5)
            safeDay <= lateLutealStart -> {
                DailyHormonalInsight(
                    cycleDay = safeDay,
                    cycleLength = safeCycleLength,
                    phase = CyclePhase.LUTEAL,
                    subPhaseTitle = "Mid Luteal Sanctuary",
                    headline = "Progesterone Peak: Calm Grounding & Metabolic Elevation",
                    energyNarrative = "Progesterone synthesized by the corpus luteum stimulates GABA pathways in the brain, fostering calm focus and a desire for grounding routines. Your resting metabolic rate naturally elevates by 100-300 kcal/day.",
                    bodySignal = "Biphasic thermal shift: waking body temperature increases by 0.3°C - 0.5°C; cervical fluid becomes thicker.",
                    nutritionTip = "Nourish your heightened metabolic demand with complex slow-release carbohydrates (sweet potatoes, oats, quinoa), magnesium, and quality protein.",
                    movementTip = "Focus on steady-state endurance, Pilates, moderate resistance training, and grounding outdoor walks.",
                    hormonalLevels = HormonalLevelEstimates(
                        estrogenPercent = 55,
                        progesteronePercent = 90,
                        lhPercent = 12,
                        fshPercent = 10
                    )
                )
            }

            // Stage 5: Late Luteal / Pre-Menstrual (safeCycleLength - 4 .. end or late)
            else -> {
                DailyHormonalInsight(
                    cycleDay = safeDay,
                    cycleLength = safeCycleLength,
                    phase = CyclePhase.LUTEAL,
                    subPhaseTitle = "Pre-Menstrual Transition",
                    headline = "Nesting & Transition: Compassionate Self-Care",
                    energyNarrative = "As progesterone and estrogen levels taper, serotonin levels may experience a subtle shift. Natural boundaries, introspective reflection, and prioritizing calm are deeply healthy biological responses.",
                    bodySignal = "Mild water retention, lower heat dissipation, breast tenderness, or subtle pelvic cues.",
                    nutritionTip = "Soothe cravings with dark chocolate (70%+ cacao), magnesium glycinate, warm ginger or chamomile tea, and potassium-rich foods.",
                    movementTip = "Switch to low-impact somatic flows, gentle mobility, restorative stretching, and calming breathwork.",
                    hormonalLevels = HormonalLevelEstimates(
                        estrogenPercent = 22,
                        progesteronePercent = 28,
                        lhPercent = 6,
                        fshPercent = 12
                    )
                )
            }
        }
    }
}

