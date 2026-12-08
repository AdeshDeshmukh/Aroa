package com.aroa.app.ui.dashboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.aroa.app.domain.model.enums.CyclePhase
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ResponsiveHomeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun loggingActionsStackWithLargeText() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                Box(Modifier.width(320.dp)) {
                    DashboardLogActions(showPeriodAction = true, onLogPeriod = {}, onLogSymptoms = {})
                }
            }
        }

        val period = compose.onNodeWithText("Log Period").fetchSemanticsNode().boundsInRoot
        val symptoms = compose.onNodeWithText("Log Symptoms").fetchSemanticsNode().boundsInRoot
        assertTrue("The symptom action should sit below the period action", symptoms.top >= period.bottom)
    }

    @Test
    fun newUserSeesAnInvitationInsteadOfAPlaceholderCycleDay() {
        compose.setContent {
            AroaCycleRing(
                cycleDay = null,
                totalCycleDays = null,
                currentPhase = CyclePhase.UNKNOWN,
                countdownDays = null,
                daysLate = null,
                isPeriodLogged = false
            )
        }

        compose.onNodeWithText("Start here").assertExists()
        compose.onNodeWithText("Day 1").assertDoesNotExist()
    }
}
