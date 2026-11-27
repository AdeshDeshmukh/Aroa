# Aroa — Cycle Calculation Specification

> **Status:** Specification (Pre-Implementation)  
> **Module:** `com.aroa.app.domain.calculator`  
> **Design Constraint:** Transparent, auditable, testable. No black-box ML. All predictions labeled as estimates.  
> **Medical Note:** Predictions are NOT suitable for contraception. This must be displayed prominently in UI wherever fertile window or ovulation estimates appear.

---

## 1. Glossary

| Term | Definition |
|---|---|
| **Cycle** | The interval from the first day of menstrual bleeding to the day before the next menstrual bleeding begins. |
| **Cycle Day** | An integer (1-indexed) representing how many days into the current cycle the user is. Day 1 = first day of bleeding. |
| **Cycle Length** | Total number of days in a completed cycle. `= next_period_start - current_period_start` (in days). Typical range: 21–35 days. |
| **Period** | The days of active menstrual bleeding within a cycle. |
| **Period Duration** | Number of consecutive bleeding days (within gap tolerance). Typical range: 2–7 days. |
| **Menstrual Phase** | Days 1 through period_duration. Active bleeding. |
| **Follicular Phase** | From end of period to day before ovulation. Estrogen rising. |
| **Ovulatory Phase** | Estimated ovulation day. Typically 24–48 hours. |
| **Luteal Phase** | From day after ovulation to end of cycle. Progesterone dominant. Fixed length per individual (typically 10–16 days). |
| **Fertile Window** | The 6-day window in which conception is biologically possible (5 days before ovulation + ovulation day). |
| **Regular Cycle** | Cycle length standard deviation (SD) ≤ 4 days across last 3+ cycles. |
| **Irregular Cycle** | SD > 4 days. |
| **Highly Irregular** | SD > 8 days. |
| **Weighted Moving Average (WMA)** | An average that assigns greater weight to more recent observations. |
| **Cold Start** | The state where the user has zero completed cycles. Population defaults are used. |

---

## 2. Cycle Length Calculation

```kotlin
/**
 * A cycle's length is only determined when the NEXT period begins.
 * cycleLength = next_cycle.startDate - this_cycle.startDate (in days)
 */
fun calculateCycleLength(cycleStart: LocalDate, nextCycleStart: LocalDate): Int {
    return ChronoUnit.DAYS.between(cycleStart, nextCycleStart).toInt()
}
```

**Validation Rules:**
- `cycleLength < 15` → Flag as likely data error. Prompt user: "This looks like a very short cycle. Did you mean to log a new period?"
- `cycleLength < 21` → Store but flag as `IRREGULAR`. Include in calculations with warning.
- `cycleLength > 45` → Store but prompt user: "Your cycle seems unusually long. You can exclude this cycle from calculations if it was due to illness, stress, or contraceptive changes."
- `cycleLength > 90` → Strong prompt: Suggest consulting healthcare provider.

---

## 3. Period Duration Calculation

```kotlin
/**
 * Counts consecutive period days starting from cycle start date.
 * Gap tolerance: days with no log between period days are considered
 * part of the same period if gap <= gapToleranceDays (default = 1).
 */
fun calculatePeriodDuration(
    periodDays: List<LocalDate>,
    cycleStartDate: LocalDate,
    gapToleranceDays: Int = 1
): Int {
    if (periodDays.isEmpty()) return 0
    val sorted = periodDays.sorted()
    var duration = 1
    var lastDate = sorted.first()
    for (i in 1 until sorted.size) {
        val gap = ChronoUnit.DAYS.between(lastDate, sorted[i]).toInt()
        if (gap <= gapToleranceDays + 1) {
            duration += gap  // count gap days as part of period
            lastDate = sorted[i]
        } else {
            break  // gap too large, period has ended
        }
    }
    return duration
}
```

**Spotting at boundaries:** Spotting-only days at the very start or very end of a period do NOT affect duration calculation by default (configurable setting in V2).

---

## 4. Historical Averages

### 4.1 Weighted Moving Average (WMA) — Cycle Length

```kotlin
/**
 * Assigns higher weights to more recent cycles.
 * Default weights for up to 6 cycles: [3, 3, 2, 2, 1, 1] (most recent first).
 * Cycles marked isExcludedFromCalculations are skipped entirely.
 */
fun calculateWeightedAverageCycleLength(
    completedCycles: List<Cycle>,   // Sorted newest first, excluded already filtered
    maxCycles: Int = 6
): Double {
    val weights = listOf(3, 3, 2, 2, 1, 1)
    val usable = completedCycles
        .filter { !it.isExcludedFromCalculations && it.cycleLength != null }
        .take(maxCycles)

    if (usable.isEmpty()) return 28.0  // cold start default

    val totalWeight = weights.take(usable.size).sum().toDouble()
    val weightedSum = usable.mapIndexed { index, cycle ->
        cycle.cycleLength!! * weights[index]
    }.sum()

    return weightedSum / totalWeight
}
```

### 4.2 Simple Mean — Period Duration

```kotlin
fun calculateAveragePeriodDuration(cycles: List<Cycle>): Double {
    val durations = cycles.mapNotNull { it.periodDuration }.filter { it > 0 }
    return if (durations.isEmpty()) 5.0 else durations.average()
}
```

### 4.3 Standard Deviation — Cycle Length (Regularity)

```kotlin
fun calculateCycleLengthSD(cycles: List<Cycle>): Double {
    val lengths = cycles.mapNotNull { it.cycleLength }
    if (lengths.size < 2) return 0.0
    val mean = lengths.average()
    val variance = lengths.map { (it - mean).pow(2) }.average()
    return sqrt(variance)
}

fun getCycleRegularity(sd: Double): CycleRegularity = when {
    sd <= 4.0 -> CycleRegularity.REGULAR
    sd <= 8.0 -> CycleRegularity.IRREGULAR
    else -> CycleRegularity.HIGHLY_IRREGULAR
}

enum class CycleRegularity { REGULAR, IRREGULAR, HIGHLY_IRREGULAR }
```

---

## 5. Next Period Prediction

```kotlin
data class PeriodPrediction(
    val predictedStartDate: LocalDate,
    val predictedEndDate: LocalDate,
    val confidenceIntervalDays: Int,
    val basedOnCycleCount: Int,
    val regularity: CycleRegularity,
    val algorithmVersion: String = "aroa-v1.0-wma"
)

fun predictNextPeriod(
    lastPeriodStart: LocalDate,
    completedCycles: List<Cycle>,  // Excludes currently active cycle
    userDefaultCycleLength: Int = 28,
    userDefaultPeriodDuration: Int = 5
): PeriodPrediction {

    val cycleCount = completedCycles.count { !it.isExcludedFromCalculations && it.cycleLength != null }
    val avgCycleLength = calculateWeightedAverageCycleLength(completedCycles)
    val avgPeriodDuration = calculateAveragePeriodDuration(completedCycles)
    val sd = calculateCycleLengthSD(completedCycles)
    val regularity = getCycleRegularity(sd)

    // Confidence interval: wider for fewer cycles and higher SD
    val confidenceInterval = when {
        cycleCount == 0 -> 4
        cycleCount == 1 -> 4
        cycleCount == 2 -> 3
        else -> maxOf(2, sd.roundToInt())
    }

    val predictedStart = lastPeriodStart.plusDays(avgCycleLength.roundToLong())
    val predictedEnd = predictedStart.plusDays(avgPeriodDuration.roundToLong() - 1)

    return PeriodPrediction(
        predictedStartDate = predictedStart,
        predictedEndDate = predictedEnd,
        confidenceIntervalDays = confidenceInterval,
        basedOnCycleCount = cycleCount,
        regularity = regularity
    )
}
```

### Cold Start (Zero Completed Cycles)

When `cycleCount == 0`:
- Use `userDefaultCycleLength` from onboarding (default 28 if skipped).
- Confidence interval = ±4 days.
- Show "Estimated based on your input — log your next period to improve accuracy."

---

## 6. Late Period Detection

```kotlin
fun computeLateDays(predictedStart: LocalDate, today: LocalDate): Int? {
    val diff = ChronoUnit.DAYS.between(predictedStart, today).toInt()
    return if (diff > 0) diff else null   // null = not late
}
```

**UI States triggered by lateness:**

| Days Late | State Label | Suggested Actions |
|---|---|---|
| 1–3 days | "Period is X days late" | "This is within normal variation" |
| 4–7 days | "Period is X days late" | "Log any spotting you notice" |
| 8–14 days | "Period is X days late" | "Consider taking a pregnancy test" |
| 15+ days | "Period is significantly late" | "Consider consulting a healthcare provider" |

> **Never** render alarmist messages. Lateness has many causes (stress, illness, weight change, contraceptives). UI must be calm and informational.

---

## 7. Ovulation Estimation (Calendar Method)

```kotlin
/**
 * Calendar method: Ovulation is estimated to occur (lutealPhaseLength) days
 * before the predicted next period start.
 *
 * WARNING: This is an estimate only. Actual ovulation varies significantly.
 * This method is LESS accurate for irregular cycles.
 * DO NOT use for contraception.
 */
fun estimateOvulationDate(
    predictedNextPeriodStart: LocalDate,
    lutealPhaseLength: Int = 14       // User-configurable: 10–16 days
): LocalDate {
    return predictedNextPeriodStart.minusDays(lutealPhaseLength.toLong())
}
```

**Suppression rules:**
- If `CycleRegularity == HIGHLY_IRREGULAR`: Do not show an ovulation date. Show: "Ovulation timing is unpredictable with your current cycle pattern."
- If `hormonalContraceptiveMode == true`: Suppress entirely. Do not show ovulation or fertile window at all.
- BBT data (V2): If temperature data is available, refine the estimate retroactively after thermal shift detection.

---

## 8. Fertile Window Estimation

```kotlin
/**
 * Fertile window = 6 days: 5 days before ovulation + ovulation day.
 * Biological basis: Sperm survival ~5 days, ovum viability ~24 hours.
 */
fun estimateFertileWindow(ovulationDate: LocalDate): ClosedRange<LocalDate> {
    return ovulationDate.minusDays(5)..ovulationDate
}
```

**Medical Disclaimer (must appear every time fertile window is displayed):**
> *"Fertile window is an estimate based on calendar calculations. It is not a reliable method of contraception. Actual fertile days vary. Consult a healthcare provider for family planning advice."*

---

## 9. Phase Determination

```kotlin
/**
 * Determines the cycle phase for a given cycle day number.
 *
 * @param cycleDay  Current day number in cycle (1 = first day of period)
 * @param periodDuration  Average number of bleeding days
 * @param cycleLength  Average total cycle length
 * @param lutealPhaseLength  Days before next period that luteal phase begins (default 14)
 */
fun determineCyclePhase(
    cycleDay: Int,
    periodDuration: Int = 5,
    cycleLength: Int = 28,
    lutealPhaseLength: Int = 14
): CyclePhase {
    val ovulationDay = (cycleLength - lutealPhaseLength + 1).coerceAtLeast(periodDuration + 1)
    return when {
        cycleDay <= 0 -> CyclePhase.UNKNOWN
        cycleDay <= periodDuration -> CyclePhase.MENSTRUAL
        cycleDay < ovulationDay -> CyclePhase.FOLLICULAR
        cycleDay == ovulationDay -> CyclePhase.OVULATORY
        else -> CyclePhase.LUTEAL
    }
}

enum class CyclePhase {
    MENSTRUAL,    // Active bleeding
    FOLLICULAR,   // Post-period, pre-ovulation
    OVULATORY,    // Estimated ovulation day
    LUTEAL,       // Post-ovulation, pre-period
    UNKNOWN       // Insufficient data
}
```

---

## 10. Handling All Edge Cases

| Edge Case | Detection | Handling |
|---|---|---|
| **Late period** | `today > predictedStart` | Compute and show days late; provide tiered guidance (see Section 6) |
| **Very short cycle (< 21 days)** | `cycleLength < 21` | Store and include in history with IRREGULAR flag; show irregularity warning |
| **Very long cycle (> 45 days)** | `cycleLength > 45` | Prompt user to confirm and optionally exclude; suggest healthcare consultation |
| **Missing months** | Gap between cycles > 90 days | No phantom cycles created; next log starts a fresh cycle; history shows gap |
| **Retroactive period edit** | User changes past period date | Recompute all `Cycle` boundaries affected → trigger `RecalculatePredictionsUseCase` |
| **Breakthrough/intermenstrual bleeding** | Bleeding starts > 10 days after cycle start date | If < gap tolerance from previous period: append to current cycle. If > 10 days from last period end: flag as intermenstrual; don't start new cycle automatically. Prompt user. |
| **First-time user (0 completed cycles)** | `completedCycles.isEmpty()` | With a recorded start, use the saved baseline for the period estimate. Wait for a recorded start before generating an estimate. |
| **Contraceptive mode** | `hormonalContraceptiveMode == true` | Suppress fertile window and ovulation from all UI. Still show period predictions. |
| **Excluded cycle** | `isExcluded == true` | Omit from WMA and SD calculation. Show in history with "Excluded" badge. |
| **Highly irregular (SD > 8)** | `regularity == HIGHLY_IRREGULAR` | Show date range instead of single date. Suppress ovulation estimate. Show doctor consultation suggestion. |
| **Single recorded cycle** | `cycleCount == 1` | Use that cycle's length as estimate. `confidenceInterval = ±4 days`. |

---

## 11. Worked Examples

### Example 1: Regular User — 6 Months of History

**Input:**
| Cycle # | Start Date | Length |
|---|---|---|
| 1 | 2026-01-05 | 27 |
| 2 | 2026-02-01 | 29 |
| 3 | 2026-03-02 | 28 |
| 4 | 2026-03-30 | 30 |
| 5 | 2026-04-29 | 27 |
| 6 | 2026-05-26 | 28 |

**Calculation (WMA, weights [3,3,2,2,1,1] newest first):**
- Weighted sum: `28×3 + 27×3 + 30×2 + 28×2 + 29×1 + 27×1 = 84+81+60+56+29+27 = 337`
- Total weight: `3+3+2+2+1+1 = 12`
- WMA: `337 / 12 = 28.08 ≈ 28 days`
- SD: `≈ 1.1 days` → REGULAR
- Confidence interval: `max(2, 1) = ±2 days`

**Output:**
- Last period start: `2026-05-26`
- Predicted start: `2026-05-26 + 28 = 2026-06-23`
- Predicted range: `2026-06-21 to 2026-06-25`
- Ovulation estimate: `2026-06-23 - 14 = 2026-06-09`
- Fertile window: `2026-06-04 to 2026-06-09`

---

### Example 2: Irregular Cycle User

**Input (last 4 cycles):** Lengths: 32, 24, 38, 27 days

**Calculation:**
- WMA (weights [3,3,2,2], total 10): `27×3 + 38×3 + 24×2 + 32×2 = 81+114+48+64 = 307 / 10 = 30.7 ≈ 31`
- SD: `≈ 5.9 days` → IRREGULAR
- Confidence interval: `max(2, 6) = ±6 days`

**Output:**
- Predicted start: `+31 days` from last period
- Display: "Expected between [date-6] and [date+6]" (13-day window)
- Ovulation: Shown but with extra-strong disclaimer
- User sees IRREGULAR badge

---

### Example 3: Cold Start (New User)

**Input (from onboarding):** Last period: 2026-10-15, Average cycle length: 28 (default, not changed by user)

**Output:**
- WMA: Not applicable (no completed cycles)
- Predicted start: `2026-10-15 + 28 = 2026-11-12`
- Confidence interval: `±4 days`
- Display: "Estimated based on your input — update after logging your next period."

---

### Example 4: Retroactive Edit

**Scenario:** User forgot to log period and now logs Nov 1 as the start of her period, but today is Nov 5.

**Before edit:** Current cycle started Oct 2 (35-day cycle, ongoing).
**After edit (Nov 1 logged as new period start):**
1. `LogPeriodDayUseCase` detects Nov 1 is > `gapToleranceDays` from existing period.
2. Creates new `Cycle` with `startDate = Nov 1`.
3. Updates previous cycle: `endDate = Oct 31`, `cycleLength = Oct 2 to Oct 31 = 29 days`.
4. Triggers `RecalculatePredictionsUseCase` → new WMA includes the newly completed 29-day cycle.

---

### Example 5: Late Period

**Scenario:** Predicted period: Nov 10. Today: Nov 17. No period logged.

**Output:**
- `lateDays = ChronoUnit.DAYS.between(Nov 10, Nov 17) = 7`
- Dashboard shows: "Your period is 7 days late"
- Contextual note: "This can be normal — stress, illness, or weight changes can delay periods."
- Suggestion after 8+ days: "Consider taking a pregnancy test if applicable."
- Prediction not recalculated yet (waiting for user to log actual period start).

---

## 12. Unit Test Specification

```kotlin
// CycleCalculatorTest.kt

// Average calculation
should_return28DayDefault_when_noCompletedCycles()
should_useOnboardingValue_when_noCompletedCycles()
should_calculateCorrectWMA_when_sixRegularCycles()
should_giveMoreWeightToRecentCycles_when_calculatingWMA()
should_excludeMarkedCycles_when_calculatingAverage()
should_useAllAvailableCycles_when_fewerThanSix()

// Standard deviation & regularity
should_returnRegular_when_sdLessThan4()
should_returnIrregular_when_sdBetween4And8()
should_returnHighlyIrregular_when_sdGreaterThan8()
should_returnZeroSD_when_onlyOneCycle()

// Prediction
should_predictCorrectDate_when_regularCycle()
should_widerConfidenceInterval_when_irregularCycle()
should_useDefaultConfidence4_when_coldStart()
should_useConfidence4_when_onlyOneCycle()
should_useConfidence3_when_twoCycles()
should_useSDBasedConfidence_when_threePlusCycles()

// Late period
should_returnNull_when_periodNotLate()
should_returnPositiveDays_when_periodIsLate()
should_returnCorrectLateDays_when_threeDaysLate()

// Phase determination
should_returnMenstrualPhase_when_cycleDay1()
should_returnMenstrualPhase_when_cycleDayEqualsToPeriodDuration()
should_returnFollicularPhase_when_afterPeriodBeforeOvulation()
should_returnOvulatoryPhase_when_cycleDayEqualsOvulationDay()
should_returnLutealPhase_when_afterOvulation()
should_returnUnknown_when_cycleDayIsZero()

// Ovulation & fertile window
should_calculateOvulation14DaysBeforeNextPeriod_when_defaultLutealPhase()
should_adjustOvulation_when_customLutealPhase()
should_fertileWindowStartFiveDaysBeforeOvulation()
should_suppressFertileWindow_when_contraceptiveModeEnabled()
should_suppressFertileWindow_when_highlyIrregular()

// Period duration
should_calculateDuration_when_consecutiveDays()
should_bridgeGap_when_gapWithinTolerance()
should_stopAtGap_when_gapExceedsTolerance()
should_return0_when_noPeriodDays()

// Retroactive edits
should_recalculatePreviousCycleLength_when_newPeriodLoggedRetroactively()
should_updateCycleBoundary_when_periodStartEdited()
```

---

## 13. CycleCalculator Architecture Notes

- `CycleCalculator` is a **stateless, pure Kotlin object** with no Android dependencies.
- All functions are `fun` (not `suspend`) — they operate on already-fetched data lists.
- The ViewModel or UseCase is responsible for fetching data from Room and passing it to the calculator.
- This design makes the calculator **100% unit-testable on JVM** without any Android emulator.

```kotlin
// Pure Kotlin — no Context, no Room, no Android imports
object CycleCalculator {
    fun calculateWeightedAverageCycleLength(cycles: List<Cycle>): Double { ... }
    fun calculateCycleLengthSD(cycles: List<Cycle>): Double { ... }
    fun predictNextPeriod(lastStart: LocalDate, cycles: List<Cycle>): PeriodPrediction { ... }
    fun determineCyclePhase(cycleDay: Int, periodDuration: Int, cycleLength: Int): CyclePhase { ... }
    fun estimateOvulationDate(nextPeriodStart: LocalDate, lutealPhaseLength: Int): LocalDate { ... }
    fun estimateFertileWindow(ovulationDate: LocalDate): ClosedRange<LocalDate> { ... }
    fun computeLateDays(predictedStart: LocalDate, today: LocalDate): Int? { ... }
}
```

