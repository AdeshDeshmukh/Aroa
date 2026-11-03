package com.aroa.app.ui.settings

import app.cash.turbine.test
import com.aroa.app.data.local.datastore.UserPreferences
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.domain.model.enums.TemperatureUnit
import com.aroa.app.domain.usecase.settings.DeleteAllDataUseCase
import com.aroa.app.domain.usecase.settings.ExportEncryptedBackupUseCase
import com.aroa.app.domain.usecase.settings.ImportEncryptedBackupUseCase
import com.aroa.app.domain.usecase.settings.RestoreResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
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
            importEncryptedBackupUseCase = importEncryptedBackupUseCase
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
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

        viewModel.uiState.test {
            awaitItem() // initial
            viewModel.exportData()
            testDispatcher.scheduler.advanceUntilIdle()

            val state = expectMostRecentItem()
            assertFalse(state.isExporting)
            assertEquals("{\"version\":1}", state.exportedJson)
        }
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
    fun `setAuthMode updates preferences datastore`() = runTest(testDispatcher) {
        viewModel.setAuthMode("GOOGLE", "test@gmail.com")
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { userPreferencesDataStore.setAuthMode("GOOGLE", "test@gmail.com") }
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
    fun `connectPartner updates preferences datastore with partner credentials`() = runTest(testDispatcher) {
        viewModel.connectPartner("Alex", "AROA-XYZ123")
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { userPreferencesDataStore.setPartnerConnection(true, "Alex", "AROA-XYZ123") }
    }

    @Test
    fun `disconnectPartner invokes disconnect on preferences datastore`() = runTest(testDispatcher) {
        viewModel.disconnectPartner()
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { userPreferencesDataStore.disconnectPartner() }
    }

    @Test
    fun `setPartnerPermissions updates phase mood and symptoms flags`() = runTest(testDispatcher) {
        viewModel.setPartnerPermissions(sharePhase = true, shareMood = false, shareSymptoms = true)
        testDispatcher.scheduler.advanceUntilIdle()
        coVerify { userPreferencesDataStore.setPartnerPermissions(true, false, true) }
    }

    @Test
    fun `generatePairingCode generates code starting with AROA prefix`() = runTest(testDispatcher) {
        val code = viewModel.generatePairingCode()
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(code.startsWith("AROA-"))
        assertEquals(11, code.length) // "AROA-" (5) + 6 chars = 11
        coVerify { userPreferencesDataStore.setPartnerConnection(false, "", code) }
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

        viewModel.importData("{}")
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

        viewModel.importData("invalid")
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isImporting)
        assertEquals("Invalid payload", state.errorMessage)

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

