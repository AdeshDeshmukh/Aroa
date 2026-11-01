# Aroa — Development Roadmap

> **Target Platform:** Android  
> **Stack:** Kotlin + Jetpack Compose + Room + Hilt + WorkManager  
> **Developer:** Solo/small team  
> **Goal:** Functional, shippable MVP in approximately 13 weeks

---

## Overview

```mermaid
flowchart LR
    M0[Milestone 0\nScaffolding\nWeek 1] --> M1[Milestone 1\nOnboarding & Data\nWeek 2-3]
    M1 --> M2[Milestone 2\nCalendar & Logging\nWeek 3-5]
    M2 --> M3[Milestone 3\nPredictions & Dashboard\nWeek 5-7]
    M3 --> M4[Milestone 4\nSymptom Logging\nWeek 7-8]
    M4 --> M5[Milestone 5\nHistory & Statistics\nWeek 8-9]
    M5 --> M6[Milestone 6\nReminders\nWeek 9-10]
    M6 --> M7[Milestone 7\nSettings & Privacy\nWeek 10-11]
    M7 --> M8[Milestone 8\nPolish & Release\nWeek 11-13]
    M8 --> V2[V2 Planning]
```

---

## Milestone 0: Project Scaffolding (Week 1)

### Objectives
Establish the project foundation. Every subsequent milestone builds on this. Get this right.

### Tasks
- [ ] Create Android project with Kotlin DSL Gradle (`build.gradle.kts`)
- [ ] Configure `libs.versions.toml` version catalog with all target dependencies
- [ ] Configure Product Flavors: `foss` (F-Droid & GitHub Releases) and `play` (Google Play)
- [ ] Set up Hilt dependency injection (Application class, base modules)
- [ ] Create full package structure: `ui/`, `domain/`, `data/` layers
- [ ] Configure Room database class (`AroaDatabase`) with SQLCipher `SupportFactory`
- [ ] Create `DatabaseKeyProvider` using Android Keystore
- [ ] Set up Proto DataStore for `UserPreferences` (with locale-aware temperature unit & first-day-of-week)
- [ ] Create `AroaTheme` (Material 3 light + dark + AMOLED color schemes)
- [ ] Implement 4-tab bottom navigation with placeholder screens
- [ ] Set up i18n foundation: 100% of user-facing strings externalized in `res/values/strings.xml`
- [ ] Configure ProGuard/R8 rules for release (remove Log calls, keep Room/Hilt annotations)
- [ ] Set up `data_extraction_rules.xml` — disable cloud backup for database
- [ ] Set up GitHub Actions CI: lint, unit tests, debug build on every PR
- [ ] Create `CONTRIBUTING.md` and `LICENSE` (Apache 2.0) file

### Deliverables
- App builds and runs with 4 navigable placeholder tabs
- SQLCipher-encrypted database initializes without crash
- Material 3 theme applied (light and dark)
- CI pipeline green

### Acceptance Criteria
- [ ] `adb shell run-as com.aroa.app ls -la databases/` shows `aroa.db` is non-zero
- [ ] Attempting to open DB with sqlite3 CLI without key fails
- [ ] App navigates between 4 tabs without crash
- [ ] `./gradlew lint` passes with zero errors
- [ ] Unit test suite runs (even with 0 tests — no failures)

### Testing Requirements
- Verify SQLCipher encryption (instrumented test: open DB without key → expect SQLiteException)
- Verify DataStore reads/writes round-trip correctly

---

## Milestone 1: Onboarding & Core Data Layer (Week 2–3)

### Objectives
Implement the onboarding wizard and all core data entities. The data foundation must be correct — everything else depends on it.

### Tasks
- [ ] Implement `UserProfileEntity`, `UserProfileDao`, `UserProfileRepository`
- [ ] Implement `CycleEntity`, `CycleDao`, `CycleRepository`
- [ ] Implement `PeriodDayEntity`, `PeriodDayDao`, `PeriodDayRepository`
- [ ] Implement `AroaTypeConverters` (LocalDate, LocalTime, enums)
- [ ] Seed `SymptomCategory` and `SymptomOption` tables via `RoomDatabase.Callback`
- [ ] Implement `OnboardingViewModel` + `OnboardingUiState`
- [ ] Build Onboarding screen: 3-step Pager (goal selection, period date + cycle length, app lock setup)
- [ ] Wire onboarding completion to: create UserProfile, create first Cycle in Room, set `onboardingCompleted = true` in DataStore
- [ ] Implement first-launch detection: `onboardingCompleted == false` → navigate to Onboarding
- [ ] Implement `GoalType`, `FlowIntensity`, `CyclePhase` enums

### Deliverables
- Functional 3-step onboarding that saves data to encrypted Room DB
- Core entities and DAOs with comprehensive unit tests
- First-launch routing works correctly

### Acceptance Criteria
- [ ] Complete onboarding → `UserProfile` and first `Cycle` exist in DB
- [ ] Re-launch app → onboarding skipped → navigate directly to Dashboard
- [ ] All DAO queries return correct results (verified by unit tests)
- [ ] TypeConverters round-trip: `LocalDate → String → LocalDate` with no data loss

### Testing Requirements
- Unit tests for all DAOs using in-memory Room database
- UI test for onboarding wizard flow (goal selection → date input → finish)

### Dependencies
- Milestone 0 complete

---

## Milestone 2: Period Logging & Calendar View (Week 3–5)

### Objectives
Implement the core interaction: the calendar and period logging. This is the single most important user-facing feature.

### Tasks
- [ ] Build `MonthCalendarGrid` composable: 7-column grid, infinite vertical scroll
- [ ] Implement `CalendarDayState` sealed class and visual state mapping
- [ ] Implement `CalendarViewModel` — load cycle and period day data as `Flow<Map<LocalDate, CalendarDayState>>`
- [ ] Build period logging bottom sheet (`PeriodLogSheet`): 4 flow chips + Save/Remove buttons
- [ ] Implement `LogPeriodDayUseCase`: upsert PeriodDay, detect/create cycle boundaries
- [ ] Implement `RemovePeriodDayUseCase`: delete PeriodDay, update cycle, handle edge cases
- [ ] Implement cycle boundary auto-detection: first period day after gap → new Cycle
- [ ] Implement gap tolerance logic (1-day gap within same period)
- [ ] Implement short cycle warning dialog (< 21 days detected)
- [ ] Implement `DayDetailSheet`: shows existing period log + symptoms for tapped date
- [ ] Handle retroactive period edits: recalculate `Cycle.startDate`, `endDate`, `cycleLength`

### Deliverables
- Fully functional calendar with logged period day visualization
- Period logging (create, edit, delete) working correctly
- Cycle boundary detection works for common cases

### Acceptance Criteria
- [ ] Log period for date → appears on calendar with correct color
- [ ] Remove period → visual clears from calendar, DB updated
- [ ] Log period 30+ days after previous → creates new Cycle record
- [ ] Log period 2 days after previous → appended to same cycle (same period)
- [ ] Retroactive edit: Change Oct 5 period to Oct 3 → previous cycle's `endDate` and `cycleLength` recalculated correctly
- [ ] Short cycle (< 21 days) → warning dialog appears

### Testing Requirements
- Unit tests for cycle boundary detection logic (15+ cases)
- Unit tests for gap tolerance logic
- UI test: Tap calendar date → bottom sheet opens → select flow → save → calendar updates

### Dependencies
- Milestone 1 complete

---

## Milestone 3: Predictions Engine & Dashboard (Week 5–7)

### Objectives
Implement the cycle calculation engine and the dashboard that displays predictions. This is the highest-complexity domain logic.

### Tasks
- [ ] Implement `CycleCalculator` (pure Kotlin object, stateless)
  - [ ] `calculateWeightedAverageCycleLength()`
  - [ ] `calculateAveragePeriodDuration()`
  - [ ] `calculateCycleLengthSD()`
  - [ ] `getCycleRegularity()`
  - [ ] `predictNextPeriod()`
  - [ ] `estimateOvulationDate()`
  - [ ] `estimateFertileWindow()`
  - [ ] `determineCyclePhase()`
  - [ ] `computeLateDays()`
- [ ] Implement `CyclePredictionEntity`, `PredictionDao`, `PredictionRepository`
- [ ] Implement `GeneratePredictionUseCase`: run CycleCalculator → save `CyclePrediction` to DB
- [ ] Implement `RecalculatePredictionsUseCase`: deactivate old prediction → generate new one
- [ ] Implement `PredictionRecalculationWorker` (WorkManager) — triggered after any period log change
- [ ] Implement `GetActivePredictionUseCase`
- [ ] Implement `GetCurrentCycleUseCase` (current cycle day, phase)
- [ ] Build `DashboardScreen` with `AroaCycleRing` hero composable
- [ ] Show on calendar: predicted period days + fertile window + ovulation marker (visual distinction from logged)
- [ ] Implement "late period" detection: show "Period is X days late" on dashboard
- [ ] Show medical disclaimer on all fertile window / ovulation displays
- [ ] Add confidence interval display ("±2 days")

### Deliverables
- Working prediction engine with 25+ unit tests
- Dashboard showing current cycle day, phase, and next period prediction
- Calendar showing predicted future days visually differentiated

### Acceptance Criteria
- [ ] Regular 28-day user → prediction within ±1 day of expected
- [ ] Prediction updates within 2 seconds after any period log
- [ ] "Estimated" label always visible on predictions
- [ ] Medical disclaimer visible on every fertile window display
- [ ] Late period state: correct day count shown, triggered day after predicted start
- [ ] Confidence interval displayed
- [ ] Cold start (no completed cycles): uses onboarding defaults, low-confidence indicator shown

### Testing Requirements
- **25+ unit tests** for `CycleCalculator` (see `CYCLE_CALCULATION_SPEC.md`)
- Integration test: Log period → WorkManager triggers → prediction updated in DB → Dashboard reflects new prediction
- All 5 worked examples from `CYCLE_CALCULATION_SPEC.md` verified as automated tests

### Dependencies
- Milestone 2 complete

---

## Milestone 4: Symptom & Lifestyle Logging (Week 7–8)

### Objectives
Implement the multi-dimensional symptom tracking system and integrate it with the calendar.

### Tasks
- [ ] Implement `DailyLogEntity`, `DailyLogDao`, `DailyLogRepository`
- [ ] Implement `SymptomEntryEntity`, `SymptomEntryDao`
- [ ] Implement `LogSymptomUseCase` (upsert: if entry exists → delete, else insert)
- [ ] Implement `GetDailyLogUseCase`
- [ ] Build `SymptomLogSheet`: categorized chip grid (Pain, Mood, Discharge, Energy, Digestion, Skin, Sex)
- [ ] Build numeric input fields: BBT (float, °C), Weight (float, kg), Sleep (float, hours), Water (int, ml)
- [ ] Build personal notes text field (unlimited length, multiline)
- [ ] Integrate symptom dot indicators on calendar day cells (up to 3 dots, category color-coded)
- [ ] Show symptom summary in `DayDetailSheet`
- [ ] Show today's symptoms on Dashboard "Today Summary" card

### Deliverables
- Full symptom logging integrated with calendar
- All default symptom categories and options seeded correctly

### Acceptance Criteria
- [ ] Select 3 symptoms → they save to DB → visible as dots on calendar
- [ ] Deselect a symptom → entry deleted from DB
- [ ] Notes field: Enter 1000 characters → saves and displays correctly
- [ ] BBT: Enter 36.8 → saves as Float → retrieves as 36.8 (no rounding errors)
- [ ] Open DayDetailSheet → shows all logged symptoms for that date

### Testing Requirements
- Unit tests for `LogSymptomUseCase` (toggle behavior)
- DAO test: Insert, query, and delete SymptomEntry
- UI test: Tap symptom chip → turns selected → saves on close

### Dependencies
- Milestone 2 complete

---

## Milestone 5: Cycle History & Basic Statistics (Week 8–9)

### Tasks
- [ ] Build `CycleHistoryScreen`: chronological list of all cycles
- [ ] Per cycle item: start date, end date, cycle length, period duration, exclude toggle
- [ ] Implement `ExcludeCycleUseCase`: set `isExcluded`, trigger prediction recalculation
- [ ] Build `StatisticsScreen` with time window selector (3mo, 6mo, 12mo, all)
- [ ] Display: average cycle length, average period duration, min/max cycle length, regularity status (Regular/Irregular/Highly Irregular)
- [ ] Build basic bar chart: cycle length per cycle using Compose Canvas (no external chart library for MVP)

### Acceptance Criteria
- [ ] History shows all completed cycles in correct order
- [ ] Exclude toggle: cycle disappears from calculation, prediction updates
- [ ] Statistics accurate: averages match hand-calculated values
- [ ] "< 2 cycles" empty state shown correctly
- [ ] Bar chart renders without crash for 1–24 data points

### Testing Requirements
- Statistical calculation unit tests
- History list: edge case with 0, 1, and 50 cycles

### Dependencies
- Milestone 3 complete

---

## Milestone 6: Reminders & Notifications (Week 9–10)

### Tasks
- [ ] Implement `ReminderEntity`, `ReminderDao`, `ReminderRepository`
- [ ] Implement `ScheduleReminderUseCase` and `CancelReminderUseCase`
- [ ] Build `RemindersScreen`: toggles + time pickers for all reminder types
- [ ] Implement `PeriodReminderWorker` (WorkManager): Fires N days before predicted period start
- [ ] Implement `SymptomLogReminderWorker`: Periodic (24h) at user-set time
- [ ] Implement discreet notification mode in `buildNotification()`
- [ ] Set up notification channels: `period_reminders`, `symptom_logging`
- [ ] Handle Android 13+ `POST_NOTIFICATIONS` permission (request gracefully, explain why)
- [ ] Implement `BootReceiver`: reschedule all enabled reminders after device reboot
- [ ] Implement late period reminder: WorkManager chain watches for no-log state past predicted date

### Acceptance Criteria
- [ ] Period reminder fires at correct time before predicted period
- [ ] Discreet mode: notification shows "Aroa — You have a reminder" on lock screen
- [ ] Reminder survives device reboot (verified with adb reboot + wait)
- [ ] Android 13+: Permission denied gracefully (reminders don't crash, user sees guidance)
- [ ] Disabling reminder in settings → cancels WorkManager job

### Dependencies
- Milestone 3 (needs predictions for period reminder timing)

---

## Milestone 7: Settings, Privacy & App Lock (Week 10–11)

### Tasks
- [ ] Build `SettingsScreen`: all preference toggles and navigation
- [ ] Implement theme switching (Light/Dark/System/AMOLED)
- [ ] Implement `AppLockManager` + biometric/PIN lock screen
- [ ] Implement `DeleteAllDataUseCase` with two-step confirmation UI
- [ ] Implement CSV export (cycle dates + symptoms, no personal identifiers)
- [ ] Implement JSON export (full data dump)
- [ ] Implement encrypted backup (AES-256-GCM with user passphrase)
- [ ] Implement encrypted backup restore + validation
- [ ] Apply `FLAG_SECURE` to all Activity windows containing health data
- [ ] Verify `android:allowBackup="false"` and backup exclusion rules
- [ ] Settings: luteal phase length slider (10–16), first day of week, hormonal contraceptive toggle
- [ ] Final privacy review: confirm zero network calls, zero sensitive Logcat entries

### Acceptance Criteria
- [ ] Biometric lock: app locks after timeout, biometric + PIN both work
- [ ] Lock screen shows zero health data
- [ ] Delete All Data: confirms with "DELETE" text → all tables cleared → app restarts to onboarding
- [ ] CSV export: produces valid CSV, opens in Google Sheets
- [ ] Encrypted backup: export with passphrase → delete all data → restore with same passphrase → data restored
- [ ] Encrypted backup: restore with wrong passphrase → graceful error, no data corruption
- [ ] `adb shell dumpsys package com.aroa.app | grep INTERNET` → NOT found
- [ ] Recent apps thumbnail: does not show cycle data (FLAG_SECURE working)

### Dependencies
- Milestones 1–6 complete

---

## Milestone 8: Polish, Accessibility & MVP Release (Week 11–13)

### Tasks
- [ ] Accessibility audit: TalkBack walkthrough of all screens
- [ ] Content descriptions on all icons and interactive elements
- [ ] Font scaling test: Set system font to 200% — verify no layout breakage
- [ ] Performance profiling: Compose Layout Inspector — find and fix unnecessary recompositions
- [ ] Database query profiling: test with 1000+ period days, 500+ symptom entries — verify no ANR
- [ ] Empty state designs for all screens
- [ ] Error state handling: DB write fails gracefully with user-visible error
- [ ] Loading skeleton screens where applicable
- [ ] Configure release build: minifyEnabled true, ProGuard rules verified
- [ ] Generate release signing configuration
- [ ] Create F-Droid metadata (`/metadata/com.aroa.app.yml`)
- [ ] Write release notes / changelog
- [ ] Final end-to-end test pass (complete user journey from onboarding to history)
- [ ] Security review: verify encryption, FLAG_SECURE, backup exclusion

### Acceptance Criteria
- [ ] Zero crashes in 1 hour of use across core user journeys
- [ ] TalkBack: all screens navigable and announced correctly
- [ ] All MVP features from `PRODUCT_REQUIREMENTS.md` working
- [ ] Release APK < 25 MB
- [ ] Lint: 0 errors, < 10 acceptable warnings (documented)
- [ ] Unit test coverage: Domain layer > 90%, Data layer > 80%

---

## Post-MVP Milestones (Strategic Expansion)

### V2 · Expand — Integrations & Additional Experiences
- **Read-Only Health Connect Integration:** Import steps, sleep, and resting HR into Aroa with runtime permissions (write access postponed).
- **Minimal Pregnancy Mode:** Week-by-week gestational countdown and adapted phase messaging for pregnant users.
- **Additional Languages & Localization:** Community translations leveraging the Day 1 i18n foundation.
- **Advanced Insights & Doctor PDF Report:** Free, unpaywalled PDF summary export for gynecologist visits.
- **Encrypted Backup & Restoration:** Safe migration across devices without cloud accounts.
- **Custom Symptom Tags:** User-created symptoms with custom icons and severity ratings.

### V3 · Differentiate — Partner Ecosystem
- **Secure Partner Invitations:** QR-code handshake protocol with Diffie-Hellman ephemeral key exchange.
- **Self-Hosted Synchronization Relay:** Lightweight, user-deployable sync container (Docker/Go). Strictly zero health data transmitted over plain push notifications.
- **Fine-Grained Sharing Permissions:** Column-level toggles (e.g. share period countdown but hide mood and physical symptoms).
- **Multi-Device Synchronization:** Seamless encrypted sync between the user's own multiple devices via the self-hosted relay.

---

## Open Technical Risks

| Risk | Probability | Impact | Mitigation |
|---|---|---|---|
| SQLCipher integration complexity with Room | Medium | High | Prototype in Milestone 0 before building on top of it |
| WorkManager reminder timing inaccuracy on heavily battery-optimized devices | High | Medium | Use `SCHEDULE_EXACT_ALARM` for period reminders on Android 12+; document limitation |
| Calendar composable performance with large datasets | Medium | Medium | Pre-compute state in ViewModel; LazyGrid with stable keys |
| Cycle boundary detection edge cases (retroactive edits) | High | High | Extensive unit tests (15+ cases) before any UI work |
| Partner E2EE protocol correctness (V3) | High | Critical | Independent security review before V3 implementation |

