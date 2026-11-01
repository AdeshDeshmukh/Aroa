package com.aroa

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.aroa.ui.dashboard.AroaCycleRing
import com.aroa.ui.theme.AroaTheme

@Composable
fun DesktopAppContent() {
    AroaTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp)
            ) {
                // Desktop Hero View
                AroaCycleRing(
                    currentDay = 14,
                    totalCycleLength = 28,
                    phase = com.aroa.domain.model.enums.CyclePhase.OVULATORY,
                    countdownDays = 14,
                    daysLate = null,
                    isBleeding = false,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

fun runDesktopApp() = application {
    val windowState = rememberWindowState(width = 1100.dp, height = 800.dp)
    Window(
        onCloseRequest = ::exitApplication,
        title = "Aroa — Private Cycle Tracker (Desktop)",
        state = windowState
    ) {
        DesktopAppContent()
    }
}

fun main() = runDesktopApp()


