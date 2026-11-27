package com.aroa.app.ui.settings

import app.cash.turbine.test
import com.aroa.app.data.export.LocalBackupArchive
import com.aroa.app.data.local.datastore.UserPreferences
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.data.security.BiometricAuthManager
import com.aroa.app.domain.model.enums.TemperatureUnit
import com.aroa.app.domain.usecase.settings.DeleteAllDataUseCase
import com.aroa.app.domain.usecase.settings.ExportEncryptedBackupUseCase
import com.aroa.app.domain.usecase.settings.ImportEncryptedBackupUseCase
import com.aroa.app.domain.usecase.settings.RestoreResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val userPreferencesDataStore = mockk<UserPreferencesDataStore>(relaxed = true)
    private val deleteAllDataUseCase = mockk<DeleteAllDataUseCase>(relaxed = true)
    private val exportEncryptedBackupUseCase = mockk<ExportEncryptedBackupUseCase>(relaxed = true)
    private val importEncryptedBackupUseCase = mockk<ImportEncryptedBackupUseCase>(relaxed = true)
    private val biometricAuthManager = mockk<BiometricAuthManager>()

    private val preferencesFlow = MutableStateFlow(
        UserPreferences(
            onboardingCompleted = true,
            themeMode = "SYSTEM",
            temperatureUnit = TemperatureUnit.CELSIUS,
            lutealPhaseLength = 14,
            discreetNotifications = true,
            useBiometricLock = false
        )
    )

    private lateinit var viewModel: SettingsViewModel

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        coEvery { userPreferencesDataStore.userPreferences } returns preferencesFlow
        viewModel = SettingsViewModel(
            userPreferencesDataStore = userPreferencesDataStore,
            deleteAllDataUseCase = deleteAllDataUseCase,
            exportEncryptedBackupUseCase = exportEncryptedBackupUseCase,
            importEncryptedBackupUseCase = importEncryptedBackupUseCase,
            biometricAuthManager = biometricAuthManager,
            exportDispatcher = testDispatcher
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `unavailable authentication cannot enable the app lock in settings`() = runTest {
        every { biometricAuthManager.canAuthenticate() } returns false
        every { biometricAuthManager.unavailableMessage() } returns "Authentication is unavailable"

        viewModel.setBiometricLock(true)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { userPreferencesDataStore.setBiometricLock(any()) }
        assertEquals("Authentication is unavailable", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `available authentication can enable the lock and disabling does not depend on availability`() = runTest {
        every { biometricAuthManager.canAuthenticate() } returns true
        viewModel.setBiometricLock(true)
        testDispatcher.scheduler.advanceUntilIdle()
        every { biometricAuthManager.canAuthenticate() } returns false

        viewModel.setBiometricLock(false)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { userPreferencesDataStore.setBiometricLock(true) }
        coVerify(exactly = 1) { userPreferencesDataStore.setBiometricLock(false) }
    }

    @Test
    fun `initial state reflects datastore user preferences`() = runTest {
        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals("SYSTEM", state.themeMode)
            assertEquals(14, state.lutealPhaseLength)
            assertEquals(TemperatureUnit.CELSIUS, state.temperatureUnit)
            assertTrue(state.discreetNotifications)
            assertFalse(state.useBiometricLock)
        }
    }

    @Test
    fun `setThemeMode calls datastore`() = runTest {
        coEvery { userPreferencesDataStore.setThemeMode("DARK") } returns Unit
        viewModel.setThemeMode("DARK")
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 1) { userPreferencesDataStore.setThemeMode("DARK") }
    }

    @Test
    fun `setLutealPhaseLength valid input calls datastore`() = runTest {
        coEvery { userPreferencesDataStore.setLutealPhaseLength(12) } returns Unit
        viewModel.setLutealPhaseLength(12)
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 1) { userPreferencesDataStore.setLutealPhaseLength(12) }
    }

    @Test
    fun `setLutealPhaseLength invalid input ignores call`() = runTest {
        viewModel.setLutealPhaseLength(8)
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 0) { userPreferencesDataStore.setLutealPhaseLength(any()) }
    }

    @Test
    fun `exportData invokes backup use case and updates state`() = runTest {
        coEvery { exportEncryptedBackupUseCase() } returns "{\"version\":1}"

        viewModel.exportData()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isExporting)
        assertEquals("{\"version\":1}", state.exportedJson)
        assertTrue(viewModel.takeExportPickerRequest())
        assertFalse(viewModel.takeExportPickerRequest())
        assertEquals("{\"version\":1}", viewModel.uiState.value.exportedJson)
    }

    @Test
    fun `successful export clears the payload and reports that the file was saved`() = runTest {
        val json = "{\"version\":1}"
        coEvery { exportEncryptedBackupUseCase() } returns json
        viewModel.exportData()
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.takeExportPickerRequest())

        val destination = ByteArrayOutputStream()
        viewModel.saveExport { destination }
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(json, destination.toByteArray().toString(Charsets.UTF_8))
        assertEquals(HealthDataExportResult.SAVED, viewModel.uiState.value.exportResult)
        assertNull(viewModel.uiState.value.exportedJson)
    }

    @Test
    fun `unavailable export destination reports failure instead of success`() = runTest {
        coEvery { exportEncryptedBackupUseCase() } returns "{\"version\":1}"
        viewModel.exportData()
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.takeExportPickerRequest())

        viewModel.saveExport { null }
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(HealthDataExportResult.FAILED, viewModel.uiState.value.exportResult)
        assertFalse(viewModel.uiState.value.isExporting)
        assertNull(viewModel.uiState.value.exportedJson)
    }

    @Test
    fun `cancelled picker clears the pending export without reporting a save`() = runTest {
        coEvery { exportEncryptedBackupUseCase() } returns "{\"version\":1}"
        viewModel.exportData()
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.cancelExport()

        assertFalse(viewModel.takeExportPickerRequest())
        assertNull(viewModel.uiState.value.exportedJson)
        assertNull(viewModel.uiState.value.exportResult)
    }

    @Test
    fun `encrypted export writes a portable archive and clears the submitted passphrase`() = runTest {
        val json = """{"app":"Aroa","version":2}"""
        coEvery { exportEncryptedBackupUseCase(encryptedBackup = true) } returns json
        val password = "synthetic passphrase for export"
        val submitted = password.toCharArray()
        viewModel.prepareEncryptedBackup(submitted)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(submitted.all { it == '\u0000' })
        assertTrue(viewModel.takeExportPickerRequest())
        val destination = ByteArrayOutputStream()
        viewModel.saveExport { destination }
        testDispatcher.scheduler.advanceUntilIdle()

        val bytes = destination.toByteArray()
        assertTrue(LocalBackupArchive.isEncrypted(bytes))
        assertEquals(json, LocalBackupArchive.decrypt(bytes, password.toCharArray()))
        assertEquals(HealthDataExportResult.BACKUP_SAVED, viewModel.uiState.value.exportResult)
        assertFalse(viewModel.uiState.value.transferInProgress)
    }

    @Test
    fun `wrong encrypted backup passphrase permits retry before any data is restored`() = runTest {
        val json = """{"app":"Aroa","version":2}"""
        val password = "synthetic passphrase for restore"
        val archive = LocalBackupArchive.encrypt(json, password.toCharArray())
        coEvery { importEncryptedBackupUseCase(json) } returns RestoreResult(1, 0, 0, 0, 0, false)
        viewModel.readBackup { ByteArrayInputStream(archive) }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.unlockBackup("another passphrase".toCharArray())
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 0) { importEncryptedBackupUseCase(any()) }
        assertTrue(viewModel.uiState.value.importNeedsPassword)
        assertNotNull(viewModel.uiState.value.errorMessage)

        viewModel.unlockBackup(password.toCharArray())
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify(exactly = 1) { importEncryptedBackupUseCase(json) }
        assertFalse(viewModel.uiState.value.importNeedsPassword)
        assertNull(viewModel.uiState.value.errorMessage)
        assertNotNull(viewModel.uiState.value.importSuccessMessage)
    }

    @Test
    fun `confirmDeleteAllData invokes use case and sets isDataDeleted true`() = runTest {
        coEvery { deleteAllDataUseCase() } returns Unit
        var onCompleteCalled = false

        viewModel.confirmDeleteAllData(onComplete = { onCompleteCalled = true })
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { deleteAllDataUseCase() }
        assertTrue(onCompleteCalled)
        assertTrue(viewModel.uiState.value.isDataDeleted)
    }

    @Test
    fun `setPillTrackerEnabled updates preferences datastore`() = runTest(testDispatcher) {
        viewModel.setPillTrackerEnabled(true)
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { userPreferencesDataStore.setPillTrackerEnabled(true) }
    }

    @Test
    fun `setSuppressFertilityEstimates updates preferences datastore`() = runTest(testDispatcher) {
        viewModel.setSuppressFertilityEstimates(true)
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { userPreferencesDataStore.setSuppressFertilityEstimates(true) }
    }

    @Test
    fun `importData success updates importSuccessMessage`() = runTest(testDispatcher) {
        val mockResult = RestoreResult(
            cyclesRestored = 3,
            periodDaysRestored = 12,
            dailyLogsRestored = 45,
            symptomsRestored = 18,
            remindersRestored = 2,
            profileRestored = true
        )
        coEvery { importEncryptedBackupUseCase(any()) } returns mockResult

        viewModel.readBackup { ByteArrayInputStream("{}".encodeToByteArray()) }
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isImporting)
        assertNotNull(state.importSuccessMessage)
        assertTrue(state.importSuccessMessage!!.contains("3 cycles"))
        assertTrue(state.importSuccessMessage!!.contains("12 period days"))

        viewModel.clearImportSuccessNotice()
        assertEquals(null, viewModel.uiState.value.importSuccessMessage)
    }

    @Test
    fun `importData failure updates errorMessage`() = runTest(testDispatcher) {
        coEvery { importEncryptedBackupUseCase(any()) } throws IllegalArgumentException("Invalid payload")

        viewModel.readBackup { ByteArrayInputStream("invalid".encodeToByteArray()) }
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isImporting)
        assertEquals("Could not restore this backup.", state.errorMessage)

        viewModel.clearErrorMessage()
        assertEquals(null, viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `setTrackingMode updates datastore`() = runTest(testDispatcher) {
        coEvery { userPreferencesDataStore.setTrackingMode(any()) } returns Unit

        viewModel.setTrackingMode(com.aroa.app.domain.model.enums.TrackingMode.PREGNANCY)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { userPreferencesDataStore.setTrackingMode(com.aroa.app.domain.model.enums.TrackingMode.PREGNANCY) }
    }

    @Test
    fun `setPregnancyDates calls datastore`() = runTest(testDispatcher) {
        coEvery { userPreferencesDataStore.setPregnancyDates(any(), any()) } returns Unit

        viewModel.setPregnancyDates("2026-01-01", "2026-10-08")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { userPreferencesDataStore.setPregnancyDates("2026-01-01", "2026-10-08") }
    }

    @Test
    fun `setPostpartumDeliveryDate calls datastore`() = runTest(testDispatcher) {
        coEvery { userPreferencesDataStore.setPostpartumDeliveryDate(any()) } returns Unit

        viewModel.setPostpartumDeliveryDate("2026-10-01")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { userPreferencesDataStore.setPostpartumDeliveryDate("2026-10-01") }
    }
}

