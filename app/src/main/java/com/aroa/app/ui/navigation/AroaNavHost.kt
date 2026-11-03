package com.aroa.app.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.aroa.app.ui.calendar.CalendarScreen
import com.aroa.app.ui.clinical.ClinicianGlanceScreen
import com.aroa.app.ui.dashboard.DashboardScreen
import com.aroa.app.ui.health.HealthLibraryScreen
import com.aroa.app.ui.onboarding.OnboardingScreen
import com.aroa.app.ui.settings.SettingsScreen
import com.aroa.app.ui.statistics.StatisticsScreen

@Composable
fun AroaNavHost(
    modifier: Modifier = Modifier,
    startDestination: String = AroaDestination.Dashboard.route,
    navController: NavHostController = rememberNavController(),
    initialOpenPeriodLog: Boolean = false
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            AroaBottomBar(navController = navController)
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(route = AroaDestination.Onboarding.route) {
                OnboardingScreen(
                    onOnboardingFinished = {
                        navController.navigate(AroaDestination.Dashboard.route) {
                            popUpTo(AroaDestination.Onboarding.route) {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(route = AroaDestination.Dashboard.route) {
                DashboardScreen(
                    initialOpenPeriodLog = initialOpenPeriodLog,
                    onNavigateToHealthLibrary = {
                        navController.navigate(AroaDestination.HealthLibrary.route)
                    }
                )
            }
            composable(route = AroaDestination.Calendar.route) {
                CalendarScreen()
            }
            composable(route = AroaDestination.Statistics.route) {
                StatisticsScreen(
                    onNavigateToClinicianGlance = {
                        navController.navigate(AroaDestination.ClinicianGlance.route)
                    }
                )
            }
            composable(route = AroaDestination.Settings.route) {
                SettingsScreen(
                    onDataDeleted = {
                        navController.navigate(AroaDestination.Onboarding.route) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onNavigateToClinicianGlance = {
                        navController.navigate(AroaDestination.ClinicianGlance.route)
                    },
                    onNavigateToHealthLibrary = {
                        navController.navigate(AroaDestination.HealthLibrary.route)
                    }
                )
            }
            composable(route = AroaDestination.ClinicianGlance.route) {
                ClinicianGlanceScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }
            composable(route = AroaDestination.HealthLibrary.route) {
                HealthLibraryScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}
