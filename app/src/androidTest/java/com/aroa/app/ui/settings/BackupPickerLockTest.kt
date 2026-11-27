package com.aroa.app.ui.settings

import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BackupPickerLockTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun pendingDocumentResultWaitsForAuthorizedResumeAcrossRelock() {
        val showContent = mutableStateOf(true)
        val resumed = mutableStateOf(true)
        var request = -1
        var selected: Uri? = null
        var transferModel: PickerViewModel? = null
        val registry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int,
                contract: ActivityResultContract<I, O>,
                input: I,
                options: ActivityOptionsCompat?
            ) {
                request = requestCode
            }
        }
        val owner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = registry
        }

        compose.setContent {
            val navigationState = rememberSaveableStateHolder()
            CompositionLocalProvider(
                LocalActivityResultRegistryOwner provides owner,
                LocalBackupFileAccess provides resumed.value
            ) {
                if (showContent.value) {
                    navigationState.SaveableStateProvider("authenticated_navigation") {
                        val navController = rememberNavController()
                        NavHost(navController, startDestination = "home") {
                            composable("home") {
                                Button(onClick = { navController.navigate("backup") }) { Text("Open backup settings") }
                            }
                            composable("backup") {
                                val model: PickerViewModel = viewModel()
                                var pendingDocument by rememberSaveable { mutableStateOf<Uri?>(null) }
                                val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
                                    pendingDocument = it
                                }
                                ConsumeSelectedBackupFile(pendingDocument) {
                                    pendingDocument = null
                                    selected = it
                                }
                                Button(onClick = {
                                    transferModel = model
                                    picker.launch(arrayOf("*/*"))
                                }) { Text("Choose backup") }
                                if (transferModel != null) assertSame(transferModel, model)
                            }
                        }
                    }
                } else {
                    Text("App locked")
                }
            }
        }

        compose.onNodeWithText("Open backup settings").performClick()
        compose.onNodeWithText("Choose backup").performClick()
        val document = Uri.parse("content://example.invalid/synthetic-backup")
        compose.runOnIdle {
            assertTrue(request >= 0)
            resumed.value = false
        }
        compose.runOnIdle {
            assertTrue(registry.dispatchResult(request, document))
        }
        compose.runOnIdle {
            assertNull(selected)
            showContent.value = false
        }
        compose.onNodeWithText("App locked").assertIsDisplayed()
        compose.runOnIdle {
            assertNull(selected)
            showContent.value = true
        }
        compose.onNodeWithText("Choose backup").assertIsDisplayed()
        compose.runOnIdle {
            assertNull(selected)
            resumed.value = true
        }
        compose.runOnIdle { assertEquals(document, selected) }
    }

    class PickerViewModel : ViewModel()
}
