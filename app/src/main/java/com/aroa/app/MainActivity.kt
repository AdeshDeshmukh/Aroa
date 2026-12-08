package com.aroa.app

import android.animation.ValueAnimator
import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.withResumed
import com.aroa.app.data.local.datastore.AppLockPreference
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.data.local.db.AroaDatabase
import com.aroa.app.data.local.db.DatabaseUnavailableException
import com.aroa.app.data.security.AppLockSession
import com.aroa.app.data.security.AppLockViewModel
import com.aroa.app.data.security.BiometricAuthManager
import com.aroa.app.domain.usecase.onboarding.IsOnboardingCompletedUseCase
import com.aroa.app.domain.usecase.dashboard.GetDashboardDataUseCase
import com.aroa.app.domain.usecase.settings.DeleteAllDataUseCase
import com.aroa.app.notification.ReminderScheduler
import com.aroa.app.notification.reminderPrivacyMutex
import com.aroa.app.notification.resumeAfterDatabaseRecovery
import com.aroa.app.ui.common.DatabaseRecoveryGate
import com.aroa.app.ui.navigation.AroaDestination
import com.aroa.app.ui.navigation.AroaNavHost
import com.aroa.app.ui.security.AppLockScreen
import com.aroa.app.ui.settings.LocalBackupFileAccess
import com.aroa.app.ui.splash.AURORA_EXIT_DURATION_MS
import com.aroa.app.ui.splash.AroaLaunchTransition
import com.aroa.app.ui.splash.AroaLaunchSurface
import com.aroa.app.ui.theme.AroaTheme
import com.aroa.app.widget.AroaWidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

class MainActivity : FragmentActivity() {

    private val isOnboardingCompletedUseCase: IsOnboardingCompletedUseCase by inject()
    private val userPreferencesDataStore: UserPreferencesDataStore by inject()
    private val biometricAuthManager: BiometricAuthManager by inject()
    private val database: AroaDatabase by inject()
    private val deleteAllDataUseCase: DeleteAllDataUseCase by inject()
    private val reminderScheduler: ReminderScheduler by inject()
    private val dashboardData: GetDashboardDataUseCase by inject()
    private val appLockViewModel: AppLockViewModel by viewModels()

    private var lockSession: AppLockSession
        get() = appLockViewModel.session
        set(value) { appLockViewModel.session = value }

    private var lockErrorMessage by mutableStateOf<String?>(null)
    private var activityResumed by mutableStateOf(false)
    private var relockVersion by mutableIntStateOf(0)
    private var biometricPrompt: BiometricPrompt? = null
    private val legacyUnlockLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val success = result.resultCode == Activity.RESULT_OK
        finishAuthentication(success, if (success) null else getString(R.string.app_lock_failed))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (biometricAuthManager.usesLegacyDeviceCredential()) {
            if (savedInstanceState?.getBoolean(LEGACY_UNLOCK_PENDING) == true) {
                lockSession = lockSession.copy(authenticating = true)
            }
        } else {
            // AndroidX rebinds the callback for an already visible prompt on recreation.
            biometricPrompt = createBiometricPrompt()
        }

        // Privacy Guard: Prevent screenshots and protect sensitive cycle data
        // from appearing in the Android recent apps switcher thumbnail.
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        enableEdgeToEdge()

        val playLaunch = savedInstanceState == null && ValueAnimator.areAnimatorsEnabled()
        var bypassLaunch = false
        var systemSplashExiting by mutableStateOf(false)
        var finishSystemSplash: (() -> Unit)? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && playLaunch &&
            intent?.getBooleanExtra(AroaWidgetUpdater.EXTRA_OPEN_PERIOD_LOG, false) != true
        ) {
            // Fade the mark Android is already showing. Its size and position never change,
            // and the splash background stays opaque until the destination takes over.
            splashScreen.setOnExitAnimationListener { splash ->
                val icon = splash.iconView
                if (icon == null || bypassLaunch || !ValueAnimator.areAnimatorsEnabled()) {
                    splash.remove()
                } else {
                    systemSplashExiting = true
                    splash.isClickable = true
                    val finish = {
                        finishSystemSplash = null
                        splash.remove()
                        systemSplashExiting = false
                    }
                    finishSystemSplash = {
                        icon.animate().cancel()
                        finish()
                    }
                    icon.animate()
                        .alpha(0f)
                        .setDuration(AURORA_EXIT_DURATION_MS.toLong())
                        .withEndAction { finish() }
                        .start()
                }
            }
        }
        setContent {
            val navigationState = rememberSaveableStateHolder()
            val preferences by userPreferencesDataStore.userPreferences.collectAsState(initial = null)
            val lockPreference by userPreferencesDataStore.appLockPreference.collectAsState(initial = null)
            val isSystemDark = isSystemInDarkTheme()
            val isDark = when (preferences?.themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                "AMOLED" -> true
                else -> isSystemDark
            }
            val isAmoled = preferences?.themeMode == "AMOLED"

            AroaTheme(
                darkTheme = isDark,
                isAmoled = isAmoled
            ) {
                val isOnboardingCompleted by isOnboardingCompletedUseCase().collectAsState(initial = null)
                val resetPending = preferences?.dataResetPending == true

                LaunchedEffect(isOnboardingCompleted, resetPending) {
                    if (isOnboardingCompleted == false || resetPending) {
                        navigationState.removeState("authenticated_home_navigation")
                    }
                }

                val useBiometric = when (lockPreference) {
                    AppLockPreference.ENABLED -> true
                    AppLockPreference.DISABLED -> false
                    AppLockPreference.UNAVAILABLE, null -> null
                }

                LaunchedEffect(lockPreference, relockVersion, preferences?.dataResetPending) {
                    if (preferences == null || resetPending) return@LaunchedEffect
                    if (useBiometric == false || lockPreference == AppLockPreference.UNAVAILABLE) {
                        lockSession = lockSession.reset()
                        lockErrorMessage = null
                    } else if (useBiometric == true && !lockSession.authenticated) {
                        lifecycle.withResumed { requestBiometricUnlock() }
                    }
                }

                val openPeriodLog = intent?.getBooleanExtra(AroaWidgetUpdater.EXTRA_OPEN_PERIOD_LOG, false) ?: false
                val shouldBypassLaunch = resetPending || openPeriodLog ||
                    lockPreference == AppLockPreference.UNAVAILABLE ||
                    (useBiometric == true && !lockSession.canShowApp(true))
                SideEffect {
                    bypassLaunch = shouldBypassLaunch
                    if (shouldBypassLaunch) finishSystemSplash?.invoke()
                }
                AroaLaunchTransition(
                    playOnEntry = playLaunch && Build.VERSION.SDK_INT < Build.VERSION_CODES.S,
                    bypass = shouldBypassLaunch,
                    coveredBySystemSplash = systemSplashExiting
                ) {
                    if (resetPending) {
                        DatabaseRecoveryGate(
                            openDatabase = { deleteAllDataUseCase.resumeIfPending() },
                            failureTitle = R.string.data_reset_failed,
                            failureMessage = R.string.data_reset_retry_message,
                            progressMessage = R.string.data_reset_progress
                        ) {
                            AroaLaunchSurface()
                        }
                    } else if (lockPreference == AppLockPreference.UNAVAILABLE) {
                        AppLockScreen(
                            onUnlockClick = {},
                            errorMessage = getString(R.string.app_lock_preferences_unavailable),
                            unlockEnabled = false
                        )
                    } else if (useBiometric == null) {
                        AroaLaunchSurface()
                    } else if (!lockSession.canShowApp(useBiometric)) {
                        AppLockScreen(
                            onUnlockClick = { requestBiometricUnlock() },
                            errorMessage = lockErrorMessage
                        )
                    } else {
                        val navigationKey = if (isOnboardingCompleted == true) {
                            "authenticated_home_navigation"
                        } else "authenticated_setup_navigation"
                        navigationState.SaveableStateProvider(navigationKey) {
                            CompositionLocalProvider(LocalBackupFileAccess provides activityResumed) {
                                DatabaseRecoveryGate(openDatabase = { openLocalData() }) {
                                    if (isOnboardingCompleted == true) {
                                        LaunchedEffect(Unit) { observeForecastReminders() }
                                    }
                                    when (isOnboardingCompleted) {
                                        null -> AroaLaunchSurface()
                                        false -> AroaNavHost(startDestination = AroaDestination.Onboarding.route)
                                        true -> AroaNavHost(
                                            startDestination = AroaDestination.Dashboard.route,
                                            initialOpenPeriodLog = openPeriodLog
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun openLocalData() {
        try {
            database.openHelper.writableDatabase
        } catch (error: DatabaseUnavailableException) {
            userPreferencesDataStore.recordReminderRecovery()
            throw error
        }
        deleteAllDataUseCase.resumeIfPending()
        userPreferencesDataStore.initializePillPackIfNeeded()
        try {
            reminderScheduler.resumeAfterDatabaseRecovery(userPreferencesDataStore)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            // A pending schedule repair will be retried on the next open.
        }
    }

    private suspend fun observeForecastReminders() = withContext(Dispatchers.IO) {
        try {
            dashboardData().map { it.periodPrediction to it.showFertility }.distinctUntilChanged().collect {
                reminderPrivacyMutex.withLock {
                    if (userPreferencesDataStore.canReadTrackingData()) reminderScheduler.refreshCyclePredictions()
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            userPreferencesDataStore.recordReminderRecovery()
        }
    }

    override fun onStop() {
        super.onStop()
        appLockViewModel.lastBackgroundTimestamp = lockSession.backgroundTimestamp(SystemClock.elapsedRealtime())
        com.aroa.app.widget.AroaWidgetUpdater.updateAllWidgets(this)
    }

    override fun onResume() {
        super.onResume()
        val backgroundSince = appLockViewModel.lastBackgroundTimestamp
        appLockViewModel.lastBackgroundTimestamp = null
        // A device credential prompt can take Aroa to the background.
        if (backgroundSince != null && lockSession.shouldRelock(backgroundSince, SystemClock.elapsedRealtime())) {
            lockSession = lockSession.reset()
            lockErrorMessage = null
            relockVersion++
        }
        activityResumed = true
    }

    override fun onPause() {
        activityResumed = false
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(
            LEGACY_UNLOCK_PENDING,
            biometricAuthManager.usesLegacyDeviceCredential() && lockSession.authenticating
        )
    }

    private fun requestBiometricUnlock() {
        if (lockSession.authenticating || lockSession.authenticated) return
        if (supportFragmentManager.isStateSaved || !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
        if (!biometricAuthManager.canAuthenticate()) {
            lockErrorMessage = biometricAuthManager.unavailableMessage()
            return
        }

        lockErrorMessage = null
        lockSession = lockSession.copy(authenticating = true)
        try {
            if (biometricAuthManager.usesLegacyDeviceCredential()) {
                val request = biometricAuthManager.createLegacyUnlockIntent()
                if (request == null) {
                    finishAuthentication(false, biometricAuthManager.unavailableMessage())
                } else {
                    legacyUnlockLauncher.launch(request)
                }
            } else {
                val prompt = biometricPrompt ?: createBiometricPrompt()?.also { biometricPrompt = it }
                if (prompt == null) {
                    finishAuthentication(false, biometricAuthManager.unavailableMessage())
                } else {
                    biometricAuthManager.authenticate(prompt)
                }
            }
        } catch (_: Exception) {
            finishAuthentication(false, biometricAuthManager.unavailableMessage())
        }
    }

    private fun createBiometricPrompt(): BiometricPrompt? = try {
        biometricAuthManager.createPrompt(
            activity = this,
            onSuccess = { finishAuthentication(true) },
            onError = { finishAuthentication(false, it.toString()) }
        )
    } catch (_: Exception) {
        null
    }

    private fun finishAuthentication(success: Boolean, errorMessage: String? = null) {
        if (!lockSession.authenticating) return
        lockSession = lockSession.finishAuthentication(success)
        lockErrorMessage = errorMessage
    }

    private companion object {
        const val LEGACY_UNLOCK_PENDING = "legacy_unlock_pending"
    }
}
