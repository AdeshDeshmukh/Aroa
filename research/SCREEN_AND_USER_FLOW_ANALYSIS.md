# Screen-by-Screen UX & User Flow Analysis

> **Target Application:** Flo Health Reference Application  
> **Source Basis:** Public store screenshots, official video walkthroughs, and published product design documentation *(Visual-Reference-Only; awaiting live APK extraction)*  
> **Scope:** 15 Key Screens and Primary User Flows  
> **Design Intent for Aroa:** Derive functional requirements, simplify user journeys, eliminate dark patterns, and design a calm, modern, and uncluttered experience.

---

## 1. High-Level Navigation Architecture

Flo utilizes a standard 5-tab bottom navigation pattern:
1. **Today / Dashboard:** Circular cycle status, daily stories, logging shortcut, insights.
2. **Insights / Library:** Curated articles, video courses, health assistant chat, audio.
3. **Secret Chats:** Anonymous community forum topics and discussion threads.
4. **Partner:** Partner linking code, companion status, couples quiz.
5. **Menu / Profile:** Settings, reminders, cycle parameters, account, subscriptions.

### Proposed Aroa Clean Navigation Hierarchy (Zero-Clutter Upgrade)
In contrast to Flo's content-heavy structure, Aroa simplifies navigation into a 4-tab utility-first architecture:
```
[ 1. Today (Dashboard) ] <---> [ 2. Calendar ] <---> [ 3. Statistics & Trends ] <---> [ 4. Settings & Privacy ]
```
*(Partner Sharing is accessible directly from Settings or via an optional top-bar companion icon)*.

---

## 2. Screen-by-Screen Inventory

### Screen 1: Onboarding Questionnaire
- **Purpose:** Collects baseline cycle metrics, health goals, and demographic context to initialize prediction algorithms.
- **Main UI Elements:** Multi-step wizard with progress indicator; single/multi-choice selection cards; date wheel pickers.
- **User Actions:** Selects primary goal (Track period, Try to conceive, Track pregnancy); inputs average cycle length, period duration, date of last period, birth year.
- **Data Displayed:** Friendly conversational prompts ("When did your last period start?", "How long does it usually last?").
- **Data Entered:** Goal enum, last period `LocalDate`, average cycle length `Int` (default 28), average duration `Int` (default 5).
- **Empty / Default State:** Sensible population defaults pre-selected (28 days / 5 days).
- **Flo Dark Pattern Observed:** Flo presents long series of pseudo-diagnostic questions ending in a sudden annual subscription paywall before reaching the app.
- **Aroa UX Improvement:** 3-step clean setup with immediate offline access; zero account creation required, zero paywall roadblocks.

---

### Screen 2: Account Creation & Anonymous Mode Setup
- **Purpose:** Provide secure profile initialization without risking identity linkage.
- **Main UI Elements:** Email/Google Sign-In buttons, subtle "Continue in Anonymous Mode" link.
- **User Actions:** User either authenticates or opts for Anonymous Mode.
- **Data Displayed:** Explanation of data encryption and account recovery warnings.
- **Data Entered:** Optional credentials or anonymous key acknowledgement.
- **Aroa UX Improvement:** **No account creation screen exists in Aroa.** The user lands directly in the app. Local SQLite database is initialized instantly with an on-device cryptographic key.

---

### Screen 3: Home / Dashboard (Today)
- **Purpose:** Primary touchpoint showing current cycle day, phase, and quick logging actions.
- **Main UI Elements:**
  - Large central circular cycle indicator (showing "Day 12: Follicular Phase" or "Period in 3 days").
  - Prominent "Log Period" or "Edit Period" button.
  - "Log Symptoms" quick pill button (+ icon).
  - Daily health card / insights summary.
- **User Actions:** Tap circle to view cycle details; tap "Log Period" to open flow modal; tap "+" to log symptoms; swipe horizontally to view upcoming days.
- **Data Displayed:** Current date, current cycle day, phase name, fertility indicator, logged symptoms preview.
- **Empty State (New user):** Circle displays "Day 1" or predicted phase based on onboarding date.
- **Flo Pain Point:** Cluttered with promotional banners ("Try Premium for 50% off") and video cards.
- **Aroa UX Improvement:** Minimalist, calm card layout. User can reorder or toggle widgets (e.g., hide fertility indicator if not desired).

---

### Screen 4: Menstrual Calendar (Month / Year View)
- **Purpose:** Holistic view of historical cycles, upcoming predicted periods, fertile windows, and logged symptoms across months.
- **Main UI Elements:**
  - Infinite vertical scroll or horizontal month swiper.
  - Distinct colored badges: Solid pink/red for logged period days; dotted/light pink for predicted periods; teal/green for fertile window; star or oval for ovulation day.
  - Small indicator dots below day numbers showing logged symptoms or sexual activity.
- **User Actions:** Tap any date to inspect details or open log drawer; long-press date to quick-toggle period start/end; filter overlay by symptoms.
- **Data Displayed:** Calendar grid with month and year headers; cycle length legends.
- **Edge States:** Overdue periods show caution indicator; missing months render without breaking layout.
- **Aroa UX Improvement:** Fast Compose-based month grid with custom theme colors and accessible high-contrast mode.

---

### Screen 5: Period Flow Logging (Modal / Sheet)
- **Purpose:** Record daily menstrual flow intensity.
- **Main UI Elements:** Bottom sheet modal with 4 flow intensity pills: Spotting, Light, Medium, Heavy. "Remove Period" button if already logged.
- **User Actions:** Tap intensity pill; tap "Save".
- **Data Displayed:** Currently selected flow level.
- **Data Entered:** Flow level enum.
- **Important Interaction:** Tapping on a date where no previous period exists creates a new cycle boundary; prompt user if the date creates an abnormally short cycle (< 15 days).

---

### Screen 6: Cycle History & Timeline
- **Purpose:** Review past cycles, historical variations, and trends over time.
- **Main UI Elements:** Chronological list or bar chart showing previous cycles with:
  - Start and end dates.
  - Total cycle length (e.g., 29 days).
  - Period duration (e.g., 5 days).
  - "Exclude from calculations" toggle switch for anomalous cycles (illness, surgery, travel).
- **User Actions:** Tap cycle row to edit boundary dates; tap toggle to exclude; tap "Export PDF" for medical records.
- **Empty State:** "Log at least 2 full cycles to view historical trends."

---

### Screen 7: Multidimensional Symptom Logging (Full Sheet)
- **Purpose:** Log physical, mental, and biometric signals for a specific date.
- **Main UI Elements:** Categorized grid of selectable chips (Pain, Mood, Discharge, Digestion, Libido, Sleep, Temperature, Weight, Notes).
- **User Actions:** Multi-select chips, enter numeric temperature/weight, write personal notes.
- **Data Displayed:** Active chips highlighted in accent color.
- **Aroa UX Improvement:** "Add Custom Symptom" button allowing users to define personal markers (e.g., "Migraine medication", "Iron pill", "Endo flare").

---

### Screen 8: Daily Health Insights & Phase Explanations
- **Purpose:** Educate users on the biological changes occurring in their current cycle phase (Follicular, Ovulatory, Luteal, Menstrual).
- **Main UI Elements:** Clean markdown card with concise medical explanation of hormone levels (Estrogen, Progesterone) and practical lifestyle tips (hydration, nutrition, exercise intensity).
- **Flo Constraint:** Flo locks detailed phase insights behind Premium paywall.
- **Aroa UX Improvement:** 100% free, scientifically backed, local offline medical knowledge library.

---

### Screen 9: Statistics, Regularity & Graphs
- **Purpose:** Visual representation of cycle regularity, average cycle length, and symptom frequency correlations.
- **Main UI Elements:**
  - Cycle length variation graph (bell curve or bar graph with normal 21–35 day range indicator).
  - Period length distribution.
  - Symptom frequency chart (e.g., "Bloating appears on Day 26–28 in 4 out of 5 cycles").
- **User Actions:** Switch time windows (3 months, 6 months, 12 months, all time); tap "Export Doctor Report".

---

### Screen 10: Reminders & Notifications Configuration
- **Purpose:** Configure timely local alerts.
- **Main UI Elements:** List of toggle switches with time pickers:
  - Period upcoming reminder (1, 2, or 3 days before).
  - Period late reminder.
  - Fertile window reminder.
  - Daily symptom logging reminder.
  - Oral contraceptive pill reminder.
  - "Discreet Notification Mode" toggle (masks message content on lock screen).
- **User Actions:** Toggle switch, set alarm time via time picker dialog.

---

### Screen 11: Privacy, Data & Backup Settings
- **Purpose:** Give users absolute sovereignty over their data.
- **Main UI Elements:**
  - "App Passcode / Biometric Lock" toggle.
  - "Export All Data (Encrypted Backup / JSON / CSV)".
  - "Import / Restore Backup".
  - "Delete All Data" (destructive red button with confirmation dialog).
  - Network audit log (shows 0 outgoing telemetry requests).

---

### Screen 12: Partner Sharing & Connection Screen
- **Purpose:** Pair two Android devices for cycle status sharing.
- **Main UI Elements:**
  - Status card: "Not connected" vs "Connected with [Partner Name]".
  - "Generate Pairing QR Code" button.
  - "Scan Partner QR Code" camera button.
  - Granular sharing checkboxes:
    - [x] Current Cycle Day & Phase
    - [x] Period Countdown & Predictions
    - [ ] Mood Summary
    - [ ] Physical Symptoms
    - [ ] Fertile Window
  - "Disconnect Partner & Revoke Access" button.

---

## 3. Core User Flow Diagrams

### Flow 1: Onboarding & First Cycle Setup (Aroa Streamlined Flow)

```mermaid
flowchart TD
    A[Launch Aroa] --> B[Welcome & Privacy Guarantee Screen]
    B --> C[Select Primary Goal: Track Cycle / Conceive / Pregnancy]
    C --> D[Input Last Period Date & Average Cycle Length]
    D --> E[Optional: Setup Biometric App Lock]
    E --> F[Generate Local Database & Cryptographic Key]
    F --> G[Arrive at Dashboard - Day X Displayed]
```

---

### Flow 2: Daily Period & Symptom Logging

```mermaid
flowchart TD
    A[Dashboard / Calendar] --> B[Tap 'Log Period' or Date]
    B --> C{Period Flowing?}
    C -- Yes --> D[Select Flow Intensity: Spotting / Light / Medium / Heavy]
    C -- No / Cancel --> E[Keep as Non-Period Day]
    D --> F[Optional: Tap '+' to Add Symptoms]
    F --> G[Select Mood, Pain, Discharge, Notes]
    G --> H[Tap 'Save & Done']
    H --> I[Update Local Room DB]
    I --> J[Trigger Recalculation Worker]
    J --> K[Refresh Dashboard & Calendar UI]
```

---

### Flow 3: Secure Partner Pairing (Zero-Knowledge E2EE)

```mermaid
sequenceDiagram
    autonumber
    actor User as Primary User (Android A)
    participant AppA as Aroa App A
    actor Partner as Partner (Android B)
    participant AppB as Aroa App B

    User->>AppA: Opens Partner Sharing -> Generates Pair
    AppA->>AppA: Creates ephemeral ECC Keypair & Shared Secret
    AppA->>User: Displays QR Code containing Public Key & Rendezvous Token
    Partner->>AppB: Opens Aroa -> Taps "Scan Partner QR"
    Partner->>AppA: Scans QR code with camera
    AppB->>AppB: Performs Diffie-Hellman Handshake
    AppB->>AppA: Sends encrypted confirmation via local LAN / Relay
    AppA->>User: Alerts "Partner Connected!"
    Note over AppA,AppB: Sync payloads are encrypted with E2EE Shared Secret. Primary user sets exact permissions.
```

