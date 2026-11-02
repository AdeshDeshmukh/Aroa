package com.aroa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.aroa.domain.model.enums.CyclePhase
import com.aroa.ui.desktop.DesktopCalendarView
import com.aroa.ui.desktop.DesktopNavDestination
import com.aroa.ui.desktop.DesktopSettingsView
import com.aroa.ui.desktop.DesktopSidebar
import com.aroa.ui.desktop.DesktopStatisticsView
import com.aroa.ui.desktop.DesktopTodayView

// Aroa Brand Palette
private val AroaRose = Color(0xFFE27B88)
private val AroaBerry = Color(0xFF9E4770)
private val AroaMauve = Color(0xFF6B4E71)
private val AroaDeep = Color(0xFF2C1930)
private val AroaSurfaceLight = Color(0xFFFAF7F8)
private val AroaSurfaceDark = Color(0xFF1B161D)

private val AroaLightColorScheme = lightColorScheme(
    primary = AroaRose,
    secondary = AroaBerry,
    tertiary = AroaMauve,
    background = AroaSurfaceLight,
    surface = Color.White,
    onPrimary = Color.White,
    onSurface = AroaDeep
)

private val AroaDarkColorScheme = darkColorScheme(
    primary = AroaRose,
    secondary = AroaBerry,
    tertiary = AroaMauve,
    background = AroaSurfaceDark,
    surface = Color(0xFF241E27),
    onPrimary = Color.White,
    onSurface = Color(0xFFF1EDF2)
)

@Composable
fun DesktopAppContent(
    onExportBackup: () -> Unit = {},
    isDarkTheme: Boolean = false
) {
    val colorScheme = if (isDarkTheme) AroaDarkColorScheme else AroaLightColorScheme
    var currentDestination by remember { mutableStateOf(DesktopNavDestination.TODAY) }

    MaterialTheme(colorScheme = colorScheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Persistent Left Navigation Rail
                DesktopSidebar(
                    selectedDestination = currentDestination,
                    onSelectDestination = { currentDestination = it },
                    currentCycleDay = 14,
                    currentPhaseName = "Ovulatory Phase",
                    countdownDays = 14
                )

                // Main Content Workspace Pane
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    when (currentDestination) {
                        DesktopNavDestination.TODAY -> DesktopTodayView(
                            currentDay = 14,
                            totalCycleLength = 28,
                            phase = CyclePhase.OVULATORY,
                            countdownDays = 14,
                            onLogPeriodClick = { currentDestination = DesktopNavDestination.CALENDAR },
                            onLogSymptomsClick = { currentDestination = DesktopNavDestination.CALENDAR }
                        )
                        DesktopNavDestination.CALENDAR -> DesktopCalendarView()
                        DesktopNavDestination.STATISTICS -> DesktopStatisticsView()
                        DesktopNavDestination.SETTINGS -> DesktopSettingsView()
                    }
                }
            }
        }
    }
}

fun runDesktopApp() = application {
    val windowState = rememberWindowState(width = 1180.dp, height = 820.dp)
    var isDarkTheme by remember { mutableStateOf(false) }

    Window(
        onCloseRequest = ::exitApplication,
        title = "Aroa — Private Cycle Tracker",
        state = windowState
    ) {
        // Native Desktop Menu Bar (macOS / Windows / Linux)
        MenuBar {
            Menu("File", mnemonic = 'F') {
                Item(
                    text = "Export Encrypted Backup...",
                    shortcut = KeyShortcut(Key.E, meta = true),
                    onClick = { /* trigger backup */ }
                )
                Item(
                    text = "Import Backup...",
                    shortcut = KeyShortcut(Key.I, meta = true),
                    onClick = { /* trigger import */ }
                )
                Separator()
                Item(
                    text = "Close Window",
                    shortcut = KeyShortcut(Key.W, meta = true),
                    onClick = ::exitApplication
                )
            }
            Menu("View", mnemonic = 'V') {
                CheckboxItem(
                    text = "Dark Mode",
                    checked = isDarkTheme,
                    onCheckedChange = { isDarkTheme = it }
                )
            }
            Menu("Privacy", mnemonic = 'P') {
                Item(
                    text = "Zero-Knowledge Guarantee",
                    onClick = { /* Show privacy dialog */ }
                )
                Item(
                    text = "Anti-Leak Discreet Mode",
                    onClick = { /* Toggle discreet mode */ }
                )
            }
        }

        DesktopAppContent(isDarkTheme = isDarkTheme)
    }
}

fun main() = runDesktopApp()
