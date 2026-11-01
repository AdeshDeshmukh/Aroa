# Flo Feature Inventory & Aroa Gap Analysis

> **Target Application:** Flo Ovulation & Period Tracker (`org.iggymedia.periodtracker`)  
> **Source Verification:** Official Flo Health website, Google Play Store listing, help articles, user documentation, and verified public teardowns.  
> **Date:** November 2026

---

## Comprehensive Feature Matrix

### 1. Daily Cycle & Menstruation Logging

* **1. Feature Name:** Menstrual Flow Logging (Period Log)
* **2. Problem Solved:** Eliminates guesswork around cycle start and end dates; records bleeding intensity for clinical tracking and accurate future predictions.
* **3. How User Interacts:** Taps "Log Period" button on the dashboard or selects any date in the calendar; taps flow chips (Spotting, Light, Medium, Heavy) and confirms.
* **4. Expected Inputs:** Date/time, bleeding intensity (ordinal 1–4), optional flow consistency notes.
* **5. Expected Outputs:** Visual red highlight on calendar dates; updates current cycle day counter; recalculates next expected period date and cycle statistics.
* **6. Important States & Edge Cases:**
  * *Single day flow followed by gap:* System treats as spotting or start of cycle depending on gap length.
  * *Intermenstrual bleeding (breakthrough bleeding):* Needs disambiguation from new cycle start.
  * *Retroactive editing:* User logs period 5 days late; system must retroactively adjust previous cycle end and current cycle start without corrupting historical intervals.
* **7. Pricing Status:** Free.
* **8. Aroa Release Relevance:** **MVP (Essential Core)**.
* **9. Evidence & Sources:** [Flo Menstrual Cycle Tracking Guide](https://flo.health/menstrual-cycle/health/period), Google Play Store screenshots.
* **10. Confidence Level:** Confirmed (100%).

---

### 2. Algorithmic Period & Cycle Prediction

* **1. Feature Name:** Period & Cycle Duration Prediction Engine
* **2. Problem Solved:** Reduces anxiety about sudden period onset, enables planning around travel, events, and medical appointments.
* **3. How User Interacts:** Passive consumption via main dashboard ring/cards and calendar month view (indicated with light pink or dotted rings).
* **4. Expected Inputs:** Historical start dates, cycle durations over past 3–12 months, user birth date/age, reported regularity during onboarding.
* **5. Expected Outputs:** Predicted future period start date, predicted period end date, confidence interval (e.g., ±2 days), cycle length estimate.
* **6. Important States & Edge Cases:**
  * *First-time user (cold start):* Uses population average (28-day cycle, 5-day duration) or onboarding questionnaire inputs.
  * *Irregular cycles (SD > 4 days):* Displays wider range, suppresses tight single-day date promises.
  * *Overdue period:* Once `current_date > predicted_start_date`, status switches to "Period late by X days".
* **7. Pricing Status:** Free for next cycle; multi-month extended forecasts (3–6 months out) gated behind Premium.
* **8. Aroa Release Relevance:** **MVP (Single cycle)**; V2 (Multi-cycle and standard deviation visualization).
* **9. Evidence & Sources:** [Flo Cycle Predictions](https://flo.health/menstrual-cycle/health/period/how-flo-predicts-period), InDataLabs case study on Flo ML models.
* **10. Confidence Level:** Confirmed (100%).

---

### 3. Fertile Window & Ovulation Estimation

* **1. Feature Name:** Fertile Window & Ovulation Estimator
* **2. Problem Solved:** Assesses probability of conception for users attempting pregnancy or monitoring fertile physiological states.
* **3. How User Interacts:** Viewed as teal/blue highlight badges on calendar and dashboard indicator ("High chance of getting pregnant", "Ovulation day").
* **4. Expected Inputs:** Cycle start dates, historical luteal phase assumption (default 14 days prior to next period), optional basal body temperature (BBT), optional LH ovulation test strip results.
* **5. Expected Outputs:** 6-day fertile window (5 days prior to estimated ovulation + ovulation day), estimated ovulation date.
* **6. Important States & Edge Cases:**
  * *Irregular cycles:* Ovulation estimates become highly unreliable; app displays medical cautionary notices.
  * *Contraceptive pill mode:* Fertile window calculation is suppressed if hormonal birth control is selected in settings.
* **7. Pricing Status:** Free (basic window); Premium for in-depth daily conception probability scores (e.g., "78% chance today").
* **8. Aroa Release Relevance:** **MVP (Basic calculation with clear non-contraception disclaimer)**; V2 (BBT and LH strip input integration).
* **9. Evidence & Sources:** [Flo Ovulation Calculator](https://flo.health/tools/ovulation-calculator).
* **10. Confidence Level:** Confirmed (100%).

---

### 4. Daily Physical & Emotional Symptom Tracking

* **1. Feature Name:** Multidimensional Symptom & Lifestyle Logger
* **2. Problem Solved:** Identifies recurring patterns (e.g., luteal-phase migraines, PMS mood drops, ovulation cramps) and creates structured medical logs.
* **3. How User Interacts:** Opens bottom sheet modal or daily logging screen; taps categorised chips (Pain, Mood, Discharge, Digestion, Energy, Skin, Sex); adds freeform notes.
* **4. Expected Inputs:** Categorized selections (enum values), numeric ratings (intensity 1–5), quantitative values (water in ml, weight in kg, hours of sleep), timestamp.
* **5. Expected Outputs:** Summary chips displayed on the calendar day; aggregated charts in statistics tab; correlation alerts in insights.
* **6. Important States & Edge Cases:**
  * *Zero symptoms logged:* Defaults to "No symptoms logged for this day" (clean empty state).
  * *Contradictory symptoms:* User logs both "Very energetic" and "Exhausted" (system preserves raw user input).
* **7. Pricing Status:** Free (logging basic symptoms); Premium (detailed historical symptom correlation analysis, e.g., "You experience bloating 3 days before your period 80% of the time").
* **8. Aroa Release Relevance:** **MVP (Core symptoms + custom notes)**; V2 (Custom user-defined symptom tags and full correlation graphs).
* **9. Evidence & Sources:** Flo App Store UI screenshots, Flo Help Center: "How to log symptoms".
* **10. Confidence Level:** Confirmed (100%).

---

### 5. Flo for Partners (Couples Sync)

* **1. Feature Name:** Partner Sharing / Companion Mode
* **2. Problem Solved:** Removes communication barriers and awkwardness between partners regarding menstrual cycles, PMS, sexual desire, fertility windows, and pregnancy stages.
* **3. How User Interacts:**
  * Primary user generates a pairing code and shares it via messaging app.
  * Partner downloads app, enters code, and gets a dedicated companion dashboard.
  * Partner receives automated alerts (e.g., "Her period is starting soon", "She might be experiencing PMS today").
* **4. Expected Inputs:** Pairing handshake token, primary user sharing permission flags (toggle cycle phase, toggle symptoms, toggle pregnancy).
* **5. Expected Outputs:** Read-only companion screen showing cycle day, tips on how to support the primary user, notifications of upcoming phases.
* **6. Important States & Edge Cases:**
  * *Revocation:* Primary user taps "Disconnect Partner"; partner loses all access immediately with zero cache retention.
  * *Asymmetric privacy:* Partner never sees sensitive medical notes, sexual activity details, or private community posts.
  * *Network disconnect:* Local cached cycle estimate shown with "Last updated X hours ago".
* **7. Pricing Status:** Flo for Partners requires a paid subscription or Flo for Partners pass in many jurisdictions.
* **8. Aroa Release Relevance:** **V3 (High-priority differentiator)**. In Aroa, this will be 100% free and implemented via Zero-Knowledge E2EE or direct local P2P sync.
* **9. Evidence & Sources:** [Flo for Partners Announcement & Support](https://flo.health/flo-for-partners).
* **10. Confidence Level:** Confirmed (100%).

---

### 6. Anonymous Mode & Cryptographic Privacy

* **1. Feature Name:** Anonymous Mode (Post-Roe Privacy Architecture)
* **2. Problem Solved:** Protects users from government subpoenas, law enforcement requests, or corporate data breaches associating reproductive data with real identities.
* **3. How User Interacts:** Enabled during onboarding or in Privacy Settings. User does not enter an email, name, or phone number.
* **4. Expected Inputs:** Client-generated cryptographic keypair.
* **5. Expected Outputs:** Unique local access key; account decoupling; network requests routed via Cloudflare OHTTP relay.
* **6. Important States & Edge Cases:**
  * *Device loss:* Without a cloud account, losing the phone means permanent data loss unless the user backed up their local private key.
  * *In-app purchases:* Linking a Google Play account risks deanonymization through Play Billing tokens.
* **7. Pricing Status:** Free (Flo made this available to all users post-2022).
* **8. Aroa Release Relevance:** **MVP (Native architecture)**. Aroa does not need an "Anonymous Mode" toggle because Aroa is **always anonymous and local-first by default**.
* **9. Evidence & Sources:** [Flo Anonymous Mode Whitepaper](https://flo.health/anonymous-mode), PR Newswire 2022.
* **10. Confidence Level:** Confirmed (100%).

---

### 7. Historical Analytics & Cycle Statistics

* **1. Feature Name:** Cycle History & Statistical Reports
* **2. Problem Solved:** Visualizes long-term reproductive health trends for the user and their OB-GYN; detects early signs of conditions like PCOS or thyroid dysfunction.
* **3. How User Interacts:** Accesses "Analytics" or "Cycles" tab; views horizontal bar charts of previous cycle lengths, period durations, and regularity graphs.
* **4. Expected Inputs:** Historical database of all logged cycles.
* **5. Expected Outputs:** Minimum, maximum, and average cycle length; period duration variation; PDF report export for doctors.
* **6. Important States & Edge Cases:**
  * *Fewer than 3 cycles logged:* Insufficient data state; prompts user to log at least 3 cycles for reliable statistical metrics.
  * *Outlier cycles (e.g., 90 days due to illness):* Option to exclude outlier cycle from calculations so it does not skew future predictions.
* **7. Pricing Status:** Basic list view is Free; detailed graphical trends, pattern detection, and Doctor PDF Export are paywalled behind Premium.
* **8. Aroa Release Relevance:** **MVP (Historical list + basic averages)**; V2 (Full interactive graphs + open-format PDF/CSV export free of charge).
* **9. Evidence & Sources:** Flo Cycle History documentation, Flo App Store screenshots.
* **10. Confidence Level:** Confirmed (100%).

---

### 8. Notifications & Reminders Engine

* **1. Feature Name:** Contextual Reminders & Phase Notifications
* **2. Problem Solved:** Prevents surprises (forgetting a tampon/pad); reminds users to take daily contraceptive pills, log symptoms, or record morning temperature.
* **3. How User Interacts:** Settings > Reminders: User toggles notification types, sets preferred reminder time (e.g., 09:00 AM), and customizes notification text.
* **4. Expected Inputs:** Target reminder time, notification category (Period start, Fertile window, Oral contraceptive, Log symptoms), discreet mode toggle.
* **5. Expected Outputs:** Timely Android system push notifications.
* **6. Important States & Edge Cases:**
  * *Discreet / Privacy Notification:* Replaces sensitive text (e.g., "Your period starts tomorrow") with discreet text (e.g., "Aroa reminder" or custom user emoji) to protect privacy on lock screens.
  * *Do Not Disturb / Sleep mode:* Respects Android notification channels and priorities.
* **7. Pricing Status:** Free.
* **8. Aroa Release Relevance:** **MVP (Discreet notifications + Android 13+ permission compliance)**.
* **9. Evidence & Sources:** Flo Notifications settings documentation.
* **10. Confidence Level:** Confirmed (100%).

---

## Strategic Aroa Upgrade Opportunities (Beyond Flo)

1. **Free PDF & Medical Data Export:** Flo gates doctor reports behind a $50/year subscription. Aroa will offer comprehensive, privacy-preserving PDF and CSV export for healthcare appointments completely free.
2. **True Local-First Data Ownership:** Aroa stores everything in an encrypted SQLite database on the device (`SQLCipher`). Zero external servers needed to track a cycle.
3. **Open-Source Scientific Calculation Engine:** No black-box ML claims. Transparent Bayesian cycle analysis where users can see exactly why a date was predicted and tune the algorithm parameters (e.g., adjust luteal phase from 10 to 16 days).
4. **Zero-Knowledge P2P Partner Sharing:** Direct device-to-device synchronization using encrypted QR code pairing and lightweight encrypted relays. No account creation required.
5. **No Bloat, No Ads, No Upsells:** A hyper-focused, respectful user interface built entirely with modern Jetpack Compose.

