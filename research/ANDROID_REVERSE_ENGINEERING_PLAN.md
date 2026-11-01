# Android Reverse Engineering & Technical Investigation Plan

> **Subject:** Reference Application Investigation (`org.iggymedia.periodtracker`)  
> **Toolchain Targets:** REA (Reverse Engineer Anything), JADX, ADB, Android Studio  
> **Investigation Status:** Preparatory Plan & Protocol (No APK inspected yet; waiting for user extraction)  
> **Ethical Boundary:** Legitimate clean-room analysis for architectural and protocol understanding; no proprietary asset copying or security control bypass.

---

## 1. Verified Reference Application Identity

* **Official Package Name:** `org.iggymedia.periodtracker`
* **Google Play Store URL:** `https://play.google.com/store/apps/details?id=org.iggymedia.periodtracker`
* **Developer:** Flo Health Inc.
* **Distribution Format:** Modern Google Play Android App Bundle (AAB). When delivered to client devices, it is delivered as **Split APKs** (base APK + config APKs for screen density, CPU architecture `arm64-v8a`, and language locales).

---

## 2. Authorized & Safe APK Acquisition Protocol

To conduct legitimate static analysis without risking malware from unofficial third-party APK mirror sites, the verified approach is direct extraction from a genuine installation on your personal Android device or emulator.

### 2.1 Extraction via ADB from an Android Device

Follow these step-by-step terminal instructions once you have an Android device connected with USB Debugging enabled:

#### Step 1: Connect your device & verify ADB visibility
```bash
# Verify the device is recognized
adb devices

# Expected output:
# List of devices attached
# 1234567890ABCDEF    device
```

#### Step 2: Locate the Flo package paths
```bash
adb shell pm path org.iggymedia.periodtracker
```

*Expected Terminal Output for Split APKs:*
```text
package:/data/app/~~randomBase64Hash==/org.iggymedia.periodtracker-randomSubHash==/base.apk
package:/data/app/~~randomBase64Hash==/org.iggymedia.periodtracker-randomSubHash==/split_config.arm64_v8a.apk
package:/data/app/~~randomBase64Hash==/org.iggymedia.periodtracker-randomSubHash==/split_config.en.apk
package:/data/app/~~randomBase64Hash==/org.iggymedia.periodtracker-randomSubHash==/split_config.xxhdpi.apk
```

#### Step 3: Pull the APK files to your Mac
Create an extraction directory and pull all split parts:
```bash
mkdir -p /Users/adeshkishordeshmukh/Documents/Adesh_project/Aroa/scratch/flo_extracted
cd /Users/adeshkishordeshmukh/Documents/Adesh_project/Aroa/scratch/flo_extracted

# Pull each split package returned by the previous command:
adb pull /data/app/~~.../base.apk base.apk
adb pull /data/app/~~.../split_config.arm64_v8a.apk split_config.arm64_v8a.apk
adb pull /data/app/~~.../split_config.en.apk split_config.en.apk
adb pull /data/app/~~.../split_config.xxhdpi.apk split_config.xxhdpi.apk
```

#### Step 4: Alternative Single-File Archive (APKS)
If using an Android device utility such as *Split APKs Installer (SAI)* or *InviZible*, export the package as a `.apks` or `.zip` bundle and place it in `scratch/flo_extracted/`.

---

## 3. Analysis Pipeline & REA Integration Checklist

Once the APK files are placed in `scratch/flo_extracted/`, the following automated and static analysis pipeline will be executed:

### Phase 1: Toolchain Preparation
1. **JADX CLI:** Installed via Homebrew (`brew install jadx`) or through the REA toolchain.
2. **REA Agents Setup:** Run `npx rea-agents setup` and verify with `npx rea-agents doctor`.
3. **Decompilation Command:**
   ```bash
   jadx -d /Users/adeshkishordeshmukh/Documents/Adesh_project/Aroa/scratch/flo_decompiled \
        --show-bad-code \
        /Users/adeshkishordeshmukh/Documents/Adesh_project/Aroa/scratch/flo_extracted/base.apk
   ```

### Phase 2: Systematic Static Code Investigation

| Area | Specific Target Files / Patterns | Research Goal for Aroa |
|---|---|---|
| **Manifest & Permissions** | `AndroidManifest.xml` | Identify declared permissions (`POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`, network permissions, health sensors). |
| **Component Hierarchy** | `<activity>`, `<service>`, `<receiver>` | Map single-activity vs multi-activity architecture, deep linking patterns, and background workers. |
| **Dependencies & Libraries** | `META-INF/` & Gradle package references | Identify Jetpack components, Room vs Realm/SQLCipher, Coroutines, Compose adoption vs XML layouts, networking (Retrofit/Ktor), analytics frameworks. |
| **Storage & Database** | Room schemas, SQLite helper classes, SharedPreferences / DataStore | Inspect table entities, indexing schemes, encrypted database usage, and caching strategies. |
| **Cycle & Calendar Logic** | Math/calendar calculation utility classes | Check algorithmic patterns (e.g., standard deviations, moving averages, handling leap years and missing logs). |
| **Partner Sync Protocol** | Network models, WebSocket/MQTT, or REST API contracts | Understand handshake flow, token exchange, and payload boundaries for companion sharing. |
| **Background Processing** | `WorkManager` workers, AlarmManager intents | Study reminder scheduling, late period triggers, and battery-friendly alarms. |

---

## 4. Environment Gaps & Prerequisites Summary

| Item | Status | Action Needed From User |
|---|---|---|
| **Android Device / Emulator** | Pending | Connect physical phone via USB or create Android Virtual Device (AVD) in Android Studio. |
| **ADB Executable** | Not installed | Install Android Platform Tools (`brew install android-platform-tools` or install Android Studio). |
| **JADX Decompiler** | Not installed | Run `brew install jadx` in terminal. |
| **REA Environment** | Not installed | Run `npx rea-agents setup` in terminal. |
| **Target APK Files** | Pending | Pull APKs from connected device using ADB instructions in Section 2. |

---

## 5. Clean-Room Architectural Boundaries

To protect the legal integrity of Project Aroa:
1. **Zero Asset Reproduction:** No SVG drawables, raster images, audio clips, proprietary string keys, or UI styling from Flo will be copied into Aroa.
2. **Zero Code Duplication:** No decompiled Java/Kotlin methods from `org.iggymedia.periodtracker` will be pasted into Aroa's codebase.
3. **Synthesis Over Replication:** The investigation is strictly used to identify functional requirements, edge-case pitfalls (e.g., how the app handles month-end date overflows or missed logs), and architectural patterns, which will then be designed and implemented from scratch in idiomatic Kotlin and Jetpack Compose.

