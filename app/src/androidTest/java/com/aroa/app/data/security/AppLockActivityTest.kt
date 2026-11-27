package com.aroa.app.data.security

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aroa.app.MainActivity
import com.aroa.app.R
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext

@RunWith(AndroidJUnit4::class)
class AppLockActivityTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun enabledLockRemainsVisibleWhenDeviceAuthenticationIsUnavailable() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assumeFalse(BiometricAuthManager(context).canAuthenticate())

        val store = GlobalContext.get().get<UserPreferencesDataStore>()
        val originalLock = runBlocking { store.userPreferences.first().useBiometricLock }
        try {
            runBlocking { store.setBiometricLock(true) }
            ActivityScenario.launch(MainActivity::class.java).use {
                val unavailable = context.getString(R.string.app_lock_unavailable)
                compose.waitUntil(timeoutMillis = 5_000) {
                    compose.onAllNodesWithText(unavailable)
                        .fetchSemanticsNodes(atLeastOneRootRequired = false)
                        .isNotEmpty()
                }
                compose.onNodeWithText(context.getString(R.string.app_lock_title)).assertIsDisplayed()
                compose.onNodeWithText(unavailable).assertIsDisplayed()
            }
        } finally {
            runBlocking { store.setBiometricLock(originalLock) }
        }
    }
}
