package com.aroa.app.ui.splash

import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AroaLaunchTransitionTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun blockingDestinationDismissesEntranceAndItDoesNotReplay() {
        val blocked = mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            AroaLaunchTransition(playOnEntry = true, bypass = blocked.value) {
                Text("Destination")
            }
        }
        compose.onNodeWithText("Aroa").assertExists()

        compose.runOnIdle { blocked.value = true }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Aroa").assertDoesNotExist()
        compose.onNodeWithText("Destination").assertExists()

        compose.runOnIdle { blocked.value = false }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Aroa").assertDoesNotExist()
    }
}
