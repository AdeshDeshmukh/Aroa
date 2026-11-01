# Aroa — Database Schema

> **Database:** Room 2.7+ with SQLCipher AES-256 encryption  
> **Key Management:** Android Keystore (hardware-backed)  
> **Date/Time:** `LocalDate` (ISO-8601 text), `Instant` (epoch millis), `LocalTime` (ISO-8601 text)  
> **Primary Keys:** UUID strings (client-generated, sync-compatible, no auto-increment)

---

## Entity Relationship Diagram

```mermaid
erDiagram
    UserProfile ||--o{ Cycle : "has"
    Cycle ||--o{ PeriodDay : "contains"
    Cycle ||--o{ CyclePrediction : "generates"
    DailyLog ||--o{ SymptomEntry : "has"
    SymptomEntry }o--|| SymptomOption : "references"
    SymptomOption }o--|| SymptomCategory : "belongs to"
    PartnerConnection ||--o{ SharingPermission : "defines"

    UserProfile {
        string id PK
        int birthYear
        string onboardingGoal
        int averageCycleLength
        int averagePeriodDuration
        long createdAt
        long updatedAt
    }

    Cycle {
        string id PK
        string date_start
        string date_end
        int cycleLength
        string periodEndDate
        int periodDuration
        boolean isExcluded
        string notes
        long createdAt
        long updatedAt
    }

    PeriodDay {
        string id PK
        string cycleId FK
        string date
        string flowIntensity
        long createdAt
        long updatedAt
    }

    DailyLog {
        string id PK
        string date
        string notes
        float basalBodyTemp
        float weight
        float sleepHours
        int waterIntakeMl
        long createdAt
        long updatedAt
    }

    SymptomEntry {
        string id PK
        string dailyLogId FK
        string symptomOptionId FK
        int intensity
        long createdAt
    }

    SymptomCategory {
        string id PK
        string name
        string icon
        string color
        boolean isDefault
        int sortOrder
        long createdAt
    }

    SymptomOption {
        string id PK
        string categoryId FK
        string name
        boolean isDefault
        int sortOrder
    }

    CyclePrediction {
        string id PK
        string predictedPeriodStart
        string predictedPeriodEnd
        string predictedOvulation
        string fertileWindowStart
        string fertileWindowEnd
        int confidenceIntervalDays
        string algorithmVersion
        int basedOnCycleCount
        long calculatedAt
        boolean isActive
    }

    Reminder {
        string id PK
        string type
        boolean isEnabled
        string timeOfDay
        int daysBefore
        string customTitle
        boolean isDiscreet
        long createdAt
        long updatedAt
    }

    PartnerConnection {
        string id PK
        blob partnerPublicKey
        blob sharedSecret
        string partnerName
        boolean isActive
        long connectedAt
        long lastSyncAt
    }

    SharingPermission {
        string id PK
        string partnerConnectionId FK
        string dataField
        boolean isPermitted
        long updatedAt
    }
```

---

## 1. UserProfile

```kotlin
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: String,                          // UUID
    val birthYear: Int? = null,                          // Optional, age-adjusted predictions (future)
    val onboardingGoal: GoalType = GoalType.TRACK_CYCLE, // Enum as TEXT
    val averageCycleLength: Int = 28,                    // User-reported at onboarding
    val averagePeriodDuration: Int = 5,                  // User-reported at onboarding
    val createdAt: Long,                                  // Instant.epochSecond
    val updatedAt: Long
)
```

**Notes:**
- Only one row expected. Profile creation at onboarding; never deleted except via "Delete All Data".
- `birthYear` is optional — not required to use Aroa. Never used for ad targeting or profiling.
- `averageCycleLength` and `averagePeriodDuration` are the cold-start defaults only. The calculation engine always prefers computed historical averages over these once 1+ cycles are complete.

---

## 2. Cycle

```kotlin
@Entity(
    tableName = "cycle",
    indices = [
        Index(value = ["start_date"], unique = true),
        Index(value = ["end_date"])
    ]
)
data class CycleEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "start_date") val startDate: LocalDate,     // First bleeding day
    @ColumnInfo(name = "end_date") val endDate: LocalDate?,        // Null = ongoing cycle
    @ColumnInfo(name = "cycle_length") val cycleLength: Int?,      // Null = ongoing
    @ColumnInfo(name = "period_end_date") val periodEndDate: LocalDate?, // Last bleeding day
    @ColumnInfo(name = "period_duration") val periodDuration: Int?,
    @ColumnInfo(name = "is_excluded") val isExcludedFromCalculations: Boolean = false,
    val notes: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)
```

**Business Rules:**
- `startDate` is always the first logged period day of that cycle.
- `endDate` is the `startDate` of the *next* cycle minus one day. Set when the next cycle begins.
- `cycleLength = endDate - startDate` (calculated field, stored for query performance).
- A cycle without `endDate` is the current active cycle.
- `periodEndDate` is the last consecutive (within gap tolerance) period day in this cycle.
- `isExcludedFromCalculations = true` → excluded from average and SD computations. Still displayed in history.

**Key Queries (CycleDao):**
```kotlin
@Query("SELECT * FROM cycle ORDER BY start_date DESC")
fun getAllCycles(): Flow<List<CycleEntity>>

@Query("SELECT * FROM cycle WHERE end_date IS NULL LIMIT 1")
suspend fun getCurrentCycle(): CycleEntity?

@Query("SELECT * FROM cycle WHERE is_excluded = 0 AND end_date IS NOT NULL ORDER BY start_date DESC LIMIT :limit")
suspend fun getRecentCompletedCycles(limit: Int): List<CycleEntity>

@Query("SELECT * FROM cycle WHERE start_date <= :date AND (end_date >= :date OR end_date IS NULL) LIMIT 1")
suspend fun getCycleForDate(date: LocalDate): CycleEntity?
```

---

## 3. PeriodDay

```kotlin
@Entity(
    tableName = "period_day",
    foreignKeys = [ForeignKey(
        entity = CycleEntity::class,
        parentColumns = ["id"],
        childColumns = ["cycle_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [
        Index(value = ["cycle_id"]),
        Index(value = ["cycle_id", "date"], unique = true),
        Index(value = ["date"])
    ]
)
data class PeriodDayEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "cycle_id") val cycleId: String,
    val date: LocalDate,
    @ColumnInfo(name = "flow_intensity") val flowIntensity: FlowIntensity,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)

enum class FlowIntensity { SPOTTING, LIGHT, MEDIUM, HEAVY }
```

**Business Rules:**
- One row per day of bleeding. `(cycleId, date)` is unique.
- Gap tolerance: If a period day exists, then a 1-day gap, then another period day — all within the same cycle — they are considered continuous. Configurable in settings (default = 1 day).
- Deletion of a PeriodDay cascades nothing beyond updating `Cycle.periodDuration`.

---

## 4. SymptomCategory

```kotlin
@Entity(tableName = "symptom_category")
data class SymptomCategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String,          // Emoji string: "😣" or resource key for custom icons
    val color: String,         // Hex: "#FF4081"
    @ColumnInfo(name = "is_default") val isDefault: Boolean = true,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    @ColumnInfo(name = "created_at") val createdAt: Long
)
```

**Seed Data (inserted on first DB creation via RoomDatabase.Callback):**

| id | name | icon | color | sortOrder |
|---|---|---|---|---|
| `cat_pain` | Pain | 🤕 | #FF5252 | 1 |
| `cat_mood` | Mood | 😊 | #7C4DFF | 2 |
| `cat_discharge` | Discharge | 💧 | #00BCD4 | 3 |
| `cat_energy` | Energy | ⚡ | #FFC107 | 4 |
| `cat_digestion` | Digestion | 🌿 | #66BB6A | 5 |
| `cat_skin` | Skin | ✨ | #EC407A | 6 |
| `cat_sleep` | Sleep & Vitals | 😴 | #5C6BC0 | 7 |
| `cat_sex` | Intimacy | 💗 | #EF5350 | 8 |

---

## 5. SymptomOption

```kotlin
@Entity(
    tableName = "symptom_option",
    foreignKeys = [ForeignKey(
        entity = SymptomCategoryEntity::class,
        parentColumns = ["id"],
        childColumns = ["category_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index(value = ["category_id"])]
)
data class SymptomOptionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    val name: String,
    @ColumnInfo(name = "is_default") val isDefault: Boolean = true,
    @ColumnInfo(name = "sort_order") val sortOrder: Int
)
```

**Seed Data (selected defaults):**

| Category | Options |
|---|---|
| Pain | Cramps, Headache, Backache, Breast tenderness, Joint pain, Pelvic pain |
| Mood | Calm, Happy, Energetic, Mood swings, Irritable, Sad, Anxious, Depressed, Low energy |
| Discharge | None, Spotting, Sticky, Creamy, Egg-white, Watery, Unusual |
| Energy | High, Normal, Low, Exhausted |
| Digestion | Bloating, Nausea, Cravings (sweet), Cravings (salty), Appetite loss, Appetite increase |
| Skin | Acne, Glowing, Dry, Oily, Hot flashes |
| Sleep & Vitals | *(Uses numeric inputs, not chips)* |
| Intimacy | No sex, Protected sex, Unprotected sex, High libido, Low libido |

---

## 6. DailyLog

```kotlin
@Entity(
    tableName = "daily_log",
    indices = [Index(value = ["date"], unique = true)]
)
data class DailyLogEntity(
    @PrimaryKey val id: String,
    val date: LocalDate,                                      // One record per day
    val notes: String? = null,
    // Canonical storage is always in Celsius (°C).
    // Presentation layer dynamically converts to/from Fahrenheit based on UserPreferences.temperatureUnit.
    @ColumnInfo(name = "basal_body_temp") val basalBodyTemperature: Float? = null,
    val weight: Float? = null,                                // Kilograms
    @ColumnInfo(name = "sleep_hours") val sleepHours: Float? = null,
    @ColumnInfo(name = "water_ml") val waterIntakeMl: Int? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)
```

**Notes:**
- Created lazily when the user first logs anything for a day.
- `date` is unique — one `DailyLog` per calendar day.
- Numeric biometric fields are optional; `null` means not logged.

**Key Queries:**
```kotlin
@Query("SELECT * FROM daily_log WHERE date = :date LIMIT 1")
suspend fun getDailyLogForDate(date: LocalDate): DailyLogEntity?

@Query("SELECT * FROM daily_log WHERE date BETWEEN :from AND :to ORDER BY date DESC")
fun getDailyLogsInRange(from: LocalDate, to: LocalDate): Flow<List<DailyLogEntity>>
```

---

## 7. SymptomEntry

```kotlin
@Entity(
    tableName = "symptom_entry",
    foreignKeys = [
        ForeignKey(entity = DailyLogEntity::class, parentColumns = ["id"], childColumns = ["daily_log_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = SymptomOptionEntity::class, parentColumns = ["id"], childColumns = ["symptom_option_id"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [
        Index(value = ["daily_log_id"]),
        Index(value = ["daily_log_id", "symptom_option_id"], unique = true)
    ]
)
data class SymptomEntryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "daily_log_id") val dailyLogId: String,
    @ColumnInfo(name = "symptom_option_id") val symptomOptionId: String,
    val intensity: Int? = null,   // 1–5, optional severity scale
    @ColumnInfo(name = "created_at") val createdAt: Long
)
```

**Notes:**
- `(dailyLogId, symptomOptionId)` is unique — a symptom can only be selected once per day.
- Toggling a chip: if entry exists → delete it; if not → insert it.
- `onDelete = RESTRICT` on SymptomOption prevents accidental deletion of an option that has entries (user-created custom symptoms).

---

## 8. CyclePrediction

```kotlin
@Entity(
    tableName = "cycle_prediction",
    indices = [
        Index(value = ["predicted_period_start"]),
        Index(value = ["is_active"])
    ]
)
data class CyclePredictionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "predicted_period_start") val predictedPeriodStartDate: LocalDate,
    @ColumnInfo(name = "predicted_period_end") val predictedPeriodEndDate: LocalDate,
    @ColumnInfo(name = "predicted_ovulation") val predictedOvulationDate: LocalDate?,
    @ColumnInfo(name = "fertile_window_start") val fertileWindowStart: LocalDate?,
    @ColumnInfo(name = "fertile_window_end") val fertileWindowEnd: LocalDate?,
    @ColumnInfo(name = "confidence_interval_days") val confidenceIntervalDays: Int,
    @ColumnInfo(name = "algorithm_version") val algorithmVersion: String,  // e.g. "aroa-v1.0-wma"
    @ColumnInfo(name = "based_on_cycle_count") val basedOnCycleCount: Int,
    @ColumnInfo(name = "calculated_at") val calculatedAt: Long,
    @ColumnInfo(name = "is_active") val isActive: Boolean = true
)
```

**Notes:**
- Only ONE row should have `isActive = true` at any time.
- When recalculating, set `isActive = false` on old prediction, insert new one with `isActive = true`.
- Historical predictions are preserved (not deleted) for auditability.

```kotlin
@Query("SELECT * FROM cycle_prediction WHERE is_active = 1 LIMIT 1")
fun getActivePrediction(): Flow<CyclePredictionEntity?>

@Query("UPDATE cycle_prediction SET is_active = 0 WHERE is_active = 1")
suspend fun deactivateAllPredictions()
```

---

## 9. Reminder

```kotlin
@Entity(tableName = "reminder")
data class ReminderEntity(
    @PrimaryKey val id: String,
    val type: ReminderType,                         // Enum as TEXT
    @ColumnInfo(name = "is_enabled") val isEnabled: Boolean = false,
    @ColumnInfo(name = "time_of_day") val timeOfDay: LocalTime,   // e.g. 08:00
    @ColumnInfo(name = "days_before") val daysBefore: Int? = null, // For PERIOD_APPROACHING
    @ColumnInfo(name = "custom_title") val customTitle: String? = null,
    @ColumnInfo(name = "is_discreet") val isDiscreet: Boolean = true,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)

enum class ReminderType {
    PERIOD_APPROACHING,
    PERIOD_LATE,
    FERTILE_WINDOW,
    LOG_SYMPTOMS,
    PILL_REMINDER,
    CUSTOM
}
```

---

## 10. UserPreferences (Proto DataStore — not Room)

Stored in Proto DataStore for type-safe, coroutine-native preferences access. Not in the encrypted Room DB (preferences don't contain sensitive health data).

**Proto schema (`user_preferences.proto`):**
```protobuf
syntax = "proto3";
option java_package = "com.aroa.app.data.local.datastore";

enum ThemeMode { SYSTEM = 0; LIGHT = 1; DARK = 2; AMOLED = 3; }
enum DayOfWeek { MONDAY = 0; SUNDAY = 1; SATURDAY = 2; }
enum TemperatureUnit { CELSIUS = 0; FAHRENHEIT = 1; }

message UserPreferences {
    ThemeMode theme_mode = 1;
    string accent_color_hex = 2;         // "#B4637A"
    bool use_biometric_lock = 3;
    string encrypted_pin_hash = 4;       // BCrypt hash of PIN, empty if none
    int32 lock_timeout_seconds = 5;      // 0 = always, 30, 60, 300
    bool discreet_notifications = 6;
    bool show_fertile_window = 7;
    bool show_ovulation = 8;
    int32 luteal_phase_length = 9;       // Default: 14
    DayOfWeek first_day_of_week = 10;
    bool hormonal_contraceptive_mode = 11;
    bool onboarding_completed = 12;
    TemperatureUnit temperature_unit = 13; // Default derived from Locale.getDefault()
}
```

---

## 11. PartnerConnection (V3)

```kotlin
@Entity(tableName = "partner_connection")
data class PartnerConnectionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "partner_public_key") val partnerPublicKey: ByteArray,
    @ColumnInfo(name = "shared_secret_encrypted") val sharedSecretEncrypted: ByteArray, // Encrypted by Android Keystore key
    @ColumnInfo(name = "partner_name") val partnerDisplayName: String,
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "connected_at") val connectedAt: Long,
    @ColumnInfo(name = "last_sync_at") val lastSyncAt: Long? = null
)
```

---

## 12. SharingPermission (V3)

```kotlin
@Entity(
    tableName = "sharing_permission",
    foreignKeys = [ForeignKey(
        entity = PartnerConnectionEntity::class,
        parentColumns = ["id"],
        childColumns = ["partner_connection_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index(value = ["partner_connection_id"])]
)
data class SharingPermissionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "partner_connection_id") val partnerConnectionId: String,
    @ColumnInfo(name = "data_field") val dataField: SharableField,
    @ColumnInfo(name = "is_permitted") val isPermitted: Boolean = false,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)

enum class SharableField {
    CYCLE_DAY,
    PHASE,
    PERIOD_COUNTDOWN,
    FERTILE_WINDOW,
    OVULATION,
    MOOD_SUMMARY,
    PHYSICAL_SYMPTOMS,
    PREDICTIONS
}
```

---

## TypeConverters

```kotlin
class AroaTypeConverters {

    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? = value?.toString()  // "2026-11-01"

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let { LocalDate.parse(it) }

    @TypeConverter
    fun fromLocalTime(value: LocalTime?): String? = value?.toString()  // "08:30"

    @TypeConverter
    fun toLocalTime(value: String?): LocalTime? = value?.let { LocalTime.parse(it) }

    @TypeConverter
    fun fromFlowIntensity(value: FlowIntensity?): String? = value?.name

    @TypeConverter
    fun toFlowIntensity(value: String?): FlowIntensity? = value?.let { FlowIntensity.valueOf(it) }

    // Similar converters for GoalType, ReminderType, SharableField
}
```

---

## Migration Strategy

- **Version 1→2+:** Use Room's `AutoMigration` for additive changes (new columns with defaults, new tables).
- **Complex migrations** (rename columns, change types, data transformations): Use `Migration(from, to)` with hand-written SQL.
- **Migration testing:** Test all migrations with `MigrationTestHelper` in instrumented tests.
- **Backup before migration:** On app update, warn user if a manual migration is required and suggest backup.

---

## Data Integrity Rules

| Scenario | Handling |
|---|---|
| **Retroactive period edit** | Update `PeriodDay` date, recalculate `Cycle.startDate`/`endDate` and `cycleLength`, trigger prediction recalculation |
| **Delete a period day** | If it was the sole day in a cycle → delete the Cycle. If it was the start → set new start to next period day. Recalculate. |
| **Gap mid-period** | Within gap tolerance (default 1 day): treat all days as same cycle. Beyond tolerance: create new cycle. |
| **Missing months** | No data for X months → no phantom cycles created. Next logged period naturally starts a new cycle. |
| **Outlier cycle excluded** | `isExcluded = true` → cycle not used in WMA or SD calculation. All its PeriodDays and DailyLogs remain. |

