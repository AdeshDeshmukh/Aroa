package com.aroa.app.domain.usecase.sleep

import com.aroa.app.domain.model.SleepGuidance
import com.aroa.app.domain.model.enums.CyclePhase

class GetSleepGuidanceUseCase {

    operator fun invoke(phase: CyclePhase, cycleDay: Int = 1): SleepGuidance? {
        return when (phase) {
            CyclePhase.MENSTRUAL -> SleepGuidance(
                phase = phase,
                idealHoursMin = 8.5,
                idealHoursMax = 9.5,
                phaseHeadline = "Deep Cellular Restoration",
                hormonalWhy = "Estrogen and progesterone are at baseline. Your metabolic energy is heavily allocated toward uterine tissue renewal and hormonal reset.",
                eveningProtocols = listOf(
                    "Apply a warm hot water pack or heating pad to lower pelvis 20 mins before bed",
                    "Sip warm chamomile or tart cherry tea for natural melatonin and spasm relief",
                    "Permit your body 30–60 minutes of additional sleep without alarm pressure"
                ),
                temperatureRecommendation = "Keep bed warm and cozy; lower extremities need thermal comfort during bleeding",
                phaseWarning = "Prostaglandins can cause micro-arousals during early sleep cycles; prioritize relaxed postures."
            )

            CyclePhase.FOLLICULAR -> SleepGuidance(
                phase = phase,
                idealHoursMin = 7.5,
                idealHoursMax = 8.5,
                phaseHeadline = "Efficient Neuroplastic REM Waves",
                hormonalWhy = "Rising estradiol enhances dopamine receptors and REM sleep efficiency. You naturally fall asleep quicker and wake feeling refreshed.",
                eveningProtocols = listOf(
                    "Expose eyes to natural sunlight within 30 minutes of waking to anchor circadian clock",
                    "Light evening reading or creative journaling; mental clarity is elevated",
                    "Maintain a consistent bedtime to capitalize on high cognitive sharpness"
                ),
                temperatureRecommendation = "Comfortable baseline room temperature (19°C – 20°C / 66°F – 68°F)"
            )

            CyclePhase.OVULATORY -> SleepGuidance(
                phase = phase,
                idealHoursMin = 7.0,
                idealHoursMax = 8.0,
                phaseHeadline = "Peak Vitality & High Sensory Energy",
                hormonalWhy = "Estrogen apex and luteinizing hormone surge heighten stamina. You may feel vibrant late into the evening.",
                eveningProtocols = listOf(
                    "Dim overhead lighting 60 minutes prior to sleep to enable melatonin transition",
                    "Complete intense workouts at least 3 hours before bed to allow heart rate to settle",
                    "Use progressive muscle relaxation if thoughts feel rapid or highly active"
                ),
                temperatureRecommendation = "Slightly cool bedroom to balance heightened core metabolic temperature"
            )

            CyclePhase.UNKNOWN -> null

            CyclePhase.LUTEAL -> {
                if (cycleDay >= 23) {
                    SleepGuidance(
                        phase = CyclePhase.LUTEAL,
                        idealHoursMin = 8.5,
                        idealHoursMax = 9.5,
                        phaseHeadline = "Progesterone Thermoregulation & Dreaming",
                        hormonalWhy = "Progesterone stimulates brain GABA pathways (inducing daytime drowsiness) while elevating core body temperature by +0.3°C–0.5°C, which can fragment delta sleep.",
                        eveningProtocols = listOf(
                            "Drop bedroom temperature to 18°C (64°F–65°F) to offset progesterone-induced hyperthermia",
                            "Supplement with magnesium glycinate with a small protein-rich snack to prevent nocturnal glucose drops",
                            "Cut off caffeine completely after 12:00 PM to protect fragile sleep architecture"
                        ),
                        temperatureRecommendation = "Cool room (18°C / 65°F) with breathable natural cotton or linen bedding",
                        phaseWarning = "Late luteal REM fragmentation and vivid dreams are biologically normal; do not stress over waking up briefly."
                    )
                } else {
                    SleepGuidance(
                        phase = CyclePhase.LUTEAL,
                        idealHoursMin = 8.0,
                        idealHoursMax = 9.0,
                        phaseHeadline = "Nesting & Calm Grounding Rest",
                        hormonalWhy = "Corpus luteum progesterone peak calms neural circuits, fostering a natural physiological desire to retreat and nest.",
                        eveningProtocols = listOf(
                            "Switch screens to warm amber blue-light filters 90 minutes before sleep",
                            "Gentle 5-minute legs-up-the-wall or somatic hip opening to release lower back tension",
                            "Sip warm golden milk with turmeric or decaf herbal tea"
                        ),
                        temperatureRecommendation = "Cool, well-ventilated room to counter elevated basal temperature"
                    )
                }
            }
        }
    }
}

