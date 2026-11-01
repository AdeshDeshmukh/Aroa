# Aroa — Testing Strategy

> **Philosophy:** Test the parts that matter most. Unit test the calculation engine exhaustively. Integration test the data layer. UI test the critical paths. Skip tests that just exercise framework code.

---

## 1. Testing Philosophy

### Test Pyramid

```
         ╱───────────────╲
        ╱  UI Tests (20%)  ╲     ~30 tests  | Compose UI, critical flows
       ╱─────────────────────╲
      ╱ Integration Tests (30%)╲  ~50 tests  | Repository + Room, WorkManager
     ╱─────────────────────────────╲
    ╱     Unit Tests (50%)          ╲  ~100 tests | CycleCalculator, Use Cases, Converters
   └─────────────────────────────────────┘
```

### Guiding Rules
1. **Domain layer has highest test density** — The calculation engine is the core value of Aroa. It must have ≥90% coverage and be tested against documented edge cases.
2. **Tests are fast** — Unit tests run on JVM (no emulator). Only UI tests require device/emulator.
3. **Tests are readable** — Naming convention: `should_[expected]_when_[condition]`
4. **No test should touch the network** — Fake repositories for use case tests; in-memory Room for DAO tests.
5. **Flaky tests are worse than no tests** — Delete or fix a flaky test immediately.

---

## 2. Testing Tools & Configuration

```toml
# libs.versions.toml — test dependencies
[versions]
junit5 = "5.11.3"
junit5-android = "1.5.0"        # JUnit 5 for Android instrumented tests
mockk = "1.13.13"
turbine = "1.1.0"
coroutines-test = "1.9.0"
room-test = "2.7.0"
compose-test = "1.8.0"
hilt-test = "2.52"
paparazzi = "1.3.4"

[libraries]
junit5-api = { group = "org.junit.jupiter", name = "junit-jupiter-api", version.ref = "junit5" }
junit5-engine = { group = "org.junit.jupiter", name = "junit-jupiter-engine", version.ref = "junit5" }
junit5-params = { group = "org.junit.jupiter", name = "junit-jupiter-params", version.ref = "junit5" }
mockk = { group = "io.mockk", name = "mockk", version.ref = "mockk" }
turbine = { group = "app.cash.turbine", name = "turbine", version.ref = "turbine" }
coroutines-test = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-test", version.ref = "coroutines-test" }
room-test = { group = "androidx.room", name = "room-testing", version.ref = "room-test" }
compose-test-junit4 = { group = "androidx.compose.ui", name = "ui-test-junit4", version.ref = "compose-test" }
compose-test-manifest = { group = "androidx.compose.ui", name = "ui-test-manifest", version.ref = "compose-test" }
hilt-test = { group = "com.google.dagger", name = "hilt-android-testing", version.ref = "hilt-test" }
paparazzi = { group = "app.cash.paparazzi", name = "paparazzi", version.ref = "paparazzi" }
```

---

## 3. Unit Tests (Domain Layer)

### 3.1 CycleCalculator — Full Test Specification

File: `domain/calculator/CycleCalculatorTest.kt`

```kotlin
@ExtendWith(MockKExtension::class)
class CycleCalculatorTest {

    // ── Weighted Moving Average ──────────────────────────────────────────────

    @Test fun `should return 28 default when no completed cycles`() {
        val result = CycleCalculator.calculateWeightedAverageCycleLength(emptyList())
        assertThat(result).isEqualTo(28.0)
    }

    @Test fun `should use single cycle length when only one completed cycle`() {
        val cycles = listOf(cycleOf(length = 30))
        val result = CycleCalculator.calculateWeightedAverageCycleLength(cycles)
        assertThat(result).isEqualTo(30.0)
    }

    @Test fun `should calculate correct WMA for six regular cycles`() {
        // Cycles newest-first: 28, 27, 30, 28, 29, 27
        // WMA = (28×3 + 27×3 + 30×2 + 28×2 + 29×1 + 27×1) / 12 = 337/12 = 28.08
        val cycles = listOf(28, 27, 30, 28, 29, 27).map { cycleOf(length = it) }
        val result = CycleCalculator.calculateWeightedAverageCycleLength(cycles)
        assertThat(result).isWithin(0.1).of(28.08)
    }

    @Test fun `should give more weight to recent cycles`() {
        val cycles = listOf(cycleOf(length = 21), cycleOf(length = 35))  // newest=21, older=35
        val result = CycleCalculator.calculateWeightedAverageCycleLength(cycles)
        // WMA = (21×3 + 35×3) / 6 = 28.0 (equal weights for 2 cycles)
        // But more importantly: result should be closer to 21 than to 35
        assertThat(result).isLessThan(28.0)
    }

    @Test fun `should exclude marked cycles from WMA calculation`() {
        val cycles = listOf(
            cycleOf(length = 28, excluded = false),
            cycleOf(length = 60, excluded = true),  // should be ignored
            cycleOf(length = 28, excluded = false)
        )
        val result = CycleCalculator.calculateWeightedAverageCycleLength(cycles)
        assertThat(result).isEqualTo(28.0)
    }

    @Test fun `should use max 6 cycles even when more are available`() {
        val cycles = (1..10).map { cycleOf(length = 28) }
        // Should not throw and should produce same result as 6 cycles
        val result = CycleCalculator.calculateWeightedAverageCycleLength(cycles)
        assertThat(result).isEqualTo(28.0)
    }

    // ── Standard Deviation & Regularity ────────────────────────────────────

    @Test fun `should return 0 SD when only one cycle`() {
        val result = CycleCalculator.calculateCycleLengthSD(listOf(cycleOf(length = 28)))
        assertThat(result).isEqualTo(0.0)
    }

    @Test fun `should return REGULAR when SD is 4 or less`() {
        val result = CycleCalculator.getCycleRegularity(sd = 4.0)
        assertThat(result).isEqualTo(CycleRegularity.REGULAR)
    }

    @Test fun `should return IRREGULAR when SD is between 4 and 8`() {
        val result = CycleCalculator.getCycleRegularity(sd = 6.5)
        assertThat(result).isEqualTo(CycleRegularity.IRREGULAR)
    }

    @Test fun `should return HIGHLY_IRREGULAR when SD exceeds 8`() {
        val result = CycleCalculator.getCycleRegularity(sd = 9.0)
        assertThat(result).isEqualTo(CycleRegularity.HIGHLY_IRREGULAR)
    }

    // ── Next Period Prediction ──────────────────────────────────────────────

    @Test fun `should predict correct next date for regular user`() {
        val lastStart = LocalDate.of(2026, 10, 1)
        val cycles = listOf(28, 28, 28, 28, 28, 28).map { cycleOf(length = it) }
        val prediction = CycleCalculator.predictNextPeriod(lastStart, cycles)
        assertThat(prediction.predictedStartDate).isEqualTo(LocalDate.of(2026, 10, 29))
    }

    @Test fun `should set confidence 4 days when cold start`() {
        val prediction = CycleCalculator.predictNextPeriod(LocalDate.now(), emptyList())
        assertThat(prediction.confidenceIntervalDays).isEqualTo(4)
    }

    @Test fun `should set confidence 4 days when only one cycle`() {
        val prediction = CycleCalculator.predictNextPeriod(LocalDate.now(), listOf(cycleOf(length = 28)))
        assertThat(prediction.confidenceIntervalDays).isEqualTo(4)
    }

    @Test fun `should set confidence 3 days when two cycles`() {
        val cycles = listOf(cycleOf(length = 28), cycleOf(length = 29))
        val prediction = CycleCalculator.predictNextPeriod(LocalDate.now(), cycles)
        assertThat(prediction.confidenceIntervalDays).isEqualTo(3)
    }

    @Test fun `should use SD-based confidence for 3 plus cycles`() {
        val cycles = listOf(28, 34, 22, 30).map { cycleOf(length = it) }  // high SD
        val prediction = CycleCalculator.predictNextPeriod(LocalDate.now(), cycles)
        assertThat(prediction.confidenceIntervalDays).isGreaterThan(3)
    }

    // ── Late Period ────────────────────────────────────────────────────────

    @Test fun `should return null when period is not late`() {
        val predicted = LocalDate.now().plusDays(3)
        assertThat(CycleCalculator.computeLateDays(predicted, LocalDate.now())).isNull()
    }

    @Test fun `should return correct late days count`() {
        val predicted = LocalDate.now().minusDays(5)
        assertThat(CycleCalculator.computeLateDays(predicted, LocalDate.now())).isEqualTo(5)
    }

    // ── Phase Determination ────────────────────────────────────────────────

    @Test fun `should return MENSTRUAL for day 1`() {
        val phase = CycleCalculator.determineCyclePhase(cycleDay = 1, periodDuration = 5, cycleLength = 28)
        assertThat(phase).isEqualTo(CyclePhase.MENSTRUAL)
    }

    @Test fun `should return MENSTRUAL for last day of period`() {
        val phase = CycleCalculator.determineCyclePhase(cycleDay = 5, periodDuration = 5, cycleLength = 28)
        assertThat(phase).isEqualTo(CyclePhase.MENSTRUAL)
    }

    @Test fun `should return FOLLICULAR day after period ends`() {
        val phase = CycleCalculator.determineCyclePhase(cycleDay = 6, periodDuration = 5, cycleLength = 28)
        assertThat(phase).isEqualTo(CyclePhase.FOLLICULAR)
    }

    @Test fun `should return OVULATORY on estimated ovulation day`() {
        // cycleLength=28, luteal=14 → ovulation=day 14
        val phase = CycleCalculator.determineCyclePhase(cycleDay = 14, periodDuration = 5, cycleLength = 28)
        assertThat(phase).isEqualTo(CyclePhase.OVULATORY)
    }

    @Test fun `should return LUTEAL after ovulation day`() {
        val phase = CycleCalculator.determineCyclePhase(cycleDay = 20, periodDuration = 5, cycleLength = 28)
        assertThat(phase).isEqualTo(CyclePhase.LUTEAL)
    }

    @Test fun `should return UNKNOWN for day 0 or negative`() {
        assertThat(CycleCalculator.determineCyclePhase(0, 5, 28)).isEqualTo(CyclePhase.UNKNOWN)
        assertThat(CycleCalculator.determineCyclePhase(-1, 5, 28)).isEqualTo(CyclePhase.UNKNOWN)
    }

    // ── Fertile Window ─────────────────────────────────────────────────────

    @Test fun `should calculate fertile window starting 5 days before ovulation`() {
        val ovulation = LocalDate.of(2026, 11, 15)
        val window = CycleCalculator.estimateFertileWindow(ovulation)
        assertThat(window.start).isEqualTo(LocalDate.of(2026, 11, 10))
        assertThat(window.endInclusive).isEqualTo(ovulation)
    }
}

// Test helper
fun cycleOf(length: Int, excluded: Boolean = false) = Cycle(
    id = UUID.randomUUID().toString(),
    startDate = LocalDate.now().minusDays(30),
    endDate = LocalDate.now(),
    cycleLength = length,
    isExcludedFromCalculations = excluded,
    periodDuration = 5
)
```

---

## 4. Database / Integration Tests

File: `data/local/db/CycleDaoTest.kt`

```kotlin
@RunWith(AndroidJUnit4::class)
class CycleDaoTest {

    private lateinit var db: AroaDatabase
    private lateinit var cycleDao: CycleDao

    @Before
    fun setUp() {
        // In-memory Room DB — no encryption for tests
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AroaDatabase::class.java
        ).allowMainThreadQueries().build()
        cycleDao = db.cycleDao()
    }

    @After fun tearDown() = db.close()

    @Test
    fun `should insert and retrieve cycle by id`() = runTest {
        val cycle = CycleEntity(id = "test-id", startDate = LocalDate.now(), ...)
        cycleDao.insert(cycle)
        val retrieved = cycleDao.getCycleById("test-id")
        assertThat(retrieved).isNotNull()
        assertThat(retrieved!!.startDate).isEqualTo(cycle.startDate)
    }

    @Test
    fun `should return null for current cycle when no cycle has null end date`() = runTest {
        // All cycles have end dates
        cycleDao.insert(CycleEntity(id = "1", endDate = LocalDate.now(), ...))
        val current = cycleDao.getCurrentCycle()
        assertThat(current).isNull()
    }

    @Test
    fun `should return LocalDate correctly through TypeConverter`() = runTest {
        val date = LocalDate.of(2026, 11, 1)
        cycleDao.insert(CycleEntity(id = "1", startDate = date, ...))
        val retrieved = cycleDao.getCycleById("1")
        assertThat(retrieved!!.startDate).isEqualTo(date)
    }
}
```

---

## 5. Use Case Tests

```kotlin
class LogPeriodDayUseCaseTest {

    private val cycleRepository = mockk<CycleRepository>()
    private val periodDayRepository = mockk<PeriodDayRepository>()
    private val recalculate = mockk<RecalculatePredictionsUseCase>(relaxed = true)
    private val useCase = LogPeriodDayUseCase(cycleRepository, periodDayRepository, recalculate)

    @Test
    fun `should create new cycle when no cycle exists for date`() = runTest {
        val date = LocalDate.now()
        coEvery { cycleRepository.findOrCreateCycleForDate(date) } returns Cycle(...)
        coEvery { periodDayRepository.upsertPeriodDay(any()) } returns Unit

        useCase(date, FlowIntensity.MEDIUM)

        coVerify { cycleRepository.findOrCreateCycleForDate(date) }
        coVerify { periodDayRepository.upsertPeriodDay(any()) }
        coVerify { recalculate.invoke() }
    }
}
```

---

## 6. Flow Testing with Turbine

```kotlin
@Test
fun `should emit updated cycle state when period logged`() = runTest {
    val viewModel = DashboardViewModel(...)

    viewModel.uiState.test {
        // Initial state
        val initial = awaitItem()
        assertThat(initial.isLoading).isTrue()

        // After data loads
        val loaded = awaitItem()
        assertThat(loaded.isLoading).isFalse()
        assertThat(loaded.currentCycleDay).isGreaterThan(0)

        cancelAndIgnoreRemainingEvents()
    }
}
```

---

## 7. Compose UI Tests

```kotlin
@RunWith(AndroidJUnit4::class)
class CalendarScreenTest {

    @get:Rule val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `should show period log sheet when calendar date is tapped`() {
        composeTestRule.onNodeWithText("Calendar").performClick()  // Navigate to Calendar tab

        val today = LocalDate.now().dayOfMonth.toString()
        composeTestRule.onNodeWithText(today).performClick()

        // Bottom sheet should appear
        composeTestRule.onNodeWithText("Log Period").assertIsDisplayed()
    }

    @Test
    fun `should display flow intensity chips in period log sheet`() {
        // Navigate to a day and open log sheet
        composeTestRule.onNodeWithText("Log Period").performClick()

        composeTestRule.onNodeWithText("Spotting").assertIsDisplayed()
        composeTestRule.onNodeWithText("Light").assertIsDisplayed()
        composeTestRule.onNodeWithText("Medium").assertIsDisplayed()
        composeTestRule.onNodeWithText("Heavy").assertIsDisplayed()
    }

    @Test
    fun `should complete onboarding and land on dashboard`() {
        // Assumes fresh install state
        composeTestRule.onNodeWithText("Track my cycle").performClick()
        composeTestRule.onNodeWithText("Continue").performClick()
        composeTestRule.onNodeWithText("Continue").performClick()
        composeTestRule.onNodeWithText("Start Aroa").performClick()

        composeTestRule.onNodeWithText("Today").assertIsDisplayed()
    }
}
```

---

## 8. Security Tests

```kotlin
@RunWith(AndroidJUnit4::class)
class EncryptionTest {

    @Test
    fun `should fail to open database without correct passphrase`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val wrongPassphrase = SQLiteDatabase.getBytes("wrongpassword".toCharArray())
        val factory = SupportFactory(wrongPassphrase)

        assertThrows<SQLiteException> {
            Room.databaseBuilder(context, AroaDatabase::class.java, "aroa.db")
                .openHelperFactory(factory)
                .allowMainThreadQueries()
                .build()
                .openHelper.readableDatabase  // Should throw
        }
    }
}
```

---

## 9. Snapshot Testing (V2 — Paparazzi)

```kotlin
class DashboardSnapshotTest {
    @get:Rule val paparazzi = Paparazzi(theme = "Theme.Aroa")

    @Test fun `dashboard light theme regular cycle`() {
        paparazzi.snapshot {
            AroaTheme(themeMode = ThemeMode.LIGHT) {
                DashboardContent(
                    uiState = DashboardUiState(
                        currentCycleDay = 12,
                        currentPhase = CyclePhase.FOLLICULAR,
                        daysUntilNextPeriod = 16,
                        isLoading = false
                    )
                )
            }
        }
    }

    @Test fun `dashboard dark theme late period`() { ... }
    @Test fun `calendar month with mixed states`() { ... }
    @Test fun `empty state statistics screen`() { ... }
}
```

---

## 10. Accessibility Testing

### Automated (Espresso Accessibility Checks)
```kotlin
@RunWith(AndroidJUnit4::class)
class AccessibilityTest {
    @get:Rule val accessibilityValidator = AccessibilityValidator.builder()
        .setRunChecksFromRootView(true)
        .build()

    @Test
    fun `dashboard passes accessibility checks`() {
        // Navigate to dashboard
        // AccessibilityValidator runs automatically after each UI action
    }
}
```

### Manual TalkBack Checklist
- [ ] Navigate all 4 tabs using TalkBack gestures
- [ ] Calendar: Each day announces its date and state ("November 1st, period day. Double tap to view.")
- [ ] AroaCycleRing: Announces "Day 12 of your cycle. Follicular phase. Period in 16 days."
- [ ] Symptom chips: Announces name and selected/unselected state
- [ ] Bottom sheet: Focus traps within sheet; back gesture dismisses

---

## 11. Performance Tests

```kotlin
@RunWith(AndroidJUnit4::class)
class DatabasePerformanceTest {

    @Test
    fun `should load 1000 period days within 500ms`() = runTest {
        // Insert 1000 period days spanning 3 years
        // Measure time to load all as Flow
        val startTime = System.currentTimeMillis()
        val days = periodDayDao.getAllPeriodDays().first()
        val elapsed = System.currentTimeMillis() - startTime
        assertThat(elapsed).isLessThan(500)
        assertThat(days).hasSize(1000)
    }
}
```

---

## 12. Test Naming Convention

```
Format: should_[expectedBehavior]_when_[condition]

Examples:
✅ should_return28DayDefault_when_noCompletedCycles
✅ should_createNewCycle_when_periodLoggedAfterGap
✅ should_showLatePeriodMessage_when_predictedDatePassed
✅ should_excludeCycleFromAverage_when_excludedFlagIsTrue
✅ should_fireNotification_when_periodIsApproaching

❌ testCycleCalculation           — Too vague
❌ test_average                    — Too vague
❌ calculateAverageReturnCorrect   — Missing should/when structure
```

---

## 13. Coverage Targets

| Layer | Target | Priority |
|---|---|---|
| `domain/calculator/CycleCalculator` | ≥ 95% | Critical |
| `domain/usecase/` | ≥ 85% | High |
| `data/local/dao/` | ≥ 80% | High |
| `data/repository/` | ≥ 70% | Medium |
| `ui/` (ViewModels) | ≥ 60% | Medium |
| `ui/` (Composables) | Snapshot tests, not line coverage | Low |

---

## 14. CI Pipeline

```yaml
# .github/workflows/ci.yml (simplified)
name: Aroa CI

on: [push, pull_request]

jobs:
  unit-tests:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { java-version: '21', distribution: 'temurin' }
      - run: ./gradlew test lint --no-daemon
      - run: ./gradlew koverXmlReport  # Coverage report

  build:
    runs-on: ubuntu-latest
    needs: unit-tests
    steps:
      - run: ./gradlew assembleDebug

  ui-tests:
    # Runs on merge to main only (slow)
    runs-on: ubuntu-latest
    if: github.event_name == 'push' && github.ref == 'refs/heads/main'
    steps:
      - uses: reactivecircus/android-emulator-runner@v2
        with:
          api-level: 35
          script: ./gradlew connectedAndroidTest
```

