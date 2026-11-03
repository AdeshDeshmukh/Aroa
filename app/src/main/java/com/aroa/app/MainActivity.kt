package com.aroa.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.usecase.onboarding.IsOnboardingCompletedUseCase
import com.aroa.app.ui.navigation.AroaDestination
import com.aroa.app.ui.navigation.AroaNavHost
import com.aroa.app.ui.theme.AroaTheme
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    private val isOnboardingCompletedUseCase: IsOnboardingCompletedUseCase by inject()
    private val userPreferencesDataStore: UserPreferencesDataStore by inject()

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

                // Wait until DataStore emits initial onboarding status
                when (isOnboardingCompleted) {
                    null -> {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background
                        ) {}
                    }
                    false -> {
                        AroaNavHost(startDestination = AroaDestination.Onboarding.route)
                    }
                    true -> {
                        AroaNavHost(startDestination = AroaDestination.Dashboard.route)
                    }
                }
            }
        }
    }
}
