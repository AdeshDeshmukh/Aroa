package com.aroa.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.aroa.app.domain.usecase.onboarding.IsOnboardingCompletedUseCase
import com.aroa.app.ui.navigation.AroaDestination
import com.aroa.app.ui.navigation.AroaNavHost
import com.aroa.app.ui.theme.AroaTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var isOnboardingCompletedUseCase: IsOnboardingCompletedUseCase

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
            AroaTheme {
                val isOnboardingCompleted by isOnboardingCompletedUseCase().collectAsState(initial = null)

                // Wait until DataStore emits initial onboarding status
                when (isOnboardingCompleted) {
                    null -> {
                        // Loading state during cold start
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
