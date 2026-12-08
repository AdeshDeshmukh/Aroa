package com.aroa.app.data.repository

import com.aroa.app.domain.model.NutrientFood
import com.aroa.app.domain.model.PhaseNutritionGuide
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.repository.NutritionGuideRepository

class NutritionGuideRepositoryImpl : NutritionGuideRepository {

    private val menstrualGuide = PhaseNutritionGuide(
        phase = CyclePhase.MENSTRUAL,
        phaseTitle = "Menstrual Phase Nourishment",
        metabolicSummary = "Your body is shedding the endometrial lining, creating heightened demand for iron, zinc, and warm anti-inflammatory foods.",
        keyFoods = listOf(
            NutrientFood(
                id = "food_lentils",
                name = "Warm Lentils & Bone Broth",
                emoji = "🍲",
                category = "Iron & Collagen",
                whyItHelps = "Rebuilds red blood cells lost through bleeding and provides easy-to-digest amino acids for pelvic recovery.",
                hormonalTarget = "Restores Ferritin & Haemoglobin"
            ),
            NutrientFood(
                id = "food_spinach",
                name = "Dark Leafy Greens (Spinach & Kale)",
                emoji = "🥬",
                category = "Magnesium & Folate",
                whyItHelps = "Magnesium relaxes smooth uterine muscle tissue, directly easing prostaglandin-induced cramps.",
                hormonalTarget = "Spasmolysis & Cramp Relief"
            ),
            NutrientFood(
                id = "food_berries",
                name = "Wild Blueberries & Blackberries",
                emoji = "🫐",
                category = "Polyphenols",
                whyItHelps = "Anthocyanins reduce inflammatory cytokines, soothing systemic fatigue and pelvic aches.",
                hormonalTarget = "Anti-inflammatory Reset"
            ),
            NutrientFood(
                id = "food_pumpkin_seeds",
                name = "Pumpkin & Flax Seeds",
                emoji = "🌰",
                category = "Zinc & Omega-3",
                whyItHelps = "Zinc prepares ovarian follicles for the upcoming cycle while omega-3s downregulate inflammatory prostaglandins.",
                hormonalTarget = "Ovarian Follicular Priming"
            )
        ),
        whatToNourish = listOf(
            "Warm stews, slow-cooked soups, and steeped ginger teas",
            "Pair non-heme iron (greens/lentils) with vitamin C (lemon juice) to triple absorption",
            "Easily digestible cooked root vegetables (carrots, sweet potatoes)"
        ),
        whatToMinimize = listOf(
            "Excessive iced drinks (can increase uterine vasoconstriction and cramping)",
            "Excess salt (exacerbates menstrual fluid retention and bloating)",
            "High-caffeine energy drinks (spikes cortisol during low-estrogen recovery)"
        ),
        hydrationTip = "Drink 2.2L of warm mineral water or ginger tea with a pinch of Celtic sea salt for cellular rehydration."
    )

    private val follicularGuide = PhaseNutritionGuide(
        phase = CyclePhase.FOLLICULAR,
        phaseTitle = "Follicular Phase Nourishment",
        metabolicSummary = "Insulin sensitivity is peak and estradiol is rising. The body thrives on light, vibrant, fermented, and cruciferous foods that support liver clearance.",
        keyFoods = listOf(
            NutrientFood(
                id = "food_broccoli",
                name = "Cruciferous Veggies (Broccoli & Sprouts)",
                emoji = "🥦",
                category = "Sulforaphane & DIM",
                whyItHelps = "Contains Diindolylmethane (DIM) to support liver cytochrome P450 pathway for healthy estrogen metabolism.",
                hormonalTarget = "Estrogen Detoxification & Clearance"
            ),
            NutrientFood(
                id = "food_kimchi",
                name = "Fermented Foods (Kimchi, Sauerkraut, Kefir)",
                emoji = "🫙",
                category = "Probiotics",
                whyItHelps = "Strengthens the estrobolome—gut microbes responsible for modulating free circulating estrogens.",
                hormonalTarget = "Estrobolome & Gut Microbiome"
            ),
            NutrientFood(
                id = "food_avocado",
                name = "Avocado & Extra Virgin Olive Oil",
                emoji = "🥑",
                category = "Monounsaturated Fats",
                whyItHelps = "Healthy lipids provide the essential steroid backbone for maturing ovarian follicles.",
                hormonalTarget = "Steroid Hormone Synthesis"
            ),
            NutrientFood(
                id = "food_sprouts",
                name = "Sprouted Grains & Edamame",
                emoji = "🌱",
                category = "Phytoestrogens",
                whyItHelps = "Gentle plant lignans bind weakly to estrogen receptors, stabilizing smooth upward hormonal curve.",
                hormonalTarget = "Balanced Estradiol Escalation"
            )
        ),
        whatToNourish = listOf(
            "Vibrant raw salads, fresh bowls, and lightly steamed vegetables",
            "Lean protein sources (wild salmon, tofu, pasture-raised eggs)",
            "Complex prebiotic carbohydrates (oats, green bananas, artichokes)"
        ),
        whatToMinimize = listOf(
            "Heavy fried foods that overburden liver detoxification pathways",
            "Artificial sweeteners that disrupt gut estrobolome biodiversity"
        ),
        hydrationTip = "Fresh lemon water and matcha green tea provide clean catechins without jittery adrenal strain."
    )

    private val ovulatoryGuide = PhaseNutritionGuide(
        phase = CyclePhase.OVULATORY,
        phaseTitle = "Ovulatory Phase Nourishment",
        metabolicSummary = "Metabolic rate increases slightly; estrogen peaks alongside a brief testosterone micro-surge. Prioritize glutathione and cellular antioxidant protection.",
        keyFoods = listOf(
            NutrientFood(
                id = "food_salmon",
                name = "Wild Sockeye Salmon",
                emoji = "🐟",
                category = "EPA / DHA & Astaxanthin",
                whyItHelps = "Improves pelvic blood flow, lubricates ovulatory tissues, and supports optimal egg release.",
                hormonalTarget = "Ovulatory Release & Follicular Rupture"
            ),
            NutrientFood(
                id = "food_pomegranate",
                name = "Pomegranate Seeds",
                emoji = "🩸",
                category = "Flavonoids & Nitric Oxide",
                whyItHelps = "Boosts nitric oxide for microvascular perfusion to reproductive organs and enhances stamina.",
                hormonalTarget = "Endometrial Perfusion"
            ),
            NutrientFood(
                id = "food_asparagus",
                name = "Asparagus & Leafy Greens",
                emoji = "🌿",
                category = "Glutathione & Folate",
                whyItHelps = "Shields maturing ovum from oxidative damage and prevents sudden estrogen spikes.",
                hormonalTarget = "Egg Quality & Oocyte Protection"
            ),
            NutrientFood(
                id = "food_berries_antiox",
                name = "Papaya & Citrus",
                emoji = "🍊",
                category = "Vitamin C & Beta-Carotene",
                whyItHelps = "Vitamin C stimulates the corpus luteum formation right after egg release.",
                hormonalTarget = "Corpus Luteum Support"
            )
        ),
        whatToNourish = listOf(
            "High-antioxidant fruits and colourful vegetables",
            "High-quality electrolytes (coconut water with a squeeze of lime)",
            "Adequate dietary fiber to bind and clear the post-ovulatory estrogen surge"
        ),
        whatToMinimize = listOf(
            "Excess alcohol (impairs peak liver enzyme clearance during peak estrogen hours)",
            "Overly dense, sluggish meals during midday peak cognitive hours"
        ),
        hydrationTip = "Replenish with coconut water or electrolyte-infused water to maintain cervical fluid hydration."
    )

    private val lutealGuide = PhaseNutritionGuide(
        phase = CyclePhase.LUTEAL,
        phaseTitle = "Luteal Phase Nourishment",
        metabolicSummary = "Your resting metabolic rate rises by 100–300 kcal/day as progesterone elevates body temperature. Blood sugar dips trigger intense cravings if complex carbs are missing.",
        keyFoods = listOf(
            NutrientFood(
                id = "food_sweet_potato",
                name = "Roasted Sweet Potatoes & Squash",
                emoji = "🍠",
                category = "Slow-Burn Complex Carbs",
                whyItHelps = "Provides sustained glucose to fuel higher metabolic burn and prevents late-afternoon mood crashes.",
                hormonalTarget = "Serotonin Stabilization & Cortisol Buffer"
            ),
            NutrientFood(
                id = "food_dark_chocolate",
                name = "Dark Chocolate (70%+ Cacao)",
                emoji = "🍫",
                category = "Magnesium & Theobromine",
                whyItHelps = "Satisfies natural dopamine cravings while delivering bioavailable magnesium for PMS mood stability.",
                hormonalTarget = "PMS Dopamine & Mood Uplift"
            ),
            NutrientFood(
                id = "food_sunflower_seeds",
                name = "Sunflower & Sesame Seeds",
                emoji = "🌻",
                category = "Selenium & Vitamin E",
                whyItHelps = "Selenium supports thyroid conversion (T4 to T3) while Vitamin E soothes fibrocystic breast tenderness.",
                hormonalTarget = "Breast Tenderness & Progesterone Sustenance"
            ),
            NutrientFood(
                id = "food_chickpeas",
                name = "Chickpeas & Lentils",
                emoji = "🧆",
                category = "Vitamin B6",
                whyItHelps = "Cofactor in progesterone synthesis and prevents excessive premenstrual aldosterone water retention.",
                hormonalTarget = "Natural Diuretic & Bloat Reducer"
            )
        ),
        whatToNourish = listOf(
            "Eat every 3.5 to 4 hours to avoid sudden hypoglycaemic mood irritability",
            "Slow-burning roasted roots, quinoa, brown rice, and oat bakes",
            "Sip calming spearmint or cinnamon tea to stabilize blood glucose spikes"
        ),
        whatToMinimize = listOf(
            "Refined white sugar (causes reactive hypoglycaemia, worsening PMS irritability)",
            "High caffeine after lunch (compounds luteal sleep fragmentation and anxiety)",
            "Excess sodium in packaged snacks (amplifies pre-period fluid retention)"
        ),
        hydrationTip = "Drink dandelion root or hibiscus tea to naturally support gentle lymphatic drainage."
    )

    private val generalGuide = PhaseNutritionGuide(
        phase = CyclePhase.UNKNOWN,
        phaseTitle = "Choose a phase to explore",
        metabolicSummary = "Browse meal ideas for all four phases. Aroa will show a phase-specific guide when an estimate is available.",
        keyFoods = emptyList(),
        whatToNourish = emptyList(),
        whatToMinimize = emptyList(),
        hydrationTip = ""
    )

    override fun getGuideForPhase(phase: CyclePhase): PhaseNutritionGuide {
        return when (phase) {
            CyclePhase.MENSTRUAL -> menstrualGuide
            CyclePhase.FOLLICULAR -> follicularGuide
            CyclePhase.OVULATORY -> ovulatoryGuide
            CyclePhase.LUTEAL -> lutealGuide
            CyclePhase.UNKNOWN -> generalGuide
        }
    }

    override fun getAllGuides(): List<PhaseNutritionGuide> {
        return listOf(menstrualGuide, follicularGuide, ovulatoryGuide, lutealGuide)
    }
}

