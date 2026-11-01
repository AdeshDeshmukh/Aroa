# 🌸 Aroa

### Open-Source, Privacy-First Menstrual Cycle Tracker for Android, iOS & Desktop

[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)
[![Platforms](https://img.shields.io/badge/platforms-Android%20%7C%20iOS%20%7C%20macOS%20%7C%20Windows%20%7C%20Linux-brightgreen.svg)](https://kotlinlang.org/docs/multiplatform.html)
[![Language](https://img.shields.io/badge/language-Kotlin%20%2B%20Go-purple.svg)](https://kotlinlang.org)
[![UI](https://img.shields.io/badge/UI-Compose%20Multiplatform-orange.svg)](https://www.jetbrains.com/lp/compose-multiplatform/)
[![DI](https://img.shields.io/badge/DI-Koin%204.0%20Multiplatform-blue.svg)](https://insert-koin.io/)
[![Status](https://img.shields.io/badge/status-In%20Development-yellow.svg)]()

---

> **Aroa** — *A name that carries the meaning of tenderness and time of peace.* That's what your health tracking should feel like.

---

## What is Aroa?

Aroa is an independent, open-source Android application for menstrual cycle tracking. It is built on a simple idea: your reproductive health data belongs to you — not to an algorithm, not to a corporation, and not to a server.

Every feature in Aroa is free. Every piece of data stays on your device. The calculation engine is transparent and auditable. There are no accounts, no paywalls, and no dark patterns — ever.

---

## Why Aroa?

Commercial cycle trackers have a problem. Flo — the market leader — was the subject of a 2021 US Federal Trade Commission consent order for sharing sensitive reproductive health data with Facebook, Google, and advertising companies, directly contradicting their own privacy policy.

Aroa exists because the answer to that problem should not be a better privacy *marketing message* — it should be a fundamentally different architecture.

| | Flo | Aroa |
|---|---|---|
| **Data Location** | Corporate cloud servers | Your device only |
| **Account Required** | Yes | Never |
| **Server Subpoena Risk** | Yes (demonstrated) | No server to subpoena |
| **Cost** | \$0–\$60/year subscription | Free forever |
| **Analytics & Tracking** | Multiple third-party SDKs | Zero |
| **Algorithm Transparency** | Proprietary black-box ML | Open, auditable code |
| **Customization** | Limited | Composable, user-controlled |
| **Partner Sharing** | Paid feature, server-mediated | Free, E2EE, peer-to-peer (V3) |

---

## Features

### ✅ Available in MVP (V1)
- [x] Period logging with per-day flow intensity (Spotting / Light / Medium / Heavy)
- [x] Monthly calendar with color-coded period, prediction, fertile window, and ovulation markers
- [x] Cycle predictions using transparent weighted moving average algorithm with confidence intervals
- [x] Fertile window and ovulation estimation (with medical disclaimer)
- [x] Symptom tracking — Pain, Mood, Discharge, Energy, Digestion, Skin, Intimacy
- [x] Cycle history with outlier exclusion toggle
- [x] Basic statistics — average cycle length, period duration, SD, regularity status
- [x] Configurable reminders with discreet notification mode (masks sensitive content on lock screen)
- [x] Biometric and PIN app lock
- [x] AES-256 encrypted local database (SQLCipher)
- [x] Data export: CSV and JSON
- [x] Encrypted backup and restore
- [x] Dark mode and AMOLED black theme

### 🔜 Coming in V2
- [ ] Custom user-defined symptom categories and tags
- [ ] Interactive statistics charts and symptom correlation analysis
- [ ] Doctor-ready PDF report export
- [ ] Google Health Connect integration (steps, sleep, heart rate)
- [ ] Customizable dashboard (reorder widgets)
- [ ] Custom accent color and per-phase color themes

### 🔜 Coming in V3
- [ ] Partner sharing — QR code pairing, end-to-end encrypted, peer-to-peer sync
- [ ] Granular field-level sharing permissions (share cycle phase, not individual symptoms)
- [ ] Instant partner access revocation
- [ ] Pregnancy tracking mode
- [ ] Perimenopause support mode

---

## Screenshots

*Screenshots coming after initial UI implementation.*

---

## Tech Stack

| Component | Technology | Target Platforms |
|---|---|---|
| Language | **Kotlin 2.0+** & **Go 1.22+** | Universal (Android, iOS, Desktop, Server) |
| UI Framework | **Compose Multiplatform (Material 3)** | Android, iOS (SwiftUI bridge), Desktop (macOS, Windows, Linux) |
| Architecture | **Clean Architecture (KMP)** | Shared Domain, UI & Core Data layers |
| Dependency Injection | **Koin 4.0 Multiplatform** | Universal DI across all clients |
| Database | **Room KMP / SQLCipher (AES-256)** | Hardware-backed local storage |
| Sync Engine | **Go 1.22+ Relay Server (Zero-Knowledge)** | Self-hostable via Docker Compose |
| Networking | **Ktor Client (Multiplatform)** | Android (OkHttp), iOS (Darwin), Desktop (CIO) |
| Testing | **Kotlin Test, JUnit 5, MockK, Turbine** | Unified unit test suites across all targets |
| Build System | **Gradle Kotlin DSL + Version Catalogs** | Android APK/AAB, iOS XCFramework, Desktop DMG/MSI/DEB |

---

## Project Structure

```
Aroa/
├── shared/          # 90% of ALL code lives here (Compose Multiplatform)
│   ├── commonMain/  # Universal domain models, math calculator, UI screens & Koin modules
│   ├── androidMain/ # Android-specific hardware Keystore & platform bindings
│   ├── iosMain/     # Apple Keychain, UIKit bridge (MainViewController)
│   └── desktopMain/ # Desktop window application (macOS, Windows, Linux)
│
├── app/             # Android application shell (consumes :shared)
├── iosApp/          # Native Apple SwiftUI project (wraps :shared)
└── server/          # Go zero-knowledge multi-device sync relay server (Dockerized)
```
│   ├── history/    # Cycle history list
│   ├── statistics/ # Analytics and graphs
│   └── settings/   # App settings, privacy, reminders, partner
├── domain/
│   ├── model/      # Pure Kotlin domain entities
│   ├── usecase/    # Single-responsibility business operations
│   ├── calculator/ # CycleCalculator — transparent, stateless, 100% unit tested
│   └── repository/ # Repository interfaces
└── data/
    ├── local/
    │   ├── db/         # Room database, DAOs, entities, TypeConverters
    │   ├── datastore/  # Proto DataStore for preferences
    │   └── encryption/ # Android Keystore integration, backup encryption
    ├── repository/     # Repository implementations
    ├── mapper/         # Entity ↔ Domain model mappers
    └── worker/         # WorkManager workers and BootReceiver
```

See [`docs/TECHNICAL_ARCHITECTURE.md`](docs/TECHNICAL_ARCHITECTURE.md) for the full architecture diagram and design decisions.

---

## Documentation

| Document | Description |
|---|---|
| [`docs/PRODUCT_REQUIREMENTS.md`](docs/PRODUCT_REQUIREMENTS.md) | Full MVP, V2, V3 feature specifications |
| [`docs/TECHNICAL_ARCHITECTURE.md`](docs/TECHNICAL_ARCHITECTURE.md) | Architecture, package structure, patterns |
| [`docs/DATABASE_SCHEMA.md`](docs/DATABASE_SCHEMA.md) | All Room entities, relationships, DAOs |
| [`docs/CYCLE_CALCULATION_SPEC.md`](docs/CYCLE_CALCULATION_SPEC.md) | Prediction algorithm with worked examples and unit test spec |
| [`docs/PRIVACY_AND_SECURITY.md`](docs/PRIVACY_AND_SECURITY.md) | Threat model, encryption design, partner sync protocol |
| [`docs/UI_UX_DESIGN_SYSTEM.md`](docs/UI_UX_DESIGN_SYSTEM.md) | Color system, typography, component library, calendar design |
| [`docs/DEVELOPMENT_ROADMAP.md`](docs/DEVELOPMENT_ROADMAP.md) | Milestone plan with acceptance criteria |
| [`docs/TESTING_STRATEGY.md`](docs/TESTING_STRATEGY.md) | Test pyramid, unit test spec, CI pipeline |
| [`research/FLO_PRODUCT_RESEARCH.md`](research/FLO_PRODUCT_RESEARCH.md) | Reference product analysis |
| [`research/FLO_FEATURE_INVENTORY.md`](research/FLO_FEATURE_INVENTORY.md) | Feature-by-feature analysis and Aroa positioning |
| [`research/ANDROID_REVERSE_ENGINEERING_PLAN.md`](research/ANDROID_REVERSE_ENGINEERING_PLAN.md) | APK analysis plan |
| [`research/SCREEN_AND_USER_FLOW_ANALYSIS.md`](research/SCREEN_AND_USER_FLOW_ANALYSIS.md) | UX analysis and user flow diagrams |

---

## Getting Started

### Prerequisites
- **Android Studio** (latest stable — Ladybug or newer)
- **JDK 21** (`brew install --cask temurin@21` on macOS)
- **Android SDK** — API 26 minimum, API 35 target (installed via Android Studio SDK Manager)

### Build & Run

```bash
git clone https://github.com/yourusername/aroa.git
cd aroa
./gradlew assembleDebug
```

Or open in Android Studio and click **Run**.

### Install on device via ADB

```bash
./gradlew installDebug
```

### Run all unit tests

```bash
./gradlew test
```

### Run connected Android tests (requires device or emulator)

```bash
./gradlew connectedAndroidTest
```

---

## Contributing

Contributions are welcome. Aroa is at an early stage — the best time to shape its direction.

1. Fork the repository
2. Create a feature branch: `git checkout -b feature/your-feature-name`
3. Commit your changes following [Conventional Commits](https://www.conventionalcommits.org/)
4. Ensure all tests pass: `./gradlew test lint`
5. Submit a pull request

Please read `CONTRIBUTING.md` for full guidelines (coming soon).

### What We Need Help With
- Original app icon and illustration design (SVG/vector, license-compatible)
- Translations and locale support
- Accessibility review and TalkBack testing
- Additional unit tests for edge cases in `CycleCalculator`
- F-Droid packaging and metadata

---

## Privacy Promise

Aroa will never collect, transmit, or sell your health data.

Your menstrual data stays on your device, encrypted, under your exclusive control. This is not a marketing claim — it is verifiable in the source code. The MVP has no `INTERNET` permission declared in `AndroidManifest.xml`. You can verify this yourself.

---

## License

This project is licensed under the **Apache License 2.0**. See the [LICENSE](LICENSE) file for details.

Apache 2.0 means: you can use, modify, and distribute this code freely, including in other projects, as long as you include the original license and copyright notice. Aroa does not impose copyleft restrictions on derivative works.

---

## Disclaimer

Aroa is not a medical device. It is not approved by any regulatory body (FDA, EU MDR, or otherwise).

Cycle predictions and fertile window estimates produced by Aroa are algorithmic approximations based on historical data you provide. They are clearly labeled as estimates.

**Do not use Aroa as a method of contraception.** Do not make medical decisions based solely on Aroa's predictions. Consult a qualified healthcare provider for reproductive health advice.

---

## Acknowledgments

Built with [Jetpack Compose](https://developer.android.com/jetpack/compose), [Room](https://developer.android.com/training/data-storage/room), [SQLCipher for Android](https://www.zetetic.net/sqlcipher/sqlcipher-for-android/), and the Android Jetpack ecosystem.

Motivated by the belief that people who menstruate deserve health tools that respect them.

