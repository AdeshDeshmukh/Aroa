# Aroa (आरोग्य / Sanctuary) — Master Architectural & Product Specification

> **Target Audience for this Document**: Autonomous AI Agents, Lead Engineers, and Clinical Product Designers taking over or collaborating on the Aroa codebase.

---

## 1. Executive Summary & Vision

### What is Aroa?
**Aroa** is an offline-first, zero-knowledge, privacy-first menstrual cycle tracking and holistic somatic wellness sanctuary built for Android (Jetpack Compose), iOS/Desktop (Kotlin Multiplatform), and supported by an optional self-hostable zero-knowledge Go synchronization server.

### Why Are We Building Aroa? (The Core Problem)
1. **The Post-Roe Privacy Crisis & Data Exploitation**: Commercial period tracking apps (Flo, Clue, etc.) monetize, profile, and have historically shared intimate reproductive health data with third-party data brokers, ad networks, and potentially law enforcement.
2. **The "Pathology" Mindset**: Existing cycle apps treat women's bodies like medical defects or rigid clockwork machines (demanding strict 28-day compliance, sending clinical red alerts, and causing anxiety).
3. **Cognitive Clutter & Cold Design**: Existing tools overwhelm users with numbers, cluttered calendar cells, and intrusive push notifications.

### Aroa's Core Philosophy & Mission:
* **The Body is a Sanctuary, Not a Defect**: Cycle tracking should bring somatic safety, oxytocin, and emotional comfort.
* **100% On-Device Privacy**: No mandatory logins, no trackers, no ad SDKs, no third-party analytics. All data is encrypted locally using SQLCipher (`AES-256-GCM`).
* **Clinical Integrity Rooted in Female Psychology**: Soft watercolor design systems, warm biophilic companions, and scientifically backed hormonal cycle phase guidance.

---

## 2. Technical Stack & Architecture

```
Aroa Monorepo Architecture
├── app/                  # Android Native App (Jetpack Compose, Room SQLCipher, Koin, WorkManager)
├── shared/               # Kotlin Multiplatform (KMP) Core Domain (Cycle Calculator, Models, KMP Repositories)
├── server/               # Self-hostable Zero-Knowledge End-to-End Encrypted Sync Server (Go 1.22, SQLite/PostgreSQL)
├── webApp/               # Zero-framework Interactive Sound & Biological Hormone Simulator (HTML5/Web Audio API/Three.js)
├── docs/                 # Full Product Requirements, Clinical Specs & Architecture Blueprints
└── .github/workflows/    # Automated CI/CD (GitHub Actions compiling APKs, Go tests, GitHub Pages)
```

### Key Libraries & Components:
* **UI Framework**: Android Jetpack Compose (Material3 + Custom Warm Sanctuary Theme tokens)
* **Dependency Injection**: Koin (`koin-android`, `koin-compose`)
* **Local Persistence**: Room DB with `SQLCipher` hardware encryption, DataStore Preferences
* **Coroutines & Reactive State**: Kotlin Coroutines, `StateFlow`, `collectAsStateWithLifecycle`
* **Multiplatform Core (`shared/`)**: Kotlin 2.0+, `kotlinx-datetime`, KMP domain logic
* **Sync Engine (`server/`)**: Go (Golang) 1.22 zero-knowledge blob storage with Argon2id passphrase derivation and AES-GCM envelope encryption.

---

## 3. The 4-Phase Biological Engine & Cycle Science

Aroa divides the menstrual cycle into four biological seasons, framing symptoms, diet, and rest according to hormonal shifts:

```
Cycle Phase Timeline (Default 28-Day Model)
[ Day 1 - 5: Menstrual ] ➔ [ Day 6 - 13: Follicular ] ➔ [ Day 14: Ovulatory Peak ] ➔ [ Day 15 - 28: Luteal ]
  Winter • Progesterone ↓    Spring • Estrogen ↑           Summer • LH Surge             Autumn • Progesterone ↑
```

1. **Menstrual Phase (Winter • Days 1–5)**:
   - *Hormones*: Estrogen & Progesterone plummet to their lowest levels.
   - *Physiology*: Endometrial shedding, lower basal body temperature, pelvic cramps.
   - *Somatic Need*: Rest, heat therapy, iron/magnesium replenishment, zero guilt for resting.
2. **Follicular Phase (Spring • Days 6–13)**:
   - *Hormones*: Follicle-Stimulating Hormone (FSH) rises, driving Estrogen production.
   - *Physiology*: Rising physical energy, mental clarity, insulin sensitivity increases.
   - *Somatic Need*: Complex carbohydrates, dynamic movement, creative initiation.
3. **Ovulatory Peak Phase (Summer • Days 14–16)**:
   - *Hormones*: Luteinizing Hormone (LH) surge triggers follicle release; peak testosterone and estrogen.
   - *Physiology*: Peak basal body temperature shift, highest fertility, peak confidence.
   - *Somatic Need*: Hydration, cooling cruciferous vegetables to metabolize estrogen.
4. **Luteal Phase (Autumn • Days 17–28)**:
   - *Hormones*: Corpus luteum produces high Progesterone; drops precipitously before next flow.
   - *Physiology*: Basal temperature stays elevated (+0.3°C to +0.5°C), metabolic rate increases, potential PMS/PMDD, water retention, and luteal sleep disruptions.
   - *Somatic Need*: Complex carbs (combating serotonin dips), magnesium, calming nighttime rituals.

---

## 4. Key Features Implemented to Date

### 1. The Clean 4-Phase Watercolor Calendar
* **Problem Solved**: Replaced double-stacked day/cycle numbers (e.g. `25/33`, `30/38`) that caused severe cognitive clutter.
* **Single Centered Date**: Clean date numbers (`1` to `31`) in clean typography.
* **Connected Watercolor Flow Bands**: Seamless soft rose pill contours across logged period bleeding days.
* **4-Phase Color Indicator Dots**:
  - 🌿 **Mint Green** (`#85B79D`): Follicular renewal.
  - 🍯 **Peach Glow & Gold Star (`★`)**: Ovulatory fertile window and peak day indicator.
  - 🪻 **Muted Lavender** (`#9E829C`): Luteal calming phase.
  - 🌸 **Soft Rose** (`#D96B82`): Menstrual flow.
* **Detail Card**: Detailed cycle phase metrics and cycle day numbers moved to the bottom card for clean separation.

### 2. Somatic Sanctuary Animation Suite
Hardware-accelerated Jetpack Compose Canvas animations rooted in female psychology:
* 🐱 **The Sleepy Cat (Primary App Mascot)**: A chubby calico kitten curled up in a soft dough-ball on a fleece cushion, hugging a warm pastel-pink hot-water bottle to her belly while purring and gently breathing. Soothes visceral pelvic cramps via mirror-neuron warmth.
* ☕ **The Cozy Ceramic Hearth**: Hand-thrown ceramic chamomile cup with delicate 4-second box-breathing steam ribbons for somatic cramp warmth.
* 🌙 **The Circalunar Tide**: Glowing crescent moon with pulsing halos over calm reflective water ripple rings, connecting 28-day cycles to nature's rhythms.
* 🧸 **Aroa Petal Companion**: Squishy living petal mascot in an oversized knit sweater with bouncy squash-and-stretch spring physics.

### 3. One-Tap Morning Sleep Tracker
* **Clinical Basis**: Progesterone spikes during the luteal phase frequently cause insomnia and night sweats, while the menstrual phase requires deep restorative sleep.
* **Lock-Screen Interactive Notification**: At 8:00 AM daily, Aroa fires an interactive notification with 3 direct tap actions:
  - `[ < 6 hrs ]` • `[ 7 – 8 hrs ]` • `[ 8+ hrs ]`
* **Zero-Friction Background Logging**: Handled via `SleepActionReceiver.kt`. Tapping an action records directly into Room DB (`DailyLogEntity`) without launching the app, presenting an encouraging toast from the Sleepy Cat.
* **Dashboard Sleep Card**: Matching in-app quick-tap pill selector (`SleepCheckInCard.kt`) offering phase-tailored restorative tips.

### 4. Sanctuary Care & Hygiene Guide
* **Clinical Products Guide**: Non-sponsored, eco-rated menstrual care guide (organic cotton pads, silicone cups, disc guides, period underwear) focusing on vaginal microbiome health and avoiding toxic fragrance/glycerin.
* **Responsive Layout Fix**: Repaired the squeezed vertical text bug in `SanctuaryCareCard.kt` (`P r o d u c t s` wrapping vertically) with `Modifier.weight(1f)` and `softWrap = false`.

### 5. Medical Wisdom Library & Interactive Tools
* **Paywall-Free Library**: 7 offline medical wisdom guides covering BBT rules, PMDD coping strategies, cervical mucus observation, and medical self-advocacy.
* **Web Hormone Simulator**: Accessible web dashboard with a 432 Hz Zen chime synthesizer, 3D interactive seed cards, and real-time biological hormone wave visualizers.

---

## 5. Repository Structure & Critical File Index

| File Path | Description / Responsibility |
| :--- | :--- |
| `app/src/main/java/com/aroa/app/ui/calendar/AroaCalendarDay.kt` | Calendar cell drawing single centered dates, watercolor dots, and connected flow bands. |
| `app/src/main/java/com/aroa/app/ui/calendar/CalendarScreen.kt` | Month grid, month switcher, cycle phase legend, and day detail bottom sheet. |
| `app/src/main/java/com/aroa/app/ui/animation/SanctuaryAnimationSuite.kt` | Canvas vector animations: Sleepy Cat, Hearth, Lunar Tide, and Companion Mascot. |
| `app/src/main/java/com/aroa/app/ui/splash/AroaSplashScreen.kt` | App opening screen featuring the Sleepy Cat breathing animation and somatic grounding affirmations. |
| `app/src/main/java/com/aroa/app/notification/SleepActionReceiver.kt` | BroadcastReceiver handling one-tap lock screen sleep actions without opening the app. |
| `app/src/main/java/com/aroa/app/ui/dashboard/SleepCheckInCard.kt` | Dashboard sleep check-in widget with 3 quick-tap pills and hormonal advice. |
| `app/src/main/java/com/aroa/app/ui/dashboard/SanctuaryCareCard.kt` | Hygiene & wellness care card with the fixed horizontal `[ 🛍️ Products → ]` button. |
| `app/src/main/java/com/aroa/app/ui/dashboard/DashboardScreen.kt` | Central sanctuary dashboard integrating cycle status, sleep check-in, and animations. |
| `shared/src/commonMain/kotlin/com/aroa/domain/calculator/CycleCalculator.kt` | Core mathematical algorithm computing cycle lengths, standard deviations, and ovulation dates. |
| `app/src/main/java/com/aroa/app/data/local/db/AroaDatabase.kt` | Room SQLCipher database managing daily logs, symptoms, reminders, and cycles. |
| `.github/workflows/ci.yml` | CI pipeline that runs unit tests and automatically builds/uploads `app-foss-debug.apk`. |

---

## 6. Recent Git History & Active PRs

* **PR #19** (`Merged`): GitHub Pages automated deployment & PR review templates.
* **PR #20** (`Merged`): Web interactive hormone visualizer, 432 Hz synthesizer & 3D cards.
* **PR #21** (`Merged`): Somatic ceremony overlays, follicular bloom canvas & haptic feedback engine.
* **PR #22** (`Open & CI Green ✓`): 
  - 4-Phase Watercolor Calendar (single centered numbers, peak star, phase dots).
  - Sleepy Cat mascot and Sanctuary Animation Suite.
  - Horizontal Products button layout fix.
  - One-tap morning sleep notification & Room DB integration.
  - Automatic debug APK CI artifact generation.

---

## 7. Immediate Next Steps for the Next AI Agent

1. **Merge PR #22**:
   - Fast-forward merge `feature/calendar-watercolor-pills-and-sanctuary-suite` into `main` after user review on Appetize.io.
2. **Weekly Sleep-Cycle Trend Chart**:
   - Aggregate the 1-tap sleep records (`DailyLogEntity.sleepHours`) over a 28-day rolling window to show users their sleep trends across Follicular vs. Luteal phases.
3. **Seed Cycling & Phase Nutrition Cards**:
   - Provide daily somatic food suggestions (e.g. Pumpkin/Flax seeds in Follicular, Sunflower/Sesame in Luteal) directly matching the active cycle phase.
4. **Wear OS / Smartwatch Companion**:
   - Export 1-tap sleep and symptom logging to Wear OS tiles for zero-phone friction.

