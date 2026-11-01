package com.aroa

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

@Composable
fun DesktopAppContent() {
    MaterialTheme {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Aroa — Private Cycle Tracker",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Desktop Version (macOS, Windows, Linux)",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

fun runDesktopApp() = application {
    val windowState = rememberWindowState(width = 1100.dp, height = 800.dp)
    Window(
        onCloseRequest = ::exitApplication,
        title = "Aroa — Private Cycle Tracker",
        state = windowState
    ) {
        DesktopAppContent()
    }
}

fun main() = runDesktopApp()
