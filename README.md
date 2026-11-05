# 🌸 Aroa — Private Cycle Tracker & Somatic Wellness Sanctuary

> **An open-source, zero-telemetry menstrual cycle companion and somatic wellness sanctuary for Android, iOS, Desktop (macOS, Windows, Linux) & Web.**

[![Release](https://img.shields.io/badge/release-v0.3.21-rose.svg)](https://github.com/AdeshDeshmukh/Aroa/releases/tag/v0.3.21)
[![Website](https://img.shields.io/badge/website-Live%20Sanctuary-pink.svg)](https://adeshdeshmukh.github.io/Aroa/)
[![CI Status](https://img.shields.io/github/actions/workflow/status/AdeshDeshmukh/Aroa/ci.yml?branch=main&label=CI)](https://github.com/AdeshDeshmukh/Aroa/actions)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)
[![Platforms](https://img.shields.io/badge/platforms-Android%20%7C%20iOS%20%7C%20macOS%20%7C%20Windows%20%7C%20Linux%20%7C%20Web-brightgreen.svg)](https://kotlinlang.org/docs/multiplatform.html)
[![Language](https://img.shields.io/badge/language-Kotlin%202.0%20%2B%20Go-purple.svg)](https://kotlinlang.org)
[![UI](https://img.shields.io/badge/UI-Compose%20Multiplatform-orange.svg)](https://www.jetbrains.com/lp/compose-multiplatform/)
[![Privacy](https://img.shields.io/badge/telemetry-0%25%20(Local%20Encrypted)-success.svg)]()

---

> **Aroa** (*Tahitian: "Time of peace and tenderness"*).  
> Tracking your health should never feel clinical, judgmental, or commercialized. Aroa is built as a warm sanctuary where your reproductive data belongs exclusively to you — not to an algorithm, not to an ad broker, and not to a corporate cloud.

---

## 📥 Downloads (Latest Release: `v0.3.21`)

| Platform | Format | Architecture | Direct Download Link |
| :--- | :--- | :--- | :--- |
| **Android** | FOSS Standalone APK | `arm64-v8a`, `armeabi-v7a`, `x86_64` | [Download `app-foss-release.apk`](https://github.com/AdeshDeshmukh/Aroa/releases/download/v0.3.21/app-foss-release.apk) |
| **Android** | Google Play Store Bundle | Universal AAB | [Download `app-play-release.aab`](https://github.com/AdeshDeshmukh/Aroa/releases/download/v0.3.21/app-play-release.aab) |
| **macOS** | Desktop Disk Image (DMG) | Apple Silicon & Intel | [Download `Aroa-1.0.0.dmg`](https://github.com/AdeshDeshmukh/Aroa/releases/download/v0.3.21/Aroa-1.0.0.dmg) |
| **Windows** | Windows Installer (MSI) | x64 | [Download `Aroa-1.0.0.msi`](https://github.com/AdeshDeshmukh/Aroa/releases/download/v0.3.21/Aroa-1.0.0.msi) |
| **Linux** | Debian / Ubuntu Package | `amd64` | [Download `aroa_1.0.0_amd64.deb`](https://github.com/AdeshDeshmukh/Aroa/releases/download/v0.3.21/aroa_1.0.0_amd64.deb) |
| **Linux** | Universal Runnable JAR | Any OS with Java 21+ | [Download `Aroa-linux-x64-1.0.0.jar`](https://github.com/AdeshDeshmukh/Aroa/releases/download/v0.3.21/Aroa-linux-x64-1.0.0.jar) |
| **iOS** | Native LLVM Framework | `iosArm64`, `iosSimulatorArm64` | [Download `Aroa-iOS-Framework.zip`](https://github.com/AdeshDeshmukh/Aroa/releases/download/v0.3.21/Aroa-iOS-Framework.zip) |
| **iPhone / Web** | Offline Standalone PWA | Universal Web / Mobile Safari | [Open Web Sanctuary](https://adeshdeshmukh.github.io/Aroa/) |

---

## 🛡️ Why Aroa? (The Architecture of Trust)

Commercial cycle tracking apps monetize personal intimacy. The FTC found that market leaders routinely share sensitive reproductive data with third-party advertising networks despite stating otherwise in their privacy policies.

Aroa solves this problem not with marketing promises, but through **provable software architecture**:

| Feature | Commercial Apps (e.g. Flo) | Aroa |
| :--- | :--- | :--- |
| **Data Storage** | Corporate cloud databases | **100% on-device (AES-256 SQLCipher)** |
| **Account Required** | Mandatory email/social login | **Never (Zero accounts, zero signups)** |
| **Cloud Subpoena Risk** | High (court-ordered data disclosures) | **Mathematically impossible (No cloud server)** |
| **Internet Access** | Mandatory for tracking | **Zero network requests required** |
| **Pricing** | \$40–\$70/year paywalled features | **100% Free and Open Source forever** |
| **Prediction Engine** | Opaque "Black-Box" ML | **Open, transparent, auditable algorithms** |
| **Third-Party Trackers** | Meta Pixel, Google Analytics, AppsFlyer | **0 trackers, 0 SDKs, 0 telemetry** |

---

## ✨ Features & Somatic Wellness Suite

### 🌿 Somatic Rituals & Sensory Calming
* **Box-Breathing Startup Ritual:** Dual concentric animated breathing halos with a guided 4-second box cadence (*Inhale 4s • Hold 4s • Exhale 4s • Rest 4s*) and rotating daily micro-affirmations.
* **Period Start Reset Ceremony:** *"The Warmth Sanctuary Ripple"* — an ambient expanding ruby wave that replaces dread with grounding compassion and resting guidance.
* **Period End Renewal Ceremony:** *"The Renewal Dewdrop & Bloom"* — an ascending pearl dewdrop and botanical bloom celebrating follicular renewal and rising energy.
* **Calming Somatic Haptics:** Custom low-frequency tactile waveforms (gentle double heartbeat pulse on cycle resets).

### 🩸 Menstrual Intelligence & Tracking
* **Daily Flow Tracking:** Discreet logging for Spotting, Light, Medium, and Heavy flows.
* **Transparent Predictions:** Weighted Moving Average ($WMA$) cycle length calculation with confidence intervals and outlier rejection.
* **Ovulation & Fertile Windows:** Physiologically grounded calendar windows with clear clinical context.
* **Holistic Symptom Tracking:** Pain, Mood, Basal Body Temperature (BBT), Sleep Quality, Water Intake, and Energy.
* **Functional Seed Cycling Protocol:** Active daily tracking of hormonal phases:
  * *Days 1–14 (Follicular):* Organic Pumpkin + Flaxseeds (Estrogen balance & lignans).
  * *Days 15–28+ (Luteal):* Organic Sunflower + Sesame seeds (Progesterone synthesis & zinc).

### 🔒 Hardware-Grade Security
* **SQLCipher AES-256 Database:** Encrypted database stored locally on device.
* **Biometric App Lock:** Fingerprint, Face ID, and PIN app protection with background auto-lock.
* **Discreet Notification Mode:** Masks sensitive reproductive content on lock screens.
* **Private Multi-Device Sync:** Optional zero-knowledge peer-to-peer sync relay written in Go (Dockerized).

---

## 🏛️ Clean Architecture & Multiplatform Strategy

Aroa shares **90%+ of its domain logic, algorithms, and UI components** across Android, Desktop, iOS, and Web using **Compose Multiplatform**:

```
                              ┌────────────────────────────────────────┐
                              │          UI Layer (Compose M3)         │
                              │  Dashboard • Calendar • Sanctuary Care │
                              └───────────────────┬────────────────────┘
                                                  │
                              ┌───────────────────▼────────────────────┐
                              │     Domain Layer (Pure KMP Core)       │
                              │ CycleCalculator • SeedCycling • Sleep  │
                              └───────────────────┬────────────────────┘
                                                  │
                              ┌───────────────────▼────────────────────┐
                              │    Data Layer (Zero-Knowledge Local)   │
                              │  Room KMP • SQLCipher AES-256 • Ktor   │
                              └───────────────────┬────────────────────┘
                                                  │
        ┌──────────────┬──────────────────┼──────────────────┬──────────────┐
        ▼              ▼                  ▼                  ▼              ▼
  Android Shell    macOS (.dmg)     Windows (.msi)      Linux (.deb)    iOS (.zip)
```

---

## 📁 Repository Structure

```
Aroa/
├── shared/                       # Core Compose Multiplatform library (90%+ of codebase)
│   ├── commonMain/               # Multiplatform domain entities, calculations & UI
│   │   ├── domain/calculator/    # CycleCalculator (auditable, stateless calculation engine)
│   │   ├── domain/model/         # Cycle, Symptoms, SeedCycling, PhaseNutrition, Sleep
│   │   ├── domain/usecase/       # Single-responsibility business use cases
│   │   ├── di/                   # Koin Multiplatform dependency injection modules
│   │   └── util/PlatformTime.kt  # kotlinx-datetime multiplatform date/time engine
│   ├── desktopMain/              # Compose Desktop windows, sidebars, and desktop views
│   ├── androidMain/              # Android hardware biometric Keystore integration
│   └── iosMain/                  # Apple Foundation & UIKit controller bridge
│
├── app/                          # Native Android Application Shell
│   ├── ui/animation/             # Somatic Haptics & Cycle Ceremony animations
│   ├── ui/dashboard/             # Seed Cycling & Sanctuary cards
│   └── ui/splash/                # Box-Breathing Halos & rotating somatic affirmations
│
├── webApp/                       # Instant Offline PWA for iPhone & Browser
│   ├── manifest.json             # Standalone Progressive Web App manifest
│   ├── sw.js                     # Cache-first offline Service Worker
│   └── index.html                # Responsive sanctuary interface
│
├── iosApp/                       # Native Apple SwiftUI project (wraps :shared)
├── server/                       # Zero-Knowledge Go Relay Server (Dockerized optional sync)
├── docs/                         # Architecture, Security, Math & Clinical Specifications
└── .github/workflows/            # Multiplatform release & testing automation
```

---

## 🔬 Mathematical Prediction Algorithm

Aroa's prediction engine ([`CycleCalculator.kt`](shared/src/commonMain/kotlin/com/aroa/domain/calculator/CycleCalculator.kt)) is completely transparent, deterministic, and stateless.

### 1. Weighted Moving Average ($WMA$)
Rather than using an unpredictable cloud neural network, Aroa weights the user's most recent cycles with decreasing coefficients:
$$\text{Weights} = [3, 3, 2, 2, 1, 1]$$
$$\text{Predicted Cycle Length} = \frac{\sum_{i=0}^{n-1} (\text{CycleLength}_i \times \text{Weight}_i)}{\sum_{i=0}^{n-1} \text{Weight}_i}$$

### 2. Adaptive Outlier Rejection
Cycles caused by acute illness, travel, or emergency contraception are isolated using the **Interquartile Range ($IQR$)**:
$$\text{IQR} = Q_3 - Q_1$$
$$\text{Inlier Range} = [Q_1 - 1.5 \times \text{IQR}, \; Q_3 + 1.5 \times \text{IQR}] \cap [18, 55]$$

---

## 🛠️ Build & Development Guide

### Prerequisites
* **JDK 21** (`brew install openjdk@21` on macOS)
* **Android Studio** (Ladybug or newer)
* **Gradle 8.10.2**

### 1. Clone the Repository
```bash
git clone https://github.com/AdeshDeshmukh/Aroa.git
cd Aroa
```

### 2. Build Android Application
```bash
# Build FOSS Release APK
gradle :app:assembleFossRelease

# Build Google Play Bundle
gradle :app:bundlePlayRelease
```

### 3. Build Desktop Applications
```bash
# Package macOS DMG (on macOS)
gradle :shared:packageDmg

# Package Windows MSI (on Windows)
gradle :shared:packageMsi

# Package Linux DEB (on Linux)
gradle :shared:packageDeb
```

### 4. Build iOS Framework
```bash
gradle :shared:linkReleaseFrameworkIosArm64 :shared:linkReleaseFrameworkIosSimulatorArm64 -Dorg.gradle.jvmargs="-Xmx6144m -XX:+UseG1GC"
```

### 5. Run Unit Test Suites
```bash
# Run unit tests across Android and Desktop
gradle :app:testFossDebugUnitTest :shared:desktopTest
```

---

## 🤝 Contributing

We welcome contributions from developers, clinicians, UI/UX designers, and translators!

1. Fork the repo: `https://github.com/AdeshDeshmukh/Aroa`
2. Create a feature branch: `git checkout -b feature/amazing-feature`
3. Commit with [Conventional Commits](https://www.conventionalcommits.org/): `git commit -m 'feat: add tampon wear-time safety timer'`
4. Push to branch: `git push origin feature/amazing-feature`
5. Open a Pull Request!

---

## 📜 Medical & Safety Disclaimer

> **Aroa is a self-care and health tracking companion, not a certified medical device.**  
> Predictions, fertile windows, and seed cycling guidance are algorithmic approximations. Aroa must **never be used as a form of contraception** or as a substitute for professional medical diagnosis. Consult a licensed gynecologist or healthcare provider for clinical medical advice.

---

## 📄 License

Aroa is proudly open-source under the **[Apache License 2.0](LICENSE)**.
