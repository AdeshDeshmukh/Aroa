package com.aroa.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.aroa.app.R

sealed class AroaDestination(
    val route: String,
    val titleResId: Int,
    val selectedIcon: ImageVector? = null,
    val unselectedIcon: ImageVector? = null
) {
    data object Onboarding : AroaDestination(
        route = "onboarding",
        titleResId = R.string.onboarding_welcome_title
    )

    data object Dashboard : AroaDestination(
        route = "dashboard",
        titleResId = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home
    )

    data object Calendar : AroaDestination(
        route = "calendar",
        titleResId = R.string.nav_calendar,
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth
    )

    data object Statistics : AroaDestination(
        route = "statistics",
        titleResId = R.string.nav_statistics,
        selectedIcon = Icons.Filled.BarChart,
        unselectedIcon = Icons.Outlined.BarChart
    )

    data object Settings : AroaDestination(
        route = "settings",
        titleResId = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )

    data object ClinicianGlance : AroaDestination(
        route = "clinician_glance",
        titleResId = R.string.nav_clinician_glance
    )

    data object HealthLibrary : AroaDestination(
        route = "health_library",
        titleResId = R.string.nav_health_library
    )

    companion object {
        val bottomNavDestinations = listOf(Dashboard, Calendar, Statistics, Settings)
    }
}
