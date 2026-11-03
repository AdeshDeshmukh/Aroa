package com.aroa.app.data.repository

import com.aroa.app.domain.model.HealthCategory
import com.aroa.app.domain.model.HealthSection
import com.aroa.app.domain.model.HealthTopic
import com.aroa.app.domain.repository.HealthLibraryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class HealthLibraryRepositoryImpl : HealthLibraryRepository {

    private val curatedTopics: List<HealthTopic> = listOf(
        HealthTopic(
            id = "topic_spotting_vs_period",
            title = "Spotting vs. Period Flow: Deciphering Mid-Cycle Signals",
            subtitle = "Understand what light pink or brown discharge means across your cycle.",
            category = HealthCategory.CYCLE_RHYTHM,
            readTimeMinutes = 4,
            sections = listOf(
                HealthSection(
                    heading = "What Causes Mid-Cycle Spotting?",
                    body = "Spotting is light bleeding that only requires a pantyliner and does not fill a pad. Around days 12–16, a brief mid-cycle estrogen drop occurs just as the follicle ruptures during ovulation. This transient hormonal dip allows microscopic endometrium shedding, which is physiologically benign.",
                    keyHighlight = "Ovulatory spotting typically lasts 12 to 36 hours and is accompanied by stretchy cervical fluid."
                ),
                HealthSection(
                    heading = "Spotting vs. True Menstrual Flow",
                    body = "A true period begins with continuous flow driven by progesterone withdrawal. It starts pink or red, progresses to moderate or heavy flow over 3–7 days, and signals the renewal of your cycle. Spotting, by contrast, is intermittent, brownish (oxidized blood), and lacks menstrual cramping rhythms."
                ),
                HealthSection(
                    heading = "Implantation Bleeding",
                    body = "If conception occurs, blastocyst implantation into the vascular uterine wall can cause very light pink or brown spotting approximately 6–12 days post-ovulation (around Cycle Days 20–26). It lasts 1–2 days and is much lighter than a normal period."
                )
            ),
            clinicalTakeaway = "Occasional ovulatory spotting is a natural hormonal fingerprint. Persistent spotting across consecutive cycles warrants a gentle check of progesterone levels and thyroid health.",
            whenToConsultDoctor = "Contact your clinician if spotting occurs after intercourse, is accompanied by pelvic pain, or continues uninterrupted for more than 7 days.",
            tags = listOf("spotting", "bleeding", "ovulation", "implantation", "flow")
        ),
        HealthTopic(
            id = "topic_cortisol_delayed_ovulation",
            title = "The Cortisol Connection: Why Acute Stress Delays Your Period",
            subtitle = "How the brain's survival instinct temporarily pauses ovulation.",
            category = HealthCategory.HORMONES,
            readTimeMinutes = 5,
            sections = listOf(
                HealthSection(
                    heading = "The Hypothalamic Survival Circuit",
                    body = "Your menstrual cycle is governed by the Hypothalamic-Pituitary-Ovarian (HPO) axis. When you experience acute psychological stress, sleep deprivation, or severe caloric restriction, your adrenal glands flood the bloodstream with cortisol and CRH (Corticotropin-Releasing Hormone).",
                    keyHighlight = "Evolutionarily, your body prioritizes immediate survival over reproduction. Cortisol suppresses GnRH pulsatility."
                ),
                HealthSection(
                    heading = "Why Delayed Ovulation Means a Delayed Period",
                    body = "A common misconception is that stress 'delays your period directly'. In reality, stress delays the follicular phase and the LH surge. Once ovulation finally occurs, the luteal phase remains fixed at 12–16 days. If your period is 10 days late due to stress, it means ovulation occurred 10 days later than usual."
                ),
                HealthSection(
                    heading = "Restoring Hormonal Harmony",
                    body = "Lowering cortisol requires signaling physiological safety to the brain: consistent protein-rich morning nourishment, eliminating high-intensity fasted cardio, getting morning sunlight, and setting calm boundary rituals around sleep."
                )
            ),
            clinicalTakeaway = "Your body is not broken when stress delays your period; it is protecting you. Address the underlying stressor, and the follicular rhythm will re-synchronize.",
            whenToConsultDoctor = "If cycles remain absent for >90 days (secondary amenorrhea) or vary by >20 days regularly, schedule a hormone panel (FSH, LH, Prolactin, DHEA-S).",
            tags = listOf("stress", "cortisol", "delayed ovulation", "irregular cycle", "hpo axis")
        ),
        HealthTopic(
            id = "topic_bbt_3_over_6_rule",
            title = "Demystifying the 3-Over-6 BBT Rule",
            subtitle = "The gold standard for natural ovulation confirmation at home.",
            category = HealthCategory.FERTILITY,
            readTimeMinutes = 6,
            sections = listOf(
                HealthSection(
                    heading = "Why Calendar Apps Guess, but BBT Confirms",
                    body = "Calendar apps use statistical averages to predict when ovulation might occur. Basal Body Temperature (BBT)—measured immediately upon waking before getting out of bed—is the only non-invasive biomarker that biologically proves ovulation has completed.",
                    keyHighlight = "After the follicle ruptures, the corpus luteum produces progesterone, a thermogenic hormone that raises core basal temperature by 0.2°C to 0.5°C."
                ),
                HealthSection(
                    heading = "The Clinical 3-Over-6 Criteria",
                    body = "To confirm ovulation has occurred with high clinical certainty: 1) Identify 6 consecutive low temperatures (the follicular baseline). 2) Draw a coverline 0.05°C (0.1°F) above the highest of these 6 days. 3) Observe 3 consecutive elevated temperatures that stay strictly above this coverline."
                ),
                HealthSection(
                    heading = "Best Practices for Precision",
                    body = "Measure temperature at the same time every morning with a two-decimal basal thermometer after at least 3–4 hours of uninterrupted sleep. Log disruptions like alcohol, travel, or late nights as notes."
                )
            ),
            clinicalTakeaway = "Thermal shift confirms the fertile window has closed. It is an indispensable tool for natural family planning and understanding progesterone vitality.",
            whenToConsultDoctor = "If your luteal temperature shift consistently lasts fewer than 10 days, discuss luteal phase defect and progesterone support with your doctor.",
            tags = listOf("bbt", "temperature", "ovulation", "coverline", "progesterone", "fertility")
        ),
        HealthTopic(
            id = "topic_pms_vs_pmdd",
            title = "PMS vs. PMDD: When Mood Waves Need Clinical Care",
            subtitle = "Differentiating natural premenstrual shifts from severe dysphoria.",
            category = HealthCategory.SYMPTOMS_WELLNESS,
            readTimeMinutes = 5,
            sections = listOf(
                HealthSection(
                    heading = "What is Normal Luteal Mood Variation?",
                    body = "In the mid-to-late luteal phase (days 21–28), progesterone peaks and then declines. It is physiologically normal to feel a desire for quiet sanctuary, reduced social energy, mild fatigue, and transient food cravings. These symptoms do not impair your ability to work or maintain relationships.",
                    keyHighlight = "PMS symptoms are manageable; PMDD causes severe relational distress and functional impairment."
                ),
                HealthSection(
                    heading = "Understanding Premenstrual Dysphoric Disorder (PMDD)",
                    body = "PMDD is an endocrine-neurobiological condition affecting 3–8% of menstruating individuals. It is not caused by 'too much or too little hormone', but by an abnormal cellular sensitivity in the brain's GABA-A receptors to the neurosteroid allopregnanolone."
                ),
                HealthSection(
                    heading = "Key Diagnostic Signs",
                    body = "PMDD is characterized by intense anger, severe depressive episodes, panic attacks, feelings of hopelessness, or severe rejection sensitivity that emerge 7–10 days before menstruation and vanish within 24–48 hours of period onset."
                )
            ),
            clinicalTakeaway = "PMDD is a legitimate neuroendocrine condition, not a personal flaw. Tracking daily mood symptoms across two cycles provides definitive diagnostic evidence.",
            whenToConsultDoctor = "If you experience thoughts of self-harm, uncontrollable rage, or despair that disrupts your career or relationships every month, seek immediate support from a knowledgeable gynecologist or psychiatrist.",
            tags = listOf("pmdd", "pms", "mood", "depression", "anxiety", "luteal")
        ),
        HealthTopic(
            id = "topic_doctor_appointment_pcos_endo",
            title = "Navigating the Gynecologist Appointment for PCOS & Endo",
            subtitle = "How to self-advocate with structured data during clinical visits.",
            category = HealthCategory.CLINICAL_GUIDES,
            readTimeMinutes = 6,
            sections = listOf(
                HealthSection(
                    heading = "The Challenge of Short Medical Consultations",
                    body = "The average clinical appointment lasts only 10 to 15 minutes. When describing chronic pelvic pain or erratic cycles, verbal descriptions can feel dismissed as 'just typical cramps'. Bringing structured, longitudinal logs transforms you from an anxious patient into an empowered clinical collaborator.",
                    keyHighlight = "Doctors respond to objective data: cycle variance in days, bleeding days >8, and pain scores correlated with cycle phase."
                ),
                HealthSection(
                    heading = "Investigating Polycystic Ovary Syndrome (PCOS)",
                    body = "Rotterdam criteria require 2 of 3 features: 1) Irregular/absent ovulation (cycles >35 days). 2) Hyperandrogenism (acne, hirsutism, elevated testosterone/DHEA-S). 3) Polycystic ovarian morphology on transvaginal ultrasound. Request fasting insulin, HbA1c, LH/FSH ratio, and free testosterone."
                ),
                HealthSection(
                    heading = "Investigating Endometriosis",
                    body = "Severe dysmenorrhea that does not respond to NSAIDs, pain with bowel movements during menstruation, or chronic pelvic pain are hallmarks. Standard ultrasounds often miss superficial peritoneal lesions; ask for a referral to a minimally invasive gynecologic surgery (MIGS) specialist."
                )
            ),
            clinicalTakeaway = "Export Aroa's Clinician Report before your visit. You deserve thorough investigation, empathetic listening, and definitive answers for chronic pain.",
            whenToConsultDoctor = "Schedule an appointment if periods cause you to miss work or school, if over-the-counter pain relievers fail, or if cycle variation regularly exceeds 7 days.",
            tags = listOf("doctor", "pcos", "endometriosis", "clinical report", "advocacy", "pain")
        ),
        HealthTopic(
            id = "topic_cervical_mucus_grading",
            title = "Cervical Fluid Fertility Grading: The Billings Method",
            subtitle = "How to observe and interpret the body's natural fertility elixir.",
            category = HealthCategory.FERTILITY,
            readTimeMinutes = 5,
            sections = listOf(
                HealthSection(
                    heading = "The Role of Cervical Mucus in Conception",
                    body = "Sperm cannot survive in the naturally acidic vaginal environment without fertile cervical mucus. Produced by crypts in the cervix under estrogen stimulation, fertile fluid neutralizes acidity, filters abnormal sperm, and creates microscopic swimming channels that sustain sperm for up to 5 days.",
                    keyHighlight = "Clear, stretchy 'egg-white' cervical fluid signifies peak estrogen and imminent ovulation within 24 to 48 hours."
                ),
                HealthSection(
                    heading = "The 5 Key Fluid Stages",
                    body = "1) Dry/None: Post-period baseline. 2) Sticky/Tacky: Thick, pasty, non-elastic (infertile). 3) Creamy: Lotion-like, cloudy, moistening (early fertile). 4) Watery: Clear, slippery, wet sensation (highly fertile). 5) Raw Egg-White (Spinnbarkeit): Stretches 2–5 cm between fingers without breaking (peak fertility)."
                ),
                HealthSection(
                    heading = "How to Log Accurately",
                    body = "Check sensation and fluid on toilet tissue before urinating throughout the day. Log the highest quality fluid observed during that 24-hour window."
                )
            ),
            clinicalTakeaway = "Observing cervical fluid opens a direct window into estrogen surges, providing days of advance notice before the egg is released.",
            whenToConsultDoctor = "Consult a doctor if discharge has a strong fishy odor, causes itching or burning, or is greenish-yellow, which may indicate bacterial vaginosis or an infection.",
            tags = listOf("cervical mucus", "egg white", "fertility", "billings", "conception")
        ),
        HealthTopic(
            id = "topic_postpartum_fourth_trimester",
            title = "The Fourth Trimester: Postpartum Rest & Lochia Healing",
            subtitle = "Nurturing your body through physical restoration after childbirth.",
            category = HealthCategory.CYCLE_RHYTHM,
            readTimeMinutes = 6,
            sections = listOf(
                HealthSection(
                    heading = "Honoring the 5-5-5 Rule for Recovery",
                    body = "The placental wound inside the uterus is approximately the size of an open dinner plate. Traditional cultures universally observe a lying-in period: 5 days in the bed, 5 days on the bed, and 5 days around the bed. Minimizing vertical gravity accelerates pelvic floor and tissue healing.",
                    keyHighlight = "Resting horizontally in the first 2 weeks significantly reduces the incidence of late postpartum hemorrhage and pelvic organ prolapse."
                ),
                HealthSection(
                    heading = "Understanding Lochia Flow Progression",
                    body = "Lochia is normal postpartum uterine shedding: 1) Lochia Rubra (Days 1–4): Heavy dark to bright red flow. 2) Lochia Serosa (Days 5–14): Pinkish-brown, watery discharge. 3) Lochia Alba (Weeks 3–6): Yellowish-white, mild discharge that gradually fades."
                ),
                HealthSection(
                    heading = "Hormones & the Return of Your Period",
                    body = "If exclusively breastfeeding, elevated prolactin suppresses gonadotropins (lactational amenorrhea). Your cycle may not return for 6–18 months. However, ovulation precedes the first period; fertility can return before you bleed."
                )
            ),
            clinicalTakeaway = "Postpartum healing is not a race. Provide your body with bone broths, magnesium, pelvic floor rest, and gentle self-compassion.",
            whenToConsultDoctor = "Seek urgent medical attention if you soak more than 1 large pad per hour for 2 hours, pass clots larger than a golf ball, or develop a fever >38°C (100.4°F).",
            tags = listOf("postpartum", "lochia", "fourth trimester", "recovery", "healing", "breastfeeding")
        )
    )

    override fun getAllTopics(): Flow<List<HealthTopic>> = flowOf(curatedTopics)

    override fun getTopicsByCategory(category: HealthCategory?): Flow<List<HealthTopic>> {
        return if (category == null) {
            flowOf(curatedTopics)
        } else {
            flowOf(curatedTopics.filter { it.category == category })
        }
    }

    override fun searchTopics(query: String, category: HealthCategory?): Flow<List<HealthTopic>> {
        val q = query.trim().lowercase()
        val filtered = curatedTopics.filter { topic ->
            val matchesCategory = category == null || topic.category == category
            val matchesQuery = q.isEmpty() ||
                topic.title.lowercase().contains(q) ||
                topic.subtitle.lowercase().contains(q) ||
                topic.clinicalTakeaway.lowercase().contains(q) ||
                topic.tags.any { it.lowercase().contains(q) } ||
                topic.sections.any { it.heading.lowercase().contains(q) || it.body.lowercase().contains(q) }
            matchesCategory && matchesQuery
        }
        return flowOf(filtered)
    }

    override fun getTopicById(id: String): Flow<HealthTopic?> {
        return flowOf(curatedTopics.find { it.id == id })
    }
}
