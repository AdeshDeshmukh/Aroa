# Aroa — Technical Architecture

> **Stack:** Kotlin · Jetpack Compose · Room + SQLCipher · Hilt · Coroutines + Flow · WorkManager · Navigation Compose  
> **Architecture Pattern:** Clean Architecture (UI → Domain → Data) with Unidirectional Data Flow  
> **Status:** Proposed — Awaiting Approval

---

## 1. Architecture Overview

Aroa uses **Clean Architecture** with three clearly separated layers. Dependencies flow **inward only**: UI knows Domain, Domain knows nothing of UI or Data, Data implements Domain interfaces.

```mermaid
graph TD
    subgraph UI["UI Layer (Jetpack Compose)"]
        S[Screen Composables]
        VM[ViewModels]
    end
    subgraph Domain["Domain Layer (Pure Kotlin)"]
        UC[Use Cases]
        RI[Repository Interfaces]
        CM[CycleCalculator]
        DM[Domain Models]
    end
    subgraph Data["Data Layer (Android)"]
        RP[Repository Implementations]
        DAO[Room DAOs]
        DB[(SQLCipher Room DB)]
        DS[Proto DataStore]
        ENC[Encryption / Keystore]
    end
    subgraph BG["Background"]
        WM[WorkManager]
        BR[Boot Receiver]
        NM[Notification Manager]
    end

    S --> VM
    VM --> UC
    UC --> RI
    UC --> CM
    RI --> RP
    RP --> DAO
    RP --> DS
    DAO --> DB
    DB --> ENC
    WM --> UC
    WM --> NM
    BR --> WM
```

### Key Design Decisions

| Decision | Choice | Rationale |
|---|---|---|
| **UI Framework** | Jetpack Compose | Modern declarative UI, excellent for custom calendar/chart drawing, Material 3 native |
| **State Management** | ViewModel + StateFlow | Official Android recommended, lifecycle-aware, testable |
| **Database** | Room + SQLCipher | Room provides type safety + migrations; SQLCipher adds AES-256 encryption at rest |
| **DI** | Hilt | Official Android DI, excellent Compose integration, less boilerplate than Dagger |
| **Async** | Coroutines + Flow | Kotlin-native, Room returns Flow natively, excellent for reactive UI updates |
| **Background** | WorkManager | Battery-efficient, survives process death, correct choice for reminders and recalculation |
| **Navigation** | Navigation Compose | Type-safe routes, integrates with Hilt for ViewModel scoping |
| **Preferences** | Proto DataStore | Type-safe, coroutines-native, no XML SharedPreferences corruption risk |

---

## 2. Package Structure

```
com.aroa.app/
│
├── AroaApplication.kt              # Hilt application class, DB initialization
│
├── di/                             # Hilt dependency injection modules
│   ├── DatabaseModule.kt           # Provides AroaDatabase, all DAOs
│   ├── RepositoryModule.kt         # Binds repository interfaces to implementations
│   ├── UseCaseModule.kt            # Provides use case instances
│   └── NotificationModule.kt       # Provides NotificationManager wrapper
│
├── ui/
│   ├── theme/
│   │   ├── AroaTheme.kt            # MaterialTheme wrapper with light/dark/AMOLED
│   │   ├── Color.kt                # Full color token definitions
│   │   ├── Typography.kt           # Type scale
│   │   └── Shape.kt                # Corner radius definitions
│   │
│   ├── navigation/
│   │   ├── AroaNavHost.kt          # Root NavHost with nested graphs
│   │   ├── AroaDestinations.kt     # Sealed interface of all routes
│   │   └── AroaBottomBar.kt        # Bottom navigation composable
│   │
│   ├── components/                 # Shared UI components
│   │   ├── AroaCycleRing.kt        # Dashboard hero circular progress
│   │   ├── AroaCalendarDay.kt      # Single calendar day cell
│   │   ├── AroaFlowSelector.kt     # Spotting/Light/Medium/Heavy picker
│   │   ├── AroaSymptomChip.kt      # Selectable symptom chip
│   │   ├── AroaCard.kt             # Elevated card wrapper
│   │   ├── AroaButton.kt           # Styled button variants
│   │   └── AroaBottomSheet.kt      # Styled modal bottom sheet
│   │
│   ├── onboarding/
│   │   ├── OnboardingScreen.kt
│   │   └── OnboardingViewModel.kt
│   │
│   ├── dashboard/
│   │   ├── DashboardScreen.kt
│   │   ├── DashboardViewModel.kt
│   │   └── DashboardUiState.kt
│   │
│   ├── calendar/
│   │   ├── CalendarScreen.kt
│   │   ├── CalendarViewModel.kt
│   │   ├── CalendarUiState.kt
│   │   └── MonthCalendarGrid.kt    # Custom Compose month grid
│   │
│   ├── logging/
│   │   ├── PeriodLogSheet.kt       # Bottom sheet for flow intensity
│   │   ├── SymptomLogSheet.kt      # Bottom sheet for symptom selection
│   │   ├── LoggingViewModel.kt
│   │   └── DayDetailSheet.kt       # View/edit a specific day's data
│   │
│   ├── history/
│   │   ├── CycleHistoryScreen.kt
│   │   └── CycleHistoryViewModel.kt
│   │
│   ├── statistics/
│   │   ├── StatisticsScreen.kt
│   │   └── StatisticsViewModel.kt
│   │
│   └── settings/
│       ├── SettingsScreen.kt
│       ├── SettingsViewModel.kt
│       ├── privacy/
│       │   ├── PrivacySettingsScreen.kt
│       │   └── DataExportScreen.kt
│       ├── reminders/
│       │   └── RemindersScreen.kt
│       └── partner/               # V3
│           ├── PartnerScreen.kt
│           └── PartnerViewModel.kt
│
├── domain/
│   ├── model/                      # Pure Kotlin domain models (no Android imports)
│   │   ├── Cycle.kt
│   │   ├── PeriodDay.kt
│   │   ├── Symptom.kt
│   │   ├── DailyLog.kt
│   │   ├── CyclePrediction.kt
│   │   ├── Reminder.kt
│   │   ├── UserProfile.kt
│   │   └── enums/
│   │       ├── FlowIntensity.kt
│   │       ├── CyclePhase.kt
│   │       ├── GoalType.kt
│   │       └── ReminderType.kt
│   │
│   ├── usecase/
│   │   ├── period/
│   │   │   ├── LogPeriodDayUseCase.kt
│   │   │   ├── RemovePeriodDayUseCase.kt
│   │   │   └── GetPeriodDaysForCycleUseCase.kt
│   │   ├── cycle/
│   │   │   ├── GetCurrentCycleUseCase.kt
│   │   │   ├── GetCycleHistoryUseCase.kt
│   │   │   ├── ExcludeCycleFromCalculationsUseCase.kt
│   │   │   └── RecalculatePredictionsUseCase.kt
│   │   ├── prediction/
│   │   │   ├── GetActivePredictionUseCase.kt
│   │   │   └── GeneratePredictionUseCase.kt
│   │   ├── symptom/
│   │   │   ├── LogSymptomUseCase.kt
│   │   │   └── GetDailyLogUseCase.kt
│   │   └── reminder/
│   │       ├── ScheduleReminderUseCase.kt
│   │       └── CancelReminderUseCase.kt
│   │
│   ├── calculator/
│   │   ├── CycleCalculator.kt      # Pure stateless calculation engine
│   │   ├── CycleStatistics.kt      # Average, SD, regularity computation
│   │   └── PhaseCalculator.kt      # Determine phase from cycle day
│   │
│   └── repository/                 # Interfaces only — implementations in data/
│       ├── CycleRepository.kt
│       ├── PeriodDayRepository.kt
│       ├── SymptomRepository.kt
│       ├── PredictionRepository.kt
│       ├── ReminderRepository.kt
│       └── UserProfileRepository.kt
│
└── data/
    ├── local/
    │   ├── db/
    │   │   ├── AroaDatabase.kt         # Room database class, SQLCipher setup
    │   │   ├── entity/                 # Room @Entity classes
    │   │   │   ├── CycleEntity.kt
    │   │   │   ├── PeriodDayEntity.kt
    │   │   │   ├── SymptomCategoryEntity.kt
    │   │   │   ├── SymptomOptionEntity.kt
    │   │   │   ├── DailyLogEntity.kt
    │   │   │   ├── SymptomEntryEntity.kt
    │   │   │   ├── CyclePredictionEntity.kt
    │   │   │   ├── ReminderEntity.kt
    │   │   │   └── UserProfileEntity.kt
    │   │   ├── dao/                    # Room @Dao interfaces
    │   │   │   ├── CycleDao.kt
    │   │   │   ├── PeriodDayDao.kt
    │   │   │   ├── SymptomDao.kt
    │   │   │   ├── DailyLogDao.kt
    │   │   │   ├── PredictionDao.kt
    │   │   │   ├── ReminderDao.kt
    │   │   │   └── UserProfileDao.kt
    │   │   ├── converter/
    │   │   │   └── AroaTypeConverters.kt
    │   │   └── migration/
    │   │       └── DatabaseMigrations.kt
    │   │
    │   ├── datastore/
    │   │   ├── UserPreferencesDataStore.kt
    │   │   └── user_preferences.proto  # Proto DataStore schema
    │   │
    │   └── encryption/
    │       ├── DatabaseKeyProvider.kt  # Android Keystore → SQLCipher key
    │       └── BackupEncryption.kt     # AES-256-GCM for backup files
    │
    ├── repository/                     # Repository implementations
    │   ├── CycleRepositoryImpl.kt
    │   ├── PeriodDayRepositoryImpl.kt
    │   ├── SymptomRepositoryImpl.kt
    │   ├── PredictionRepositoryImpl.kt
    │   ├── ReminderRepositoryImpl.kt
    │   └── UserProfileRepositoryImpl.kt
    │
    ├── mapper/                         # Entity ↔ Domain model mappers
    │   ├── CycleMapper.kt
    │   ├── PeriodDayMapper.kt
    │   ├── SymptomMapper.kt
    │   └── PredictionMapper.kt
    │
    └── worker/
        ├── PredictionRecalculationWorker.kt
        ├── PeriodReminderWorker.kt
        ├── SymptomLogReminderWorker.kt
        └── BootReceiver.kt
```

---

## 3. UI Architecture & State Management

### Unidirectional Data Flow

```
User Action
    │
    ▼
Composable (UI Event) ──► ViewModel.handleEvent()
                                │
                                ▼
                          Use Case (suspend / Flow)
                                │
                                ▼
                          Repository (Flow<T>)
                                │
                                ▼
                          Room DAO (Flow<Entity>)
                                │
                       (automatic emission)
                                │
                                ▼
                          ViewModel updates StateFlow<UiState>
                                │
                                ▼
                     Composable recomposes with new state
```

### UiState Pattern (per ViewModel)

```kotlin
// Example: DashboardUiState
data class DashboardUiState(
    val isLoading: Boolean = true,
    val currentCycleDay: Int? = null,
    val currentPhase: CyclePhase = CyclePhase.UNKNOWN,
    val daysUntilNextPeriod: Int? = null,
    val periodIsLateBy: Int? = null,   // non-null when period is overdue
    val predictedPeriodDate: LocalDate? = null,
    val confidenceIntervalDays: Int = 0,
    val fertileWindowStart: LocalDate? = null,
    val fertileWindowEnd: LocalDate? = null,
    val isFertileWindowEnabled: Boolean = true,
    val todaySymptomsSummary: List<String> = emptyList(),
    val error: String? = null
)

// One-shot events (navigation, snackbars)
sealed interface DashboardUiEvent {
    data class NavigateToLog(val date: LocalDate) : DashboardUiEvent
    data class ShowError(val message: String) : DashboardUiEvent
}
```

### ViewModel Structure

```kotlin
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getCurrentCycleUseCase: GetCurrentCycleUseCase,
    private val getActivePredictionUseCase: GetActivePredictionUseCase,
    private val userPreferencesDataStore: UserPreferencesDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _uiEvent = MutableSharedFlow<DashboardUiEvent>()
    val uiEvent: SharedFlow<DashboardUiEvent> = _uiEvent.asSharedFlow()

    init {
        observeCycleData()
    }

    private fun observeCycleData() {
        viewModelScope.launch {
            combine(
                getCurrentCycleUseCase(),
                getActivePredictionUseCase(),
                userPreferencesDataStore.preferences
            ) { cycle, prediction, prefs ->
                // Build UiState
            }.collect { state -> _uiState.value = state }
        }
    }
}
```

---

## 4. Navigation Architecture

```mermaid
flowchart TD
    Start([App Launch]) --> Lock{App Lock\nEnabled?}
    Lock -- Yes --> LockScreen[Lock Screen]
    Lock -- No --> Onboarding{First\nLaunch?}
    LockScreen -- Authenticated --> Onboarding
    Onboarding -- Yes --> OB[Onboarding Flow]
    Onboarding -- No --> Main[Main Navigation]
    OB --> Main
    Main --> Dashboard[Dashboard Tab]
    Main --> Calendar[Calendar Tab]
    Main --> Statistics[Statistics Tab]
    Main --> Settings[Settings Tab]
    Dashboard --> DayDetail[Day Detail Sheet]
    Calendar --> DayDetail
    DayDetail --> PeriodLog[Period Log Sheet]
    DayDetail --> SymptomLog[Symptom Log Sheet]
    Settings --> Privacy[Privacy & Data]
    Settings --> Reminders[Reminders Config]
    Settings --> Partner[Partner Sharing - V3]
```

### Type-Safe Routes

```kotlin
sealed interface AroaDestination {
    @Serializable object Onboarding : AroaDestination
    @Serializable object Dashboard : AroaDestination
    @Serializable object Calendar : AroaDestination
    @Serializable object Statistics : AroaDestination
    @Serializable object Settings : AroaDestination
    @Serializable data class DayDetail(val dateEpochDay: Long) : AroaDestination
    @Serializable object Privacy : AroaDestination
    @Serializable object Reminders : AroaDestination
}
```

---

## 5. Database Architecture

### Room + SQLCipher Setup

```kotlin
@Database(
    entities = [
        UserProfileEntity::class,
        CycleEntity::class,
        PeriodDayEntity::class,
        SymptomCategoryEntity::class,
        SymptomOptionEntity::class,
        DailyLogEntity::class,
        SymptomEntryEntity::class,
        CyclePredictionEntity::class,
        ReminderEntity::class
    ],
    version = 1,
    autoMigrations = [
        AutoMigration(from = 1, to = 2)  // future
    ]
)
@TypeConverters(AroaTypeConverters::class)
abstract class AroaDatabase : RoomDatabase() {
    abstract fun cycleDao(): CycleDao
    // ... other DAOs
}

// DatabaseModule.kt (Hilt)
@Provides @Singleton
fun provideDatabase(
    @ApplicationContext context: Context,
    keyProvider: DatabaseKeyProvider
): AroaDatabase {
    val passphrase = keyProvider.getOrCreateKey()
    val factory = SupportFactory(passphrase)
    return Room.databaseBuilder(context, AroaDatabase::class.java, "aroa.db")
        .openHelperFactory(factory)
        .build()
}
```

---

## 6. Domain Layer — Use Case Examples

```kotlin
// LogPeriodDayUseCase.kt
class LogPeriodDayUseCase @Inject constructor(
    private val periodDayRepository: PeriodDayRepository,
    private val cycleRepository: CycleRepository,
    private val recalculatePredictions: RecalculatePredictionsUseCase
) {
    suspend operator fun invoke(date: LocalDate, flow: FlowIntensity): Result<Unit> {
        return runCatching {
            // 1. Find or create cycle for this date
            val cycle = cycleRepository.findOrCreateCycleForDate(date)
            // 2. Upsert period day
            periodDayRepository.upsertPeriodDay(
                PeriodDay(cycleId = cycle.id, date = date, flowIntensity = flow)
            )
            // 3. Trigger prediction recalculation
            recalculatePredictions()
        }
    }
}
```

---

## 7. Background Processing

### WorkManager Strategy

| Worker | Trigger | Frequency | Priority |
|---|---|---|---|
| `PredictionRecalculationWorker` | After any period log change | One-time, chained | High |
| `PeriodReminderWorker` | Based on predicted period date | Rescheduled after each recalculation | Normal |
| `SymptomLogReminderWorker` | Daily at user-set time | Periodic (24h) | Low |
| `EncryptedBackupWorker` | Manual user trigger | One-time | Low |

```kotlin
// Scheduling a reminder
val reminderRequest = OneTimeWorkRequestBuilder<PeriodReminderWorker>()
    .setInitialDelay(delayDuration, TimeUnit.MILLISECONDS)
    .setInputData(workDataOf("reminder_type" to "PERIOD_APPROACHING"))
    .addTag("period_reminder")
    .build()

WorkManager.getInstance(context)
    .enqueueUniqueWork("period_reminder", ExistingWorkPolicy.REPLACE, reminderRequest)
```

---

## 8. Notification Architecture

### Channels

```kotlin
// Created in AroaApplication.onCreate()
NotificationChannel("period_reminders", "Period Reminders", IMPORTANCE_HIGH)
NotificationChannel("symptom_logging", "Daily Log Reminder", IMPORTANCE_LOW)
NotificationChannel("partner_updates", "Partner Updates", IMPORTANCE_DEFAULT)  // V3
```

### Discreet Mode

```kotlin
fun buildNotification(
    context: Context,
    type: ReminderType,
    isDiscreet: Boolean,
    prediction: CyclePrediction?
): Notification {
    val title = if (isDiscreet) "Aroa" else type.defaultTitle(prediction)
    val body = if (isDiscreet) "You have a reminder" else type.defaultBody(prediction)
    return NotificationCompat.Builder(context, type.channelId)
        .setContentTitle(title)
        .setContentText(body)
        .setVisibility(if (isDiscreet) NotificationCompat.VISIBILITY_SECRET else NotificationCompat.VISIBILITY_PRIVATE)
        .build()
}
```

---

## 9. Build Configuration

### `libs.versions.toml` (key dependencies)

```toml
[versions]
kotlin = "2.1.0"
agp = "8.7.0"
compose-bom = "2024.10.01"
room = "2.7.0"
hilt = "2.52"
navigation-compose = "2.8.3"
coroutines = "1.9.0"
workmanager = "2.10.0"
sqlcipher = "4.5.4"
sqlite-ktx = "2.4.0"
datastore = "1.1.1"
biometric = "1.1.0"
junit5 = "5.11.3"
mockk = "1.13.13"
turbine = "1.1.0"

[libraries]
compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "compose-bom" }
compose-ui = { group = "androidx.compose.ui", name = "ui" }
compose-material3 = { group = "androidx.compose.material3", name = "material3" }
room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
sqlcipher = { group = "net.zetetic", name = "android-database-sqlcipher", version.ref = "sqlcipher" }
hilt-android = { group = "com.google.dagger", name = "hilt-android", version.ref = "hilt" }
hilt-compiler = { group = "com.google.dagger", name = "hilt-compiler", version.ref = "hilt" }
workmanager = { group = "androidx.work", name = "work-runtime-ktx", version.ref = "workmanager" }
biometric = { group = "androidx.biometric", name = "biometric", version.ref = "biometric" }
```

### Minimum SDK Strategy
- **minSdk = 26** (Android 8.0) — Covers 97%+ of active Android devices; provides WorkManager, BiometricPrompt, and modern APIs
- **targetSdk = 35** (Android 15) — Latest stable
- **compileSdk = 35**

### Product Flavors & Multi-Distribution Strategy

To distribute across **Google Play, F-Droid, and GitHub Releases** from a single codebase without violating F-Droid's strict anti-proprietary guidelines or complicating offline privacy:

```kotlin
// app/build.gradle.kts
flavorDimensions += "distribution"
productFlavors {
    create("foss") {
        dimension = "distribution"
        // Target: F-Droid & GitHub Releases
        // Absolutely zero Google Play Services dependencies
        // Truly 100% libre software build
        versionNameSuffix = "-foss"
    }
    create("play") {
        dimension = "distribution"
        // Target: Google Play Store
        // Compliant with Google Play Health Apps Declaration
        // Health Connect runtime client included (V2)
        versionNameSuffix = "-play"
    }
}
```

---

## 10. Internationalization (i18n) Architecture

Designed from Day 1 to avoid painful retrofits:
- **Zero hardcoded strings in UI:** 100% of text defined in `res/values/strings.xml`.
- **Locale-Aware Formatting:** Date and time formatting strictly uses `java.time.format.DateTimeFormatter` with `FormatStyle.SHORT/MEDIUM/LONG` and `Locale.getDefault()`.
- **Pluralization:** Uses Android `<plurals>` resources (`days_late`, `cycle_days_count`) with proper zero/one/few/many handling.
- **RTL Support:** Enabled in Manifest (`android:supportsRtl="true"`). Jetpack Compose layout directions respect RTL automatically when using `Modifier.padding(start/end)` instead of `left/right`.
- **Temperature & Units:** Dynamic unit mapping:
  ```kotlin
  fun formatTemperature(celsius: Float, unit: TemperatureUnit): String = when (unit) {
      TemperatureUnit.CELSIUS -> String.format(Locale.getDefault(), "%.1f °C", celsius)
      TemperatureUnit.FAHRENHEIT -> String.format(Locale.getDefault(), "%.1f °F", (celsius * 9 / 5) + 32)
  }
  ```

---

## 11. Local Diagnostic Logging Architecture (Zero Telemetry)

- **Zero Automatic Telemetry:** No Sentry, Crashlytics, Firebase, or background bug dispatchers.
- **Sanitized In-Memory Ring Buffer:** Captures internal state transitions (e.g., `WorkerEnqueued`, `DbMigrationSuccess`, `NavigationEvent`) in an ephemeral 100-line memory buffer.
- **Strict PII Redaction Filter:** The logger enforces a regex filter rejecting any date strings, cycle counts, flow values, or symptom IDs.
- **User-Initiated Export:** Users can manually navigate to *Settings > Privacy > Export Diagnostic Log*. This generates a plain text file for manual copy-pasting to GitHub issues:
  ```text
  Aroa Diagnostic Log
  App Version: 1.0.0-foss (Build 101)
  OS: Android 14 (API 34)
  Device: Google Pixel 8
  DB Version: 1
  Recent Internal Events:
  [2026-11-01 10:14:02] WORKER_START: RecalculateWorker
  [2026-11-01 10:14:03] WORKER_SUCCESS: RecalculateWorker (elapsed: 142ms)
  [2026-11-01 11:00:15] NAV_EVENT: Dashboard -> Calendar
  ```

---

## 12. Modular Synchronization Architecture (V3 Ready)

In accordance with product decisions, partner sharing will use a **self-hosted relay in V3** and **never general push notification payloads (e.g. ntfy)** for sensitive health data.

```kotlin
// domain/repository/SyncRepository.kt
interface SyncRepository {
    fun getSyncStatus(): Flow<SyncStatus>
    suspend fun initiatePairing(): PairingToken
    suspend fun completePairing(token: PairingToken): Result<PartnerConnection>
    suspend fun pushSyncPayload(payload: EncryptedSyncPayload): Result<Unit>
    suspend fun pullSyncPayload(): Result<EncryptedSyncPayload?>
    suspend fun revokePartnerAccess(): Result<Unit>
}

// In V1 and V2:
class NoOpSyncRepository @Inject constructor() : SyncRepository {
    override fun getSyncStatus() = flowOf(SyncStatus.Disabled)
    // Stubbed implementations returning FeatureNotAvailableInV1
}

// In V3:
// SelfHostedRelaySyncRepository communicates over authenticated mTLS / HTTPS 
// to a user-deployed lightweight container relay (e.g. Docker/Go).
```

---

## 13. Testing Architecture

### Test Pyramid

```
         /─────────────────\
        /   UI Tests (20%)   \     Compose UI testing, critical user flows
       /─────────────────────\
      / Integration Tests (30%)\   Room in-memory DB, Repository + DAO
     /───────────────────────────\
    /     Unit Tests (50%)        \  CycleCalculator, Use Cases, Mappers, Converters
   └─────────────────────────────────┘
```

### Key Testing Tools
- **JUnit 5** — Unit tests
- **MockK** — Kotlin-idiomatic mocking
- **Turbine** — Flow testing
- **Room in-memory** — `Room.inMemoryDatabaseBuilder()` for DAO tests
- **Hilt testing** — `@HiltAndroidTest` for integration tests
- **ComposeTestRule** — UI testing
- **Paparazzi** (V2) — Snapshot testing

See `docs/TESTING_STRATEGY.md` for full test specification.

