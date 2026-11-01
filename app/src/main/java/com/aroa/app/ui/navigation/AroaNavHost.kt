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
import com.aroa.app.ui.dashboard.DashboardScreen
import com.aroa.app.ui.settings.SettingsScreen
import com.aroa.app.ui.statistics.StatisticsScreen

@Composable
fun AroaNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            AroaBottomBar(navController = navController)
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AroaDestination.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(route = AroaDestination.Dashboard.route) {
                DashboardScreen()
            }
            composable(route = AroaDestination.Calendar.route) {
                CalendarScreen()
            }
            composable(route = AroaDestination.Statistics.route) {
                StatisticsScreen()
            }
            composable(route = AroaDestination.Settings.route) {
                SettingsScreen()
            }
        }
    }
}
