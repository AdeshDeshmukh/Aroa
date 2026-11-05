package com.aroa.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.data.security.BiometricAuthManager
import com.aroa.app.domain.usecase.onboarding.IsOnboardingCompletedUseCase
import com.aroa.app.ui.navigation.AroaDestination
import com.aroa.app.ui.navigation.AroaNavHost
import com.aroa.app.ui.security.AppLockScreen
import com.aroa.app.ui.theme.AroaTheme
import org.koin.android.ext.android.inject

class MainActivity : FragmentActivity() {

    private val isOnboardingCompletedUseCase: IsOnboardingCompletedUseCase by inject()
    private val userPreferencesDataStore: UserPreferencesDataStore by inject()
    private val biometricAuthManager: BiometricAuthManager by inject()

    private var isUnlocked by mutableStateOf(false)
    private var lockErrorMessage by mutableStateOf<String?>(null)
    private var lastBackgroundTimestamp by mutableLongStateOf(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Privacy Guard: Prevent screenshots and protect sensitive cycle data
        // from appearing in the Android recent apps switcher thumbnail.
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        enableEdgeToEdge()

        setContent {
            val preferences by userPreferencesDataStore.userPreferences.collectAsState(initial = null)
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

                val useBiometric = preferences?.useBiometricLock ?: false

                // Trigger authentication on initial load if lock is enabled
                LaunchedEffect(useBiometric) {
                    if (useBiometric && !isUnlocked) {
                        requestBiometricUnlock()
                    }
                }

                if (useBiometric && !isUnlocked) {
                    AppLockScreen(
                        onUnlockClick = { requestBiometricUnlock() },
                        errorMessage = lockErrorMessage
                    )
                } else {
                    // Smooth, organic transition from the dawn splash into the sanctuary
                    AnimatedContent(
                        targetState = isOnboardingCompleted,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(650)) togetherWith fadeOut(animationSpec = tween(450))
                        },
                        label = "sanctuary_entrance_transition"
                    ) { onboardingState ->
                        when (onboardingState) {
                            null -> {
                                com.aroa.app.ui.splash.AroaSplashScreen()
                            }
                            false -> {
                                AroaNavHost(startDestination = AroaDestination.Onboarding.route)
                            }
                            true -> {
                                val openPeriodLog = intent?.getBooleanExtra(com.aroa.app.widget.AroaWidgetUpdater.EXTRA_OPEN_PERIOD_LOG, false) ?: false
                                AroaNavHost(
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

    override fun onStop() {
        super.onStop()
        lastBackgroundTimestamp = System.currentTimeMillis()
        com.aroa.app.widget.AroaWidgetUpdater.updateAllWidgets(this)
    }

    override fun onResume() {
        super.onResume()
        val now = System.currentTimeMillis()
        // 30-second grace period for quick app switches
        if (lastBackgroundTimestamp > 0L && (now - lastBackgroundTimestamp) > 30_000L) {
            isUnlocked = false
            lockErrorMessage = null
            requestBiometricUnlock()
        }
    }

    private fun requestBiometricUnlock() {
        try {
            if (!biometricAuthManager.canAuthenticate()) {
                // If device has no biometrics or PIN enrolled, allow entry safely
                isUnlocked = true
                return
            }

            biometricAuthManager.authenticate(
                activity = this,
                onSuccess = {
                    isUnlocked = true
                    lockErrorMessage = null
                },
                onError = { _, errString ->
                    isUnlocked = false
                    lockErrorMessage = errString.toString()
                }
            )
        } catch (e: Throwable) {
            // Defensive failsafe: never crash the activity if biometric subsystem throws
            isUnlocked = true
        }
    }
}
