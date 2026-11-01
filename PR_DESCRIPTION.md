## Summary of Changes

This Pull Request transitions **Aroa** into a universal cross-platform application supporting **Android, iOS, Desktop (macOS, Windows, Linux)**, and an optional self-hostable **Go sync relay**, fully executing the approved **Aroa Engineering Master Plan**.

---

### 1. Functional Milestones (Completed & Integrated)

- **Milestone 2: Period Logging & Interactive Calendar Grid**
  - Interactive month calendar with jump-to-today and month navigation.
  - Multi-intensity flow selector: Spotting, Light, Medium, Heavy.
  - Cycle boundary auto-detection ($\ge 21$ days closes prior cycle and starts a new one) with short-cycle warning alerts.
  - Day detail summary cards with cycle day numbering and retroactive period removal.

- **Milestone 3: Prediction Engine & Animated Hero Cycle Ring**
  - Pure Kotlin mathematical engine for weighted moving average cycle length ($[3, 3, 2, 2, 1, 1]$ weights).
  - Standard deviation regularity classification: `REGULAR` ($\text{SD} \le 3.0$), `IRREGULAR` ($3.0 < \text{SD} \le 7.0$), `HIGHLY_IRREGULAR` ($\text{SD} > 7.0$).
  - Next period prediction with statistical confidence intervals ($\pm 1\,\text{SD}$).
  - Ovulation day estimation ($\text{Next Period Start} - \text{Luteal Phase}$) and 6-day fertile window.
  - Non-alarmist late period counter.
  - Custom Canvas-drawn animated hero cycle ring reflecting real-time phase colors.

- **Milestone 4: Daily Symptom & Lifestyle Logging**
  - 8 symptom & vitals categories: Pain, Mood, Discharge, Energy, Digestion, Skin, Sleep & Vitals, Intimacy.
  - Quick vitals logging: Water intake counter ($+250\,\text{ml}$ steps), sleep slider ($0-14\,\text{h}$), basal body temperature (BBT), and multiline daily notes.
  - Seamless bottom-sheet interface accessible from both Dashboard and Calendar.

- **Milestone 5: Cycle History & Statistics**
  - Dependency-free Compose Canvas bar chart with a 28-day baseline reference line and excluded cycle styling.
  - Chronological cycle history cards with duration badges and "Exclude from predictions" outlier toggles.
  - Metric summary cards: Average cycle length, average period duration, cycle range, and regularity status.
  - Configurable analysis time windows: **3 Months, 6 Months, 1 Year, All Time**.

- **Milestone 6: Reminders & Anti-Leak Privacy Guarantee**
  - Local reminder schedules: Period approaching ($2$ days before at $09:00$), Late period ($1$ day late at $10:00$), Daily check-in ($21:00$).
  - Anti-leak guarantee: When discreet mode is active, lock-screen notifications strictly show `"Aroa — You have a reminder"`, leaking zero reproductive or bleeding terms.

- **Milestone 7: Settings, Calibration & Data Sovereignty**
  - Appearance: System, Light, Dark, and AMOLED Black theme selectors.
  - Cycle calibration: Adjustable luteal phase duration ($10-16$ days, default $14$) and temperature unit selector ($^\circ\text{C}$ / $^\circ\text{F}$).
  - Security: Biometric lock switch and discreet notifications configuration.
  - Data portability: JSON health data backup export (`ExportEncryptedBackupUseCase`).
  - Data sovereignty: Hard-delete action (`DeleteAllDataUseCase`) purging all tables and resetting preferences with double-confirmation dialog.

---

### 2. Universal Cross-Platform Architecture

- **Shared KMP Module (`:shared`):**
  - Targets: **Android**, **Desktop (JVM)**, and **iOS (`iosX64`, `iosArm64`, `iosSimulatorArm64`)**.
  - 100% pure Kotlin domain math, use cases, and Compose Multiplatform UI components live in `commonMain`.
- **Dependency Injection Pivot:**
  - Completely eliminated Android-only Dagger Hilt annotations (`@HiltAndroidApp`, `@AndroidEntryPoint`, `@HiltViewModel`).
  - Unified on **Koin 4.0 Multiplatform** across all clients (`AppModule.kt` and `SharedModule.kt`).
- **Hardware-Backed Keyrings (`expect/actual`):**
  - Contract: `DatabaseKeyProvider` in `commonMain`.
  - Android: Hardware-backed Android Keystore with AES-256-GCM.
  - iOS: Apple Keychain Services (`SecRandomCopyBytes`).
  - Desktop: OS-level user keyring / secure storage.
- **Desktop Target (macOS / Windows / Linux):**
  - Full desktop experience in `shared/src/desktopMain/`:
    - `DesktopSidebar.kt`: Persistent multi-destination rail (`Today`, `Calendar`, `Statistics`, `Settings`) with live status badge.
    - `DesktopTodayView.kt`: Dual-pane dashboard with Canvas Hero Cycle Ring and quick logging triggers.
    - `DesktopCalendarView.kt`: High-resolution month calendar grid with day inspector and period intensity toggles.
    - `DesktopStatisticsView.kt`: 4 metric cards, 28-day baseline Compose Canvas bar chart, and cycle history table.
    - `DesktopSettingsView.kt`: Sliders for cycle length, period duration, and luteal phase; Anti-Leak discreet mode; Go relay server config; JSON export/import; and nuclear hard delete.
    - `DesktopApp.kt`: Native menu bar (`File -> Export Encrypted Backup...`, `View -> Dark Mode`, `Privacy -> Zero-Knowledge Guarantee`).
  - Native packaging configured: `.dmg` (macOS), `.msi` (Windows), `.deb` (Linux).
- **iOS Target (iPhone / iPad):**
  - Native SwiftUI host with complete Xcode project in `iosApp/` (`Aroa.xcodeproj`, `AroaApp.swift`, `ContentView.swift`, `Info.plist`).
  - Native iOS Compose Multiplatform navigation in `shared/src/iosMain/kotlin/com/aroa/ui/IosApp.kt` with bottom tab navigation, Keychain security status, and anti-leak discreet notifications.
  - Bridge to Apple UIKit `UIViewController` via `ComposeUIViewController` (`MainViewController.kt`).
  - Native Foundation time provider (`PlatformTime.ios.kt`).
- **Web Target (WebAssembly / Wasm):**
  - Web client host in `webApp/index.html` with responsive canvas element, theme colors, and loading animation.
- **Zero-Knowledge Multi-Device Sync Server (Golang):**
  - Standalone service in `server/` with automated tests (`router_test.go`).
  - Endpoints: `/api/v1/health`, `/api/v1/device/register`, `/api/v1/sync/push`, `/api/v1/sync/pull`.
  - Dockerized with `Dockerfile` and `docker-compose.yml`.
- **Multiplatform Sync Client & Sync Manager:**
  - `SyncClient.kt` & `SyncManager.kt` in `commonMain` using Ktor HTTP client to manage background synchronization states (`Idle`, `InProgress`, `Success`, `Failure`) and opaque binary blob replication.

---

### 3. Verification & Testing

- Unit test coverage across all domains:
  - `CycleCalculatorTest`
  - `LogPeriodDayUseCaseTest`, `RemovePeriodDayUseCaseTest`
  - `NotificationPayloadPrivacyTest`
  - `GetCycleStatisticsUseCaseTest`, `ToggleSymptomUseCaseTest`
  - `DeleteAllDataUseCaseTest`, `ExportEncryptedBackupUseCaseTest`
  - `SettingsViewModelTest`, `StatisticsViewModelTest`, `CalendarViewModelTest`, `DashboardViewModelTest`, `ReminderViewModelTest`, `SymptomViewModelTest`
- Go server tests:
  - `cd server && go test -v ./...` $\to$ `PASS (0.00s)`
- CI Workflow updated to validate both Kotlin multiplatform tests and Go server tests.

