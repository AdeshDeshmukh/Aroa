package com.aroa.app.domain.calculator

import com.aroa.app.domain.model.FetalSizeMilestone
import com.aroa.app.domain.model.PostpartumStatus
import com.aroa.app.domain.model.PregnancyStatus
import com.aroa.app.domain.model.PrenatalMilestone
import com.aroa.app.domain.model.Trimester
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object PregnancyCalculator {

    const val STANDARD_GESTATION_DAYS = 280L // 40 weeks from LMP (Naegele's rule)
    const val CONCEPTION_GESTATION_DAYS = 266L // 38 weeks from conception/ovulation

    fun calculateDueDate(lmpDate: LocalDate): LocalDate {
        return lmpDate.plusDays(STANDARD_GESTATION_DAYS)
    }

    fun calculateDueDateFromConception(conceptionDate: LocalDate): LocalDate {
        return conceptionDate.plusDays(CONCEPTION_GESTATION_DAYS)
    }

    fun calculatePregnancyStatus(
        lmpDate: LocalDate,
        customDueDate: LocalDate? = null,
        today: LocalDate = LocalDate.now()
    ): PregnancyStatus {
        val edd = customDueDate ?: calculateDueDate(lmpDate)
        val totalDays = ChronoUnit.DAYS.between(lmpDate, today).toInt().coerceAtLeast(0)
        val weeks = totalDays / 7
        val daysInWeek = totalDays % 7
        val daysUntilDue = ChronoUnit.DAYS.between(today, edd).toInt()
        val progress = (totalDays.toFloat() / STANDARD_GESTATION_DAYS.toFloat()).coerceIn(0f, 1f)
        val isPostTerm = today.isAfter(edd)

        val trimester = when {
            weeks < 14 -> Trimester.FIRST
            weeks < 28 -> Trimester.SECOND
            else -> Trimester.THIRD
        }

        val fetalSize = getFetalSizeMilestone(weeks)
        val milestones = getPrenatalMilestones(weeks)
        val nourishmentTip = getNourishmentGuidance(trimester, weeks)

        return PregnancyStatus(
            lmpDate = lmpDate,
            estimatedDueDate = edd,
            gestationalAgeWeeks = weeks,
            gestationalAgeDays = daysInWeek,
            totalGestationalDays = totalDays,
            daysUntilDueDate = daysUntilDue,
            progressFraction = progress,
            trimester = trimester,
            fetalSize = fetalSize,
            upcomingMilestones = milestones,
            dailyNourishmentTip = nourishmentTip,
            isPostTerm = isPostTerm
        )
    }

    fun calculatePostpartumStatus(
        deliveryDate: LocalDate,
        today: LocalDate = LocalDate.now()
    ): PostpartumStatus {
        val totalDays = ChronoUnit.DAYS.between(deliveryDate, today).toInt().coerceAtLeast(0)
        val weeks = totalDays / 7
        val daysInWeek = totalDays % 7

        return when {
            weeks < 2 -> PostpartumStatus(
                deliveryDate = deliveryDate,
                postpartumWeeks = weeks,
                postpartumDays = daysInWeek,
                recoveryStageTitle = "Acute Healing & Bonding (Week 1–2)",
                physicalHealingTip = "Uterine involution is actively occurring. Prioritize horizontal rest, peri-bottle care, gentle hydration, and high-protein bone broths.",
                emotionalSanctuaryTip = "Hormones are adjusting rapidly after placental detachment. Mild weepiness ('baby blues') is biologically expected; surround yourself with quiet support.",
                lochiaPhaseGuidance = "Lochia rubra (bright to dark red flow) is normal. Avoid tampons; use soft postpartum pads only."
            )
            weeks < 6 -> PostpartumStatus(
                deliveryDate = deliveryDate,
                postpartumWeeks = weeks,
                postpartumDays = daysInWeek,
                recoveryStageTitle = "Subacute Restoration (Week 3–6)",
                physicalHealingTip = "Core and pelvic floor muscles are rebuilding stability. Continue gentle diaphragmatic breathing and avoid heavy lifting.",
                emotionalSanctuaryTip = "Accept assistance with household tasks so your circadian rhythm can synchronize with baby's micro-naps.",
                lochiaPhaseGuidance = "Flow transitions to lochia serosa (pinkish/brown) and lochia alba (whitish/yellow). Any sudden bright red heavy bleeding warrants rest and clinical advice."
            )
            else -> PostpartumStatus(
                deliveryDate = deliveryDate,
                postpartumWeeks = weeks,
                postpartumDays = daysInWeek,
                recoveryStageTitle = "Fourth Trimester Maturation (Week 7+)",
                physicalHealingTip = "Attend your comprehensive 6-week postnatal checkup. Discuss iron/ferritin stores, thyroid health, and pelvic floor physical therapy.",
                emotionalSanctuaryTip = "Celebrate your body's profound transformation. Rebuilding stamina takes time, patience, and tender self-compassion.",
                lochiaPhaseGuidance = "Lochia typically resolves. If breastfeeding, first menstrual cycle may be naturally delayed (lactational amenorrhea); continue tracking body signals."
            )
        }
    }

    private fun getFetalSizeMilestone(weeks: Int): FetalSizeMilestone {
        return when (weeks) {
            in 0..4 -> FetalSizeMilestone(weeks, "Poppy Seed", "~1 mm", "< 1 g", "Blastocyst has implanted into the nourishing uterine endometrium.")
            5 -> FetalSizeMilestone(5, "Apple Seed", "~2 mm", "< 1 g", "The neural tube is closing, and the tiny heart begins rhythmic pulsations.")
            6 -> FetalSizeMilestone(6, "Sweet Pea", "~5 mm", "< 1 g", "Facial features, eye spots, and gentle limb buds are budding.")
            7 -> FetalSizeMilestone(7, "Blueberry", "~1.2 cm", "~1 g", "Brain hemispheres are developing rapidly, generating thousands of neurons every minute.")
            8 -> FetalSizeMilestone(8, "Raspberry", "~1.6 cm", "~1 g", "Tiny fingers and toes begin to form; heart rate is beating at ~150-170 bpm.")
            9 -> FetalSizeMilestone(9, "Green Olive", "~2.3 cm", "~2 g", "Embryonic tail has completely disappeared; baby is officially recognized as a fetus.")
            10 -> FetalSizeMilestone(10, "Prune", "~3.1 cm", "~4 g", "Vital organs—kidneys, intestines, brain, and liver—are fully functioning in miniature form.")
            11 -> FetalSizeMilestone(11, "Lime", "~4.1 cm", "~7 g", "Diaphragm forms and baby begins practicing swallowing amniotic fluid.")
            12 -> FetalSizeMilestone(12, "Plum", "~5.4 cm", "~14 g", "Reflexes are awakening: baby curls toes and clenches tiny fists.")
            13 -> FetalSizeMilestone(13, "Peach", "~7.4 cm", "~23 g", "Vocal cords form and unique microscopic fingerprints appear on fingertips.")
            14 -> FetalSizeMilestone(14, "Lemon", "~8.7 cm", "~43 g", "Welcome to the 2nd trimester! Baby can squint, frown, and make gentle facial expressions.")
            15 -> FetalSizeMilestone(15, "Apple", "~10.1 cm", "~70 g", "Bones are ossifying and baby can sense subtle shifts in light through the abdominal wall.")
            16 -> FetalSizeMilestone(16, "Avocado", "~11.6 cm", "~100 g", "Cardiovascular system pumps ~25 quarts of blood daily; eyes can make slow movements.")
            17 -> FetalSizeMilestone(17, "Pomegranate", "~13.0 cm", "~140 g", "Adipose brown fat begins accumulating beneath skin to maintain future warmth.")
            18 -> FetalSizeMilestone(18, "Bell Pepper", "~14.2 cm", "~190 g", "Myelin sheath forms around nerves; you may soon feel the first flutter of movements ('quickening').")
            19 -> FetalSizeMilestone(19, "Mango", "~15.3 cm", "~240 g", "Vernix caseosa—a protective moisturizing barrier—coats baby's delicate skin.")
            20 -> FetalSizeMilestone(20, "Banana", "~25.6 cm", "~300 g", "Halfway milestone! Sensory nerves for taste, smell, hearing, and touch are active.")
            21 -> FetalSizeMilestone(21, "Carrot", "~26.7 cm", "~360 g", "Baby's kicks are becoming coordinated; bone marrow takes over red blood cell production.")
            22 -> FetalSizeMilestone(22, "Papaya", "~27.8 cm", "~430 g", "Inner ear balance system is fully formed; baby can perceive maternal motion and position changes.")
            23 -> FetalSizeMilestone(23, "Grapefruit", "~28.9 cm", "~500 g", "Rapid eye movement (REM) sleep begins; baby is now dreaming in the womb.")
            24 -> FetalSizeMilestone(24, "Cantaloupe", "~30.0 cm", "~600 g", "Viability milestone: pulmonary surfactant is starting to produce in developing alveoli.")
            25 -> FetalSizeMilestone(25, "Cauliflower", "~34.6 cm", "~660 g", "Capillaries fill with blood, giving skin a radiant rosy hue.")
            26 -> FetalSizeMilestone(26, "Lettuce", "~35.6 cm", "~760 g", "Eyelashes grow and baby can open eyes for the first time in response to loud sounds.")
            27 -> FetalSizeMilestone(27, "Acorn Squash", "~36.6 cm", "~875 g", "Lungs can inhale and exhale amniotic fluid rhythmically; final week of the 2nd trimester.")
            28 -> FetalSizeMilestone(28, "Eggplant", "~37.6 cm", "~1.0 kg", "Welcome to the 3rd trimester! Fetal movement kick counting sessions begin.")
            29 -> FetalSizeMilestone(29, "Butternut Squash", "~38.6 cm", "~1.2 kg", "Muscles and lungs continue maturing; head expands to accommodate the rapid brain growth.")
            30 -> FetalSizeMilestone(30, "Cabbage", "~39.9 cm", "~1.3 kg", "Amniotic fluid volume reaches its peak; baby cycles between wakefulness and deep sleep.")
            31 -> FetalSizeMilestone(31, "Coconut", "~41.1 cm", "~1.5 kg", "Central nervous system can regulate body temperature independently.")
            32 -> FetalSizeMilestone(32, "Jicama", "~42.4 cm", "~1.7 kg", "Toenails and fingernails are fully formed; bones are strong yet pliable for birth.")
            33 -> FetalSizeMilestone(33, "Pineapple", "~43.7 cm", "~1.9 kg", "Maternal antibodies pass through placenta, conferring crucial innate immunity.")
            34 -> FetalSizeMilestone(34, "Cantaloupe", "~45.0 cm", "~2.1 kg", "Central nervous system and lungs are in final maturation stages.")
            35 -> FetalSizeMilestone(35, "Honeydew", "~46.2 cm", "~2.4 kg", "Most babies adopt the cephalic (head-down) position in preparation for birth.")
            36 -> FetalSizeMilestone(36, "Romaine Lettuce", "~47.4 cm", "~2.6 kg", "Baby sheds lanugo fine hair; space is tight so movements feel like rolls and strong nudges.")
            37 -> FetalSizeMilestone(37, "Swiss Chard", "~48.6 cm", "~2.9 kg", "Early term milestone reached! Fetal organs are capable of autonomous function.")
            38 -> FetalSizeMilestone(38, "Winter Melon", "~49.8 cm", "~3.1 kg", "Grip strength is remarkably firm; vocal cords ready for the first glorious cry.")
            39 -> FetalSizeMilestone(39, "Mini Watermelon", "~50.7 cm", "~3.3 kg", "Full term milestone! Placenta continues supplying antibodies and nourishment.")
            else -> FetalSizeMilestone(weeks.coerceAtLeast(40), "Sweet Pumpkin", "~51.2 cm", "~3.5 kg", "Your baby is fully grown and ready to meet you! Rest, breathe, and trust your body.")
        }
    }

    private fun getPrenatalMilestones(weeks: Int): List<PrenatalMilestone> {
        val all = listOf(
            PrenatalMilestone(
                title = "Initial Viability & Dating Scan",
                targetWeeks = "Weeks 6–8",
                description = "Confirms intrauterine pregnancy, heartbeat, and precise gestational dating.",
                isCompleted = weeks > 8,
                isCurrent = weeks in 6..8
            ),
            PrenatalMilestone(
                title = "First Trimester Nuchal Screening",
                targetWeeks = "Weeks 11–13",
                description = "Nuchal translucency ultrasound & maternal serum biochemistry.",
                isCompleted = weeks > 13,
                isCurrent = weeks in 11..13
            ),
            PrenatalMilestone(
                title = "Comprehensive Anatomy Ultrasound",
                targetWeeks = "Weeks 18–22",
                description = "Detailed scan of fetal heart chambers, brain, spine, kidneys, and placenta.",
                isCompleted = weeks > 22,
                isCurrent = weeks in 18..22
            ),
            PrenatalMilestone(
                title = "Gestational Glucose Screening",
                targetWeeks = "Weeks 24–28",
                description = "Assesses metabolic glucose tolerance and maternal blood sugar health.",
                isCompleted = weeks > 28,
                isCurrent = weeks in 24..28
            ),
            PrenatalMilestone(
                title = "Daily Kick Counting & Rhogam",
                targetWeeks = "Weeks 28+",
                description = "Monitor 10 distinct fetal movements within 2 hours during active periods.",
                isCompleted = weeks > 36,
                isCurrent = weeks in 28..36
            ),
            PrenatalMilestone(
                title = "Group B Strep (GBS) Screening",
                targetWeeks = "Weeks 35–37",
                description = "Routine prenatal swab to ensure safe intrapartum delivery protection.",
                isCompleted = weeks > 37,
                isCurrent = weeks in 35..37
            ),
            PrenatalMilestone(
                title = "Full Term Birth Preparation",
                targetWeeks = "Weeks 37–40+",
                description = "Hospital bag readiness, birth sanctuary plan, and resting between waves.",
                isCompleted = false,
                isCurrent = weeks >= 37
            )
        )

        return all
    }

    private fun getNourishmentGuidance(trimester: Trimester, weeks: Int): String {
        return when (trimester) {
            Trimester.FIRST -> "Prioritize bioavailable folate (methylfolate), choline (egg yolks), vitamin B6 for nausea comfort, and small frequent nutrient-dense meals."
            Trimester.SECOND -> "Support blood volume expansion with gentle heme/non-heme iron, vitamin C for absorption, calcium, and magnesium to soothe leg tightness."
            Trimester.THIRD -> "Emphasize DHA omega-3 fatty acids for baby's rapid cerebral growth, dates and red raspberry leaf tea (from week 36), and generous hydration."
            Trimester.POSTPARTUM -> "Focus on warm, easily digestible foods: broths, slow-cooked stews, hydration for lactation, and nourishing healthy fats."
        }
    }
}

