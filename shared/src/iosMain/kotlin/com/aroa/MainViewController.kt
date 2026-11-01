package com.aroa

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeUIViewController
import com.aroa.ui.dashboard.AroaCycleRing
import com.aroa.ui.theme.AroaTheme
import platform.UIKit.UIViewController

/**
 * Main UIViewController exported to iOS (SwiftUI).
 * Can be directly embedded into an Apple SwiftUI project via:
 *
 * struct ContentView: UIViewControllerRepresentable {
 *     func makeUIViewController(context: Context) -> UIViewController {
 *         MainViewControllerKt.MainViewController()
 *     }
 *     func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
 * }
 */
fun MainViewController(): UIViewController = ComposeUIViewController {
    AroaTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp)
            ) {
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

