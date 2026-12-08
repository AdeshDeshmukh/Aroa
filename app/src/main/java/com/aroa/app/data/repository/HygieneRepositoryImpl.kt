package com.aroa.app.data.repository

import com.aroa.app.domain.model.HygieneProductGuide
import com.aroa.app.domain.model.HygieneTip
import com.aroa.app.domain.model.enums.CyclePhase
import com.aroa.app.domain.model.enums.HygieneUrgency
import com.aroa.app.domain.repository.HygieneRepository

class HygieneRepositoryImpl : HygieneRepository {

    private val products = listOf(
        HygieneProductGuide(
            id = "prod_menstrual_cup",
            name = "Medical-Grade Menstrual Cup",
            emoji = "🍷",
            bestForFlow = "Light to Ultra-Heavy Flow",
            changeIntervalHours = "8 – 12 hours max",
            ecoScoreStars = 5,
            howItWorks = "Collects rather than absorbs menstrual fluid, preserving natural vaginal lubrication and mucosal moisture barrier.",
            beginnerTip = "Use the 'punch-down' or 'C-fold' technique; relax pelvic floor muscles completely while inserting.",
            whatToAvoid = "Never pull the stem forcefully without first pinching the base to release the airtight suction seal."
        ),
        HygieneProductGuide(
            id = "prod_organic_pads",
            name = "100% Organic Cotton Pads",
            emoji = "🪶",
            bestForFlow = "All Flow Intensities & Overnight",
            changeIntervalHours = "4 – 6 hours max",
            ecoScoreStars = 3,
            howItWorks = "External absorption with breathable plant-based fibers; minimizes contact irritation and plastic friction.",
            beginnerTip = "Choose non-chlorine bleached, fragrance-free cotton to protect vulvar epidermal pH balance.",
            whatToAvoid = "Do not leave a pad on for more than 6 hours even on light flow days to prevent bacterial proliferation."
        ),
        HygieneProductGuide(
            id = "prod_tampons",
            name = "Organic Cotton Tampons",
            emoji = "🤍",
            bestForFlow = "Swimming, Sports & Active Days",
            changeIntervalHours = "4 – 8 hours strict maximum",
            ecoScoreStars = 2,
            howItWorks = "Internal absorption via compressed organic fiber core expands to capture fluid within vaginal canal.",
            beginnerTip = "Always select the lowest absorbency necessary for your current flow intensity (Regular vs Super).",
            whatToAvoid = "NEVER wear for longer than 8 hours, and never use a tampon for non-menstrual vaginal discharge."
        ),
        HygieneProductGuide(
            id = "prod_menstrual_disc",
            name = "Silicone Menstrual Disc",
            emoji = "🫧",
            bestForFlow = "Heavy Flow & Mess-Free Intimacy",
            changeIntervalHours = "Up to 12 hours",
            ecoScoreStars = 5,
            howItWorks = "Sits higher in the vaginal fornix right below the cervix; held by the pubic bone without suction.",
            beginnerTip = "Squeeze into a figure-8 and insert pointing slightly downward toward your tailbone, then tuck behind pubic bone.",
            whatToAvoid = "Don't rush removal; bear down gently with your pelvic muscles to slide the front rim forward."
        ),
        HygieneProductGuide(
            id = "prod_period_underwear",
            name = "Multi-Layer Period Underwear",
            emoji = "🩲",
            bestForFlow = "Light to Medium Flow & Backup Protection",
            changeIntervalHours = "8 – 12 hours",
            ecoScoreStars = 5,
            howItWorks = "Breathable moisture-wicking top layer, antimicrobial absorbent core, and waterproof polyurethane membrane.",
            beginnerTip = "Rinse in cold water immediately after wearing, then wash on cold gentle cycle without fabric softener.",
            whatToAvoid = "Avoid fabric softeners or heat drying, which breaks down the waterproof polyurethane leak barrier."
        )
    )

    private val menstrualTip = HygieneTip(
        id = "tip_menstrual_ph",
        title = "Vulvar Cleansing & pH Preservation",
        body = "Vaginal pH is naturally acidic (3.8 – 4.5). Menstrual blood has a neutral pH of 7.4, which temporarily alters the local microclimate. Cleanse the external vulva with warm water only—never use soaps, scented washes, or douches internally.",
        phaseApplicability = listOf(CyclePhase.MENSTRUAL),
        urgencyLevel = HygieneUrgency.HEALTH_TIP,
        emoji = "🌸",
        clinicalRationale = "Internal douching strips protective Lactobacillus bacteria, multiplying the risk of Bacterial Vaginosis (BV) and yeast infections tenfold."
    )

    private val follicularTip = HygieneTip(
        id = "tip_follicular_discharge",
        title = "Healthy Discharge & Breathable Fabrics",
        body = "As estrogen rises, you may notice thin, milky or creamy cervical fluid. This is clean, self-cleansing physiological discharge, NOT an infection. Wear breathable 100% cotton underwear and avoid non-breathable synthetic tight leggings.",
        phaseApplicability = listOf(CyclePhase.FOLLICULAR),
        urgencyLevel = HygieneUrgency.INFO,
        emoji = "🕊️",
        clinicalRationale = "Synthetic friction traps moisture and warmth, creating ideal anaerobic conditions for Candida albicans overgrowth."
    )

    private val ovulatoryTip = HygieneTip(
        id = "tip_ovulatory_spinnbarkeit",
        title = "Egg-White Fluid & Intimate Moisture",
        body = "Clear, stretchy 'egg-white' cervical mucus (spinnbarkeit) is your body's fertility peak. It naturally nourishes and protects. If experiencing friction, choose pure water-based or organic aloe personal lubricants without parabens or glycerin.",
        phaseApplicability = listOf(CyclePhase.OVULATORY),
        urgencyLevel = HygieneUrgency.INFO,
        emoji = "💧",
        clinicalRationale = "Glycerin in conventional personal products can break down into sugar within the vagina, triggering post-ovulatory yeast flares."
    )

    private val lutealTip = HygieneTip(
        id = "tip_luteal_sweat",
        title = "Progesterone Thermoregulation & Freshness",
        body = "Higher core body temperature from progesterone activates apocrine and eccrine sweat glands. Change out of sweaty athletic clothes promptly after movement. Sleep without underwear or in loose cotton shorts to let delicate pelvic skin breathe overnight.",
        phaseApplicability = listOf(CyclePhase.LUTEAL),
        urgencyLevel = HygieneUrgency.HEALTH_TIP,
        emoji = "🌿",
        clinicalRationale = "Giving the vulva nocturnal airflow significantly lowers microbial humidity and reduces pre-menstrual itching or heat irritation."
    )

    private val generalTip = HygieneTip(
        id = "tip_general_care",
        title = "Explore period products",
        body = "Compare reusable and disposable products in the care guide at any point in your cycle.",
        phaseApplicability = emptyList(),
        emoji = "🌿",
        clinicalRationale = ""
    )

    override fun getDailyHygieneTip(phase: CyclePhase, cycleDay: Int): HygieneTip {
        return when (phase) {
            CyclePhase.MENSTRUAL -> menstrualTip
            CyclePhase.FOLLICULAR -> follicularTip
            CyclePhase.OVULATORY -> ovulatoryTip
            CyclePhase.LUTEAL -> lutealTip
            CyclePhase.UNKNOWN -> generalTip
        }
    }

    override fun getAllTips(): List<HygieneTip> {
        return listOf(menstrualTip, follicularTip, ovulatoryTip, lutealTip)
    }

    override fun getProductGuides(): List<HygieneProductGuide> {
        return products
    }
}

