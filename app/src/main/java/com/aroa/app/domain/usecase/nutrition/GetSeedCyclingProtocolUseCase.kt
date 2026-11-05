package com.aroa.app.domain.usecase.nutrition

import com.aroa.app.domain.model.SeedCyclingProtocol
import com.aroa.app.domain.model.enums.CyclePhase

class GetSeedCyclingProtocolUseCase {

    operator fun invoke(phase: CyclePhase, cycleDay: Int = 1): SeedCyclingProtocol {
        val isFirstHalf = when (phase) {
            CyclePhase.MENSTRUAL, CyclePhase.FOLLICULAR -> true
            CyclePhase.OVULATORY, CyclePhase.LUTEAL, CyclePhase.UNKNOWN -> cycleDay in 1..14
        }

        return if (isFirstHalf) {
            SeedCyclingProtocol(
                phaseTitle = "Phase 1: Follicular Priming",
                cycleDaysRange = "Days 1–14",
                seeds = "Pumpkin + Flax Seeds",
                emoji = "🌰",
                dailyDose = "1 tbsp ground flaxseeds + 1 tbsp ground pumpkin seeds",
                keyNutrients = "Zinc & Phytoestrogen Lignans",
                hormonalTarget = "Binds excess circulating estrogen while zinc prepares healthy ovarian follicles.",
                culinaryTip = "Grind fresh in a coffee grinder and sprinkle over warm oatmeal, smoothies, or chia pudding."
            )
        } else {
            SeedCyclingProtocol(
                phaseTitle = "Phase 2: Luteal Sustenance",
                cycleDaysRange = "Days 15–28+",
                seeds = "Sunflower + Sesame Seeds",
                emoji = "🌻",
                dailyDose = "1 tbsp raw sunflower seeds + 1 tbsp sesame seeds (or tahini)",
                keyNutrients = "Selenium & Vitamin E",
                hormonalTarget = "Stimulates corpus luteum progesterone synthesis and aids liver detoxification of estrogen to reduce PMS breast soreness.",
                culinaryTip = "Mix into coconut yogurt, salad dressings, or blend into homemade seed butter energy bites."
            )
        }
    }
}
