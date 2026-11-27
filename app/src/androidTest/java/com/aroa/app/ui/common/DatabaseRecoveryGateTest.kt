package com.aroa.app.ui.common

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aroa.app.R
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseRecoveryGateTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun failedOpenKeepsContentClosedUntilRetrySucceeds() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val title = context.getString(R.string.database_recovery_title)
        val retry = context.getString(R.string.database_recovery_retry)
        val attempts = AtomicInteger()
        compose.setContent {
            DatabaseRecoveryGate(openDatabase = {
                if (attempts.getAndIncrement() == 0) error("Synthetic open failure")
            }) {
                Text("Local data loaded")
            }
        }

        waitForText(title)
        compose.onNodeWithText(title).assertIsDisplayed()
        compose.onNodeWithText("Local data loaded").assertDoesNotExist()
        compose.onNodeWithText(retry).performClick()

        waitForText("Local data loaded")
        compose.onNodeWithText("Local data loaded").assertIsDisplayed()
    }

    private fun waitForText(text: String) {
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
        }
    }
}
