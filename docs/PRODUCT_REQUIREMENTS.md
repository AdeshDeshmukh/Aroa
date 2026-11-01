# Aroa — Product Requirements Document

> **Version:** 1.0 (Pre-Implementation)
> **Status:** Draft — Awaiting Approval Before Coding Begins
> **Project:** Aroa — Open-Source, Privacy-First Android Menstrual Cycle Tracker

---

## 1. Product Vision & Core Principles

### Vision Statement
Aroa is a calm, trustworthy, and highly customizable menstrual cycle tracking application for Android. It gives users complete ownership of their most sensitive health data — stored locally, encrypted on-device, with no accounts, no subscriptions, no telemetry, and no paywalls — ever.

Aroa is not a Flo clone. It is what a menstrual health app should have been from the start.

### Core Principles

| Principle | What It Means in Practice |
|---|---|
| **Local-First** | All data lives on the user's device. Zero mandatory network calls in MVP. Zero cloud accounts. |
| **Zero Monetization Friction** | 100% free and open-source. No feature gating. No trials. No subscription prompts. |
| **Algorithm Transparency** | Users can understand why a date was predicted. Open calculation engine, auditable by anyone. |
| **Privacy by Default** | Discreet notifications on by default. Biometric lock encouraged at setup. `FLAG_SECURE` on sensitive screens. No telemetry SDKs. |
| **Extreme Customizability** | Composable dashboard, custom themes, custom symptoms, configurable calendar. The app adapts to the user, not the reverse. |
| **Calm UX** | No popups, no urgency patterns, no dark UX. One task per screen. Respectful of the user's intelligence. |

### Target Users
Aroa serves anyone who menstruates and wants a respectful, private, powerful tracker. Specifically:
- Users frustrated by Flo's paywall aggression and privacy record
- Privacy-conscious users who refuse to upload reproductive data to corporate servers
- Users with complex or irregular cycles (PCOS, endometriosis, perimenopause) who need flexibility
- Tech-savvy users and developers who want an open-source, auditable health tool
- Users who want to share cycle information with a partner without creating corporate accounts

---

## 2. MVP Features — V1 (Essential First Release)

### Feature 1: Onboarding Flow

**Description:** A clean 3-step wizard that collects minimal baseline data and initializes the local encrypted database. No account creation. No email. No paywall.

**User Value:** Gets users into the app in under 60 seconds with a working prediction immediately visible.

**Steps:**
1. Goal selection (Track Cycle / Trying to Conceive / Currently Pregnant)
2. Last period start date + estimated cycle length (default 28 days pre-selected)
3. Optional: Enable biometric/PIN app lock

**Implementation Complexity:** Low

**Dependencies:** Room + SQLCipher initialized, DataStore preferences, Navigation

**Privacy/Security:** No personal identifiers collected. No network calls. Local DB key generated on-device via Android Keystore.

**Acceptance Criteria:**
- Completes in ≤ 3 screens
- All inputs have sensible defaults (user can tap through without entering anything)
- Data persisted to encrypted Room DB before navigating to Dashboard
- On re-launch: Skip onboarding if already completed

---

### Feature 2: Period Logging

**Description:** Log menstrual flow intensity (Spotting / Light / Medium / Heavy) for any calendar date. Create, edit, and delete period days retroactively.

**User Value:** The foundational data input that enables all predictions, cycle calculations, and history.

**Implementation Complexity:** Medium (retroactive editing logic, cycle boundary detection)

**Key Behaviors:**
- Tapping any date → opens period logging bottom sheet
- First period day of a new cycle → creates new Cycle record
- Retroactive edits to past period dates → recalculate affected cycle boundaries
- Gap tolerance: 1-day gap mid-period is treated as same period, not two separate ones
- Short cycle warning: If new period start < 21 days from previous → prompt user to confirm

**Privacy/Security:** All data written exclusively to local encrypted Room DB.

**Acceptance Criteria:**
- Flow intensity saved per day
- Cycle boundaries auto-detected correctly
- Retroactive edits don't corrupt historical cycle records
- "Remove period" functionality works

---

### Feature 3: Calendar View

**Description:** A month-grid calendar with visual color coding for period days, predictions, fertile window, and symptom indicators. The central navigation surface of the app.

**User Value:** At-a-glance visibility of past, present, and upcoming cycle states.

**Visual Encoding:**
- Logged period days: Solid primary color fill
- Predicted period days: Primary color at 30% opacity with dashed border
- Fertile window: Tertiary/teal accent tint
- Estimated ovulation day: Tertiary accent with indicator ring
- Today: Bold accent outline ring
- Symptom indicator: 1–3 small colored dots below day number
- "Late" indicator: Caution color on predicted start date if overdue

**Implementation Complexity:** Medium-High (infinite scroll, custom Compose drawing)

**Acceptance Criteria:**
- Infinite vertical scroll between months
- Tap date → open day detail / logging sheet
- Correct visual states for all day types
- No layout breakage on month boundaries, leap years, or minimal data

---

### Feature 4: Dashboard (Today Screen)

**Description:** The primary landing screen. Shows current cycle status, quick-action buttons, and key upcoming events. Composable card layout.

**User Value:** Answers "where am I in my cycle?" instantly on every app open.

**UI Cards (default order):**
1. **Cycle Status Ring** — Large circular arc showing day number, phase name, countdown to next period
2. **Quick Actions Row** — "Log Period" + "Log Symptoms" buttons
3. **Today Summary** — Logged symptoms for today, phase description
4. **Upcoming Events** — "Period in X days", "Fertile window starts in X days"

**Implementation Complexity:** Medium

**Acceptance Criteria:**
- Cycle status ring displays correct day and phase
- Late period state shown if applicable
- Quick-action buttons navigate correctly
- Dismissable/reorderable in V2

---

### Feature 5: Cycle Predictions Engine

**Description:** Predict next period start/end date using a weighted moving average of the last 3–6 completed cycles, with confidence intervals.

**User Value:** Reduces anxiety about unexpected periods; enables forward planning.

**Algorithm (summary — see CYCLE_CALCULATION_SPEC.md for full spec):**
- Weighted moving average with recency bias (last 6 cycles, weights: [3,3,2,2,1,1])
- Confidence interval: ±max(2, round(SD)) days
- Cold start (0 cycles): Use onboarding defaults
- Irregular cycles (SD > 4 days): Widen window, show range instead of single date

**Medical Disclaimer:** All predictions labeled "Estimated" and disclaim contraceptive use.

**Implementation Complexity:** Medium (pure Kotlin, well-defined algorithm)

**Acceptance Criteria:**
- Predictions update within 1 second of any period log change
- Confidence interval displayed
- "Estimated" label always present
- Fertile window / ovulation medical disclaimer visible
- Irregular cycle flag shown when SD > 4 days

---

### Feature 6: Basic Fertile Window Estimation

**Description:** Calendar-method fertile window: 6 days ending on estimated ovulation day.

**User Value:** Informs users of high-probability conception window or helps interpret discharge/mood changes.

**Calculation:** `ovulation_est = predicted_next_period - luteal_phase_length` (default 14 days, configurable 10–16).

**Important:** Not a contraceptive tool. Medical disclaimer shown prominently on every fertile window display.

**Implementation Complexity:** Low (derived from prediction)

**Acceptance Criteria:**
- Suppressed if user enables "Hormonal Contraceptive Mode" in settings
- Medical disclaimer always visible when fertile window is shown
- User can disable fertile window display entirely in settings

---

### Feature 7: Symptom & Lifestyle Logging

**Description:** Log physical, emotional, and biometric signals for any day using a categorized chip-based UI.

**Default Symptom Categories:**
- **Flow** (auto-populated from period log)
- **Pain:** Cramps, Headache, Backache, Breast tenderness, Joint pain, Pelvic pain
- **Mood:** Calm, Happy, Energetic, Mood swings, Irritable, Sad, Anxious, Depressed
- **Discharge:** None, Spotting, Sticky, Creamy, Egg-white, Watery, Unusual
- **Energy:** High, Normal, Low, Exhausted
- **Digestion:** Bloating, Nausea, Cravings, Appetite change
- **Skin:** Acne, Glowing, Dry, Oily
- **Sleep & Biometrics:** Hours slept, Basal Body Temp (°C), Weight (kg), Water (ml)
- **Notes:** Freeform text

**Implementation Complexity:** Medium

**Acceptance Criteria:**
- Multi-select chips within categories
- Numeric inputs for BBT, weight, sleep, water
- Notes field (no character limit)
- Symptoms visible as indicator dots on calendar
- Day detail screen shows all logged symptoms

---

### Feature 8: Cycle History

**Description:** Chronological list of all completed cycles with key metrics.

**User Value:** Enables pattern recognition and manual data review.

**Displayed per cycle:** Start date, end date, cycle length (days), period duration (days), "Exclude from calculations" toggle

**Implementation Complexity:** Low

**Acceptance Criteria:**
- All completed cycles listed
- Exclude toggle immediately recalculates predictions
- Tap cycle → shows all period days and symptoms for that cycle
- "Fewer than 2 completed cycles" empty state shown

---

### Feature 9: Local Notifications & Reminders

**Description:** Configurable local WorkManager-based notifications. No external push notification service.

**Notification Types:**
- Period approaching (1, 2, or 3 days before predicted start)
- Period late (triggered when predicted date passes without log)
- Fertile window starting (if enabled)
- Daily symptom log reminder (user-set time)
- Oral contraceptive pill reminder

**Discreet Mode (default ON):** Replaces notification title/body with "Aroa — You have a reminder" to protect privacy on lock screens.

**Implementation Complexity:** Medium (WorkManager scheduling, boot receiver, Android 13+ permission)

**Acceptance Criteria:**
- Notifications fire at correct times
- Survive device reboot (boot receiver reschedules)
- Android 13+ POST_NOTIFICATIONS permission handled gracefully
- Discreet mode masks all sensitive content
- Notification channels properly configured

---

### Feature 10: App Lock (Biometric & PIN)

**Description:** Gate app access behind biometric authentication (fingerprint/face) or PIN fallback.

**User Value:** Physical device privacy — prevents a partner, family member, or stranger from opening the app.

**Implementation Complexity:** Low-Medium

**Lock Triggers (configurable):** Always on open / After 30 seconds / After 1 minute / After 5 minutes

**Acceptance Criteria:**
- BiometricPrompt with hardware-backed CryptoObject
- PIN fallback when biometric unavailable
- Lock screen does not reveal any cycle data
- `FLAG_SECURE` prevents screenshot of lock screen
- Settings to change timeout and disable lock

---

### Feature 11: User Settings & Preferences

**Description:** Configurable app-wide preferences stored in Proto DataStore.

**Settings:**
- Theme: Light / Dark / System default
- First day of week: Monday / Sunday / Saturday
- Luteal phase length: 10–16 days (default 14)
- Hormonal contraceptive mode: On / Off (suppresses fertile window)
- Average cycle length override: Manual entry
- Show fertile window: On / Off
- Show ovulation: On / Off
- Reminder configuration
- App lock configuration
- Data export / backup

**Implementation Complexity:** Low

---

### Feature 12: Encrypted Local Data Persistence

**Description:** All data stored in a SQLCipher-encrypted Room database on-device. Zero network calls. No internet permission in AndroidManifest.

**Implementation Complexity:** Medium (SQLCipher setup, Android Keystore key management)

**Acceptance Criteria:**
- Database file unreadable without correct key
- Android Keystore-managed encryption key
- Auto-backup disabled for database file in manifest
- `FLAG_SECURE` prevents screen content appearing in recent apps

---

## 3. V2 Features — Advanced Functionality

| Feature | User Value | Complexity | Dependency |
|---|---|---|---|
| **Customizable Dashboard** | Reorder/toggle widget cards | Medium | V1 Dashboard |
| **Multiple Themes & Custom Colors** | Personalization, AMOLED black | Medium | V1 Theme system |
| **Custom Symptom Tags** | Track medications, Endo flares, etc. | Medium | V1 Symptom logging |
| **Detailed Cycle Statistics** | Interactive bar charts, cycle length distribution, symptom correlation heatmaps | High | V1 Cycle history |
| **Notes / Daily Journal** | Rich personal observations | Low | V1 Symptom logging |
| **Advanced Reminders** | Pill reminder, BBT reminder, custom | Medium | V1 Reminders |
| **Data Export (CSV, JSON, PDF)** | Doctor appointments, backup | Medium | V1 Data layer |
| **Encrypted Backup & Restore** | Device migration | Medium-High | V1 Data layer |
| **Google Health Connect** | Steps, sleep, HR sync | High | Android Health Connect API |
| **Accessibility Audit & Improvements** | TalkBack, high contrast, font scaling | Medium | Full V1 |
| **BBT & LH Strip Input** | Refined ovulation detection | Medium | V1 Symptom + Prediction |

---

## 4. V3 Features — Differentiating Functionality

| Feature | User Value | Complexity | Privacy Notes |
|---|---|---|---|
| **Partner Sharing (QR Pairing)** | Share cycle status with partner | High | E2EE required — see PRIVACY doc |
| **Granular Sharing Permissions** | Field-level control (phase only, no symptoms) | Medium | Permissions stored locally only |
| **Instant Revocation** | Remove partner access immediately | Low | Must delete all cached partner data |
| **P2P / Zero-Knowledge Relay** | Offline-capable sync, no plaintext on server | Very High | Core security requirement |
| **Pregnancy Mode** | Gestational tracking, kick counter | High | Separate feature flag |
| **Perimenopause Mode** | Adapted for irregular/lengthening cycles | Medium | Cycle model adaptation |
| **Multi-Device Sync** | User's own devices via encrypted backup | High | User-controlled, no server-side plaintext |
| **Advanced Calendar Themes** | Per-phase custom colors, seasonal themes | Low | Cosmetic |

---

## 5. Features Deliberately Excluded

These features are explicitly out of scope for Aroa:

| Feature | Reason for Exclusion |
|---|---|
| **Community forum / "Secret Chats"** | Privacy risk, moderation burden, scope creep, not core utility |
| **AI health chatbot / assistant** | Medical liability, scope creep, requires backend |
| **Content feed / article library** | Aroa is not a media platform |
| **Subscription payments / in-app purchases** | 100% free and open-source; monetization conflicts with mission |
| **Mandatory cloud accounts / server registration** | Directly contradicts local-first privacy model |
| **Advertising SDKs / analytics trackers** | Zero compromise on this |
| **Social sharing ("share your cycle")** | Privacy violation pattern |
| **Celebrity health advice or branded content** | Not aligned with calm, clinical utility mission |

---

## 6. Official Product & Architectural Decisions

The eight foundational product and architectural decisions have been finalized:

| # | Domain | Final Decision | Architectural Implementation |
|---|---|---|---|
| **1** | **License** | **Apache License 2.0** | Permissive, business-friendly, protects patent rights while keeping Aroa 100% free and open-source forever. |
| **2** | **Distribution** | **All Three: Google Play, F-Droid, GitHub Releases** | Single Kotlin/Compose codebase with flavor/build type separation for signing, F-Droid FOSS compliance, and Google Play Health Apps declaration. |
| **3** | **Partner Sharing** | **Self-Hosted Relay in V3 (Modular Sync)** | No third-party notification sync (e.g. ntfy) for sensitive health payloads. Sync architecture designed as an interface in V1/V2 so a self-hosted E2EE relay plugs in cleanly in V3. |
| **4** | **Crash Reporting & Diagnostics** | **Zero Automatic Telemetry; Optional Local Diagnostic Export** | No automatic transmission of personal or diagnostic data. User can manually export a strictly sanitized local diagnostic log (device model, OS version, app error codes — zero health logs). |
| **5** | **Temperature Units** | **User-Selectable (Celsius & Fahrenheit)** | Canonically stored in Celsius internally; user toggles unit in Settings. Defaults to device locale at first launch. |
| **6** | **Health Connect** | **Read-Only Initially (V2)** | Import supported health metrics (sleep, steps, resting HR) with explicit granular runtime permissions. Write capabilities deferred to a subsequent release with explicit consent. |
| **7** | **Pregnancy Mode** | **Goal Selection in V1; Minimal Countdown in V2** | Onboarding includes pregnancy goal to adapt cycle messaging, but complex pregnancy tracking (kick counters, contraction timers) is postponed to V2 to keep MVP focused. |
| **8** | **Internationalization (i18n)** | **i18n from Day 1; English Initially** | 100% of user-facing strings externalized in `res/values/strings.xml`, locale-aware dates (`java.time.format`), numbers, plurals, and RTL layout support baked into Compose from Milestone 0. |

