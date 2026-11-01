# Aroa — Privacy & Security Design

> **Design Standard:** Privacy-by-default, not privacy-by-choice.  
> **Architecture Principle:** What you don't collect, you can't leak.  
> **Reference Failure:** Flo Health's 2021 FTC consent order for sharing reproductive data with Facebook, Google, AppsFlyer, and Flurry — a direct motivator for Aroa's design.

---

## 1. Threat Model

### Who Are We Protecting Users From?

| Threat Actor | Attack Vector | Data at Risk | Aroa's Defence |
|---|---|---|---|
| **Abusive partner with device access** | Physical access to unlocked phone | All cycle + symptom data | App lock (biometric/PIN), FLAG_SECURE |
| **Law enforcement subpoena** | Legal order to app developer | Period dates, pregnancy status, fertility info | No servers = nothing to subpoena |
| **Corporate data brokers** | API calls, SDK telemetry, analytics | Device IDs + health events | Zero telemetry SDKs, no INTERNET permission in MVP |
| **Data breach at cloud provider** | Server compromise | All user data | No data ever transmitted to any server |
| **Lost or stolen device** | Unauthorized device access | On-device encrypted DB | Biometric app lock + AES-256 SQLCipher encryption |
| **Network surveillance (ISP, government)** | Traffic interception | Metadata / payload | No network traffic in MVP |
| **Malicious app on same device** | Android inter-app data sharing | Database file | App-internal storage, no content providers exposed |
| **Screen capture / recent apps preview** | OS screenshot or recent apps thumbnail | UI content | FLAG_SECURE on all sensitive windows |

### Explicitly Out of Scope (Accepted Risk)
- Physical access by government with device unlocked and no app lock set (user's responsibility to enable lock)
- Full-disk decryption by a nation-state actor with hardware-level access (beyond consumer app scope)
- Rooted device with root-level SQLite extraction (documented limitation, not fixable at app level)

---

## 2. Local-First Data Architecture

**Principle:** Aroa stores 100% of user data on the user's device. No cloud sync. No accounts. No remote storage. No exceptions in V1.

```
User's Device (encrypted on-device storage)
┌─────────────────────────────────┐
│  aroa.db (SQLCipher AES-256)    │ ← All period, symptom, cycle data
│  user_preferences (DataStore)   │ ← UI preferences, reminder config
│  Android Keystore               │ ← Encryption keys (hardware-backed)
└─────────────────────────────────┘
         │
         │  NO network calls in MVP
         │
       [void]  ← No server exists to receive data
```

**Comparison to Flo:**

| Aspect | Flo | Aroa |
|---|---|---|
| Data location | Flo's cloud servers (US/EU) | User's device only |
| Account required | Yes (email or Google) | Never |
| Server subpoena possible | Yes (demonstrated in FTC case) | No — no server to subpoena |
| Data sharing | Historically to FB, Google, analytics | Zero — no SDKs, no network calls |
| Anonymous Mode | Opt-in (added after scandal) | Always on by design |

---

## 3. Encryption at Rest

### SQLCipher + Android Keystore

All user health data is stored in a SQLCipher-encrypted Room database.

```kotlin
// DatabaseKeyProvider.kt
class DatabaseKeyProvider @Inject constructor(@ApplicationContext private val context: Context) {

    private val keystore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private val masterKeyAlias = "aroa_db_master_key"

    fun getOrCreateKey(): ByteArray {
        // 1. Get or create an AES key in Android Keystore
        if (!keystore.containsAlias(masterKeyAlias)) {
            val keyGenSpec = KeyGenParameterSpec.Builder(
                masterKeyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(false)  // Unlocked on app open, not per-operation
                .build()
            KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
                .apply { init(keyGenSpec) }
                .generateKey()
        }

        // 2. Use Keystore key to encrypt/decrypt a SQLCipher passphrase
        // The passphrase is derived from the Keystore key and stored in
        // EncryptedSharedPreferences (wrapped by Keystore).
        return retrieveOrGenerateSqlCipherPassphrase()
    }
}

// AroaDatabase.kt — Using SupportFactory for SQLCipher
@Provides @Singleton
fun provideDatabase(
    @ApplicationContext context: Context,
    keyProvider: DatabaseKeyProvider
): AroaDatabase {
    val passphrase = keyProvider.getOrCreateKey()
    val factory = SupportFactory(passphrase)
    return Room.databaseBuilder(context, AroaDatabase::class.java, "aroa.db")
        .openHelperFactory(factory)
        .fallbackToDestructiveMigrationOnDowngrade()
        .build()
}
```

**Encryption guarantee:** The database file at `/data/data/com.aroa.app/databases/aroa.db` is AES-256-CBC/GCM encrypted. It is unreadable without the correct passphrase, which is protected by the Android Keystore hardware-security module.

**Hardware backing:** On devices with a Trusted Execution Environment (TEE) or StrongBox (Pixel 3+, Samsung flagship), keys are hardware-bound and cannot be extracted from the device even with root access.

---

## 4. App Lock & Authentication

### Implementation

```kotlin
// AppLockManager.kt
class AppLockManager @Inject constructor(
    private val preferences: UserPreferencesDataStore
) {
    private var lastForegroundTime: Long = 0

    fun onAppForegrounded(): Boolean {
        val timeout = preferences.lockTimeoutSeconds  // 0 = always, 30, 60, 300
        if (timeout == 0) return true  // Always lock
        return System.currentTimeMillis() - lastForegroundTime > timeout * 1000L
    }

    fun onAppBackgrounded() { lastForegroundTime = System.currentTimeMillis() }
}

// BiometricLockScreen.kt
fun showBiometricPrompt(activity: FragmentActivity, onSuccess: () -> Unit, onFailure: () -> Unit) {
    val biometricPrompt = BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = onFailure()
        override fun onAuthenticationFailed() { /* Allow retry */ }
    })
    val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle("Aroa")
        .setSubtitle("Verify to access your health data")
        .setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
        .build()
    biometricPrompt.authenticate(promptInfo)
}
```

### Lock Screen Requirements
- Lock screen composable must show ZERO cycle data (not even phase or cycle day)
- `FLAG_SECURE` applied to the Activity before lock screen appears (prevents screenshot, hides from recent apps)
- After 3 failed PIN attempts: 30-second lockout, then 60-second, then 5-minute (Progressive lockout)

---

## 5. Android Auto-Backup Exclusion

Auto-backup to Google Drive must be **disabled** for the database file.

```xml
<!-- AndroidManifest.xml -->
<application
    android:allowBackup="false"
    android:fullBackupContent="false"
    android:dataExtractionRules="@xml/data_extraction_rules"
    ... >
```

```xml
<!-- res/xml/data_extraction_rules.xml -->
<?xml version="1.0" encoding="utf-8"?>
<data-extraction-rules>
    <cloud-backup>
        <exclude domain="database" path="aroa.db"/>
        <exclude domain="database" path="aroa.db-shm"/>
        <exclude domain="database" path="aroa.db-wal"/>
        <exclude domain="sharedpref" path="."/>
    </cloud-backup>
    <device-transfer>
        <exclude domain="database" path="aroa.db"/>
    </device-transfer>
</data-extraction-rules>
```

> [!CAUTION]
> If `allowBackup` were `true`, Google Drive backups would upload the unencrypted (at the OS level, Android decrypts the SQLCipher DB for backup) database to Google's servers, defeating privacy entirely.

---

## 6. Encrypted Backup & Restore

When users want to migrate to a new phone, they can create a manual encrypted backup.

### Backup Encryption Scheme

```kotlin
// BackupEncryption.kt
object BackupEncryption {
    private const val PBKDF2_ITERATIONS = 100_000
    private const val SALT_BYTES = 32
    private const val KEY_BITS = 256

    fun encryptBackup(plaintext: ByteArray, userPassphrase: CharArray): ByteArray {
        val salt = SecureRandom().generateSeed(SALT_BYTES)
        val spec = PBEKeySpec(userPassphrase, salt, PBKDF2_ITERATIONS, KEY_BITS)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec).encoded

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GvmParameterSpec(iv, 128))
        val ciphertext = cipher.doFinal(plaintext)

        // Output: [MAGIC_BYTES(4)] + [SALT(32)] + [IV(12)] + [CIPHERTEXT]
        return byteArrayOf(*MAGIC, *salt, *iv, *ciphertext)
    }
}
```

- User provides a passphrase (never stored anywhere)
- Backup file contains: encrypted data + salt + IV (no key, no passphrase)
- Passphrase required at import time to decrypt
- Backup file is shared via Android Sharesheet to user-chosen destination (Files, email, USB)
- Cache file deleted immediately after sharing

---

## 7. Data Export

All exports are user-initiated and user-controlled. No automatic cloud export.

### Export Formats

| Format | Use Case | Contains |
|---|---|---|
| **CSV** | Doctor appointments, spreadsheet analysis | Cycle dates, period days, symptoms (anonymized — no name/email) |
| **JSON** | Technical backup, data portability | Full app data in structured format |
| **Encrypted Backup** | Device migration | Full encrypted DB dump |
| **PDF** (V2) | Doctor summary report | Formatted cycle history, symptom frequency, cycle statistics |

**Export flow:**
1. User taps "Export Data" in Privacy Settings
2. Warning dialog: "This file will contain your health data. Keep it secure."
3. Export job runs: data serialized to selected format in app cache dir
4. Android Sharesheet opens (user controls destination)
5. Cache file deleted after 30 seconds regardless of completion

---

## 8. Data Deletion

### Complete Data Deletion

```kotlin
// DeleteAllDataUseCase.kt
class DeleteAllDataUseCase @Inject constructor(
    private val database: AroaDatabase,
    private val preferences: UserPreferencesDataStore,
    private val context: Context
) {
    suspend operator fun invoke() {
        // 1. Clear all Room tables
        database.clearAllTables()
        // 2. Delete the database file itself
        context.deleteDatabase("aroa.db")
        // 3. Clear all DataStore preferences
        preferences.clear()
        // 4. Delete all cached/temp files
        context.cacheDir.deleteRecursively()
        // 5. Cancel all WorkManager jobs
        WorkManager.getInstance(context).cancelAllWork()
        // 6. Cancel all notifications
        NotificationManagerCompat.from(context).cancelAll()
        // 7. Mark onboarding as not completed → fresh start on relaunch
    }
}
```

**UI confirmation flow:**
- Step 1: Destructive action warning dialog: "This will permanently delete all your health data. This cannot be undone."
- Step 2: User must type "DELETE" to confirm (prevents accidental taps)
- Step 3: Action executed, app navigates to onboarding

---

## 9. Network & Telemetry Policy

**MVP: No network calls. Full stop.**

```xml
<!-- AndroidManifest.xml — MVP -->
<!-- INTERNET permission intentionally NOT declared -->
<!-- This is verifiable by any user who inspects the manifest or source code -->
```

**No SDKs allowed in MVP:**
- ❌ Firebase Analytics
- ❌ Firebase Crashlytics
- ❌ Google Analytics
- ❌ Adjust / AppsFlyer / Branch
- ❌ Sentry
- ❌ Amplitude / Mixpanel
- ❌ Facebook SDK
- ❌ Any advertising SDK

**Crash reporting & Diagnostics approach:**
- **Zero automatic crash reporting or analytics:** No data leaves the device unprompted under any circumstances.
- **Optional User-Initiated Local Diagnostic Log Export:** A dedicated settings option (*Settings > Privacy > Export Diagnostic Log*) generates a sanitized, plain-text diagnostic log containing:
  - App version and build variant (`foss` vs `play`)
  - OS version and device architecture
  - SQLite/Room schema version
  - Internal non-sensitive state transitions (e.g. `WORKER_SCHEDULED`, `DB_MIGRATION_SUCCESS`)
- **Strict Data Redaction Rules:** Diagnostic logs must **never** contain:
  - Any menstrual dates, cycle day counts, or period flow ratings
  - Any symptom names, categories, or biometric readings
  - Any personal notes, device identifiers, or IP addresses
- The user can review the plain text log directly before choosing whether to manually attach it to a GitHub issue.

---

## 10. Application Logging Policy

```kotlin
// Enforced via ProGuard/R8 rules in release builds:
// -assumenosideeffects class android.util.Log { *; }
// This removes ALL Log.* calls from release APK

// In debug builds, these rules must NEVER be violated:
// ✅ Log.d("Dashboard", "Screen rendered")         — OK (no data)
// ✅ Log.d("DB", "Cycle record created")            — OK (no data)
// ❌ Log.d("DB", "Period logged for: $date")         — FORBIDDEN
// ❌ Log.d("Symptoms", "User logged: $symptoms")     — FORBIDDEN
// ❌ Log.d("Prediction", "Next period: $predictedDate") — FORBIDDEN
```

**Rule:** Zero health data (dates, symptoms, cycle info, fertility status) may appear in Logcat at any log level in any build variant.

---

## 11. Notification Privacy & Payload Safeguards

### Discreet Mode (Default ON)

```kotlin
fun buildNotification(type: ReminderType, isDiscreet: Boolean, data: Any?): Notification {
    return NotificationCompat.Builder(context, type.channelId)
        .setSmallIcon(R.drawable.ic_aroa_notification)
        .setContentTitle(if (isDiscreet) "Aroa" else type.defaultTitle(data))
        .setContentText(if (isDiscreet) "You have a reminder" else type.defaultBody(data))
        .setVisibility(
            if (isDiscreet) NotificationCompat.VISIBILITY_SECRET
            else NotificationCompat.VISIBILITY_PRIVATE
        )
        .setAutoCancel(true)
        .build()
}
```

### Critical Notification Privacy Rule (Anti-Ntfy / Payload Leakage)
> [!CAUTION]
> **Never transmit sensitive health information through ordinary push notification payloads.**
> Third-party push relays (such as ntfy, unified push, or Firebase Cloud Messaging) pass notification bodies through third-party servers. Aroa strictly forbids including cycle dates, symptom descriptions, pregnancy status, or phase names in any push notification payload. Push channels are strictly reserved for non-sensitive wakeup pings or local-only triggers.

---

## 12. Partner Sharing Security (V3 — Self-Hosted Relay)

Partner sharing is designed as a **self-hosted relay architecture in V3** (e.g. a lightweight Docker container or local P2P sync), ensuring users never rely on untrusted commercial intermediaries.

### Cryptographic Protocol

```
Step 1: Pairing Initiation
─────────────────────────
Primary User (App A):
  1. Generate ephemeral X25519 keypair: (pub_A, priv_A)
  2. Generate random rendezvous_token (32 bytes)
  3. Encode QR = JSON{pub_A_hex, rendezvous_token, relay_url}
  4. Display QR code

Partner (App B):
  1. Scan QR → extract pub_A, rendezvous_token, relay_url
  2. Generate own X25519 keypair: (pub_B, priv_B)
  3. Compute shared_secret = DH(priv_B, pub_A)
  4. Send pub_B + rendezvous_token to Self-Hosted Relay (encrypted with pub_A)

App A:
  5. Receives pub_B from rendezvous via token
  6. Computes shared_secret = DH(priv_A, pub_B)
  7. shared_secret is now identical on both devices without ever being transmitted

Step 2: Data Sync
─────────────────
Every sync payload:
  - encrypted = AES-256-GCM(plaintext=permitted_data, key=shared_secret, nonce=random_96bit)
  - Transmitted: {encrypted_blob, nonce}
  - Rendezvous/relay server sees ONLY the encrypted blob — never the key, never plaintext

Step 3: Revocation
──────────────────
Primary user taps "Disconnect Partner":
  - Delete PartnerConnection from local DB
  - Delete all SharingPermission records
  - Shared secret erased from memory and Keystore
  - Send revocation signal (encrypted) to relay
  - On partner device: Receives revocation signal, deletes all cached data
  - If partner device offline: On next connection attempt, relay returns 403 REVOKED
```

### What the Partner Can & Cannot See

| Data | Partner Can See | Conditions |
|---|---|---|
| Current cycle day | ✅ Only if explicitly permitted | Default: OFF |
| Cycle phase | ✅ Only if explicitly permitted | Default: OFF |
| Period countdown | ✅ Only if explicitly permitted | Default: ON |
| Fertile window | ✅ Only if explicitly permitted | Default: OFF |
| Individual symptoms | ❌ Never | Not shareable |
| Personal notes | ❌ Never | Not shareable |
| Sexual activity logs | ❌ Never | Not shareable |
| Pregnancy status | ✅ Only if explicitly permitted | Default: OFF |
| Historical cycles | ❌ Never | Not shareable |
| Raw period dates | ❌ Never | Not shareable |

---

## 13. Privacy Risk Assessment Matrix

| Risk | Likelihood | Impact | Mitigation | Status |
|---|---|---|---|---|
| Device stolen, no app lock | High | Critical | App lock enabled by default in setup | Mitigated |
| Android system backup leaks DB | Medium | Critical | Auto-backup disabled in manifest | Mitigated |
| Screenshots captured in recent apps | Medium | High | FLAG_SECURE on all windows | Mitigated |
| Debug log contains cycle data | Medium | Medium | Strict logging policy + ProGuard removal | Mitigated |
| Malicious app reads DB file | Low | Critical | App-internal storage (Linux DAC) + SQLCipher | Mitigated |
| SQLCipher passphrase extracted from memory | Low | Critical | Keystore-backed key, passphrase zeroed after use | Partially mitigated |
| Partner oversteps sharing permissions | Low | High | Server-enforced payload filtering (V3) | Planned |
| Revocation not received by partner | Low | High | Grace-period timeout + local cache expiry | Planned (V3) |
| Export file left in insecure location | Medium | High | Cache auto-delete after 30s, user warned | Mitigated |
| Notification reveals sensitive data on lock screen | High | High | Discreet mode on by default | Mitigated |

---

## 14. Compliance Notes

**GDPR:**
- Aroa collects no personal data on any server. There is no "data controller" to comply with.
- Local-first architecture is inherently GDPR-compatible. No cross-border data transfers.
- Right to erasure: Fully implemented via "Delete All Data."
- Data portability: Fully implemented via CSV/JSON export.
- No consent banners required (no cookies, no tracking, no advertising).

**HIPAA (US):**
- Aroa is not a covered entity and does not act as a Business Associate.
- No PHI is transmitted or stored on any infrastructure Aroa controls.
- Users are responsible for the security of their own device.

**Important disclaimer for documentation:**
> Aroa is not a medical device and is not certified under any medical device regulation (FDA, EU MDR). Its privacy design reflects best engineering practices, not regulatory compliance claims.

