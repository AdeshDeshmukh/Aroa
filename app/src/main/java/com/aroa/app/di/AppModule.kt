package com.aroa.app.di

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.aroa.app.data.local.datastore.UserPreferencesDataStore
import com.aroa.app.data.local.db.AroaDatabase
import com.aroa.app.data.local.db.encryption.DatabaseKeyProvider
import com.aroa.app.data.repository.CycleRepositoryImpl
import com.aroa.app.data.repository.DailyLogRepositoryImpl
import com.aroa.app.data.repository.PeriodDayRepositoryImpl
import com.aroa.app.data.repository.ReminderRepositoryImpl
import com.aroa.app.data.repository.SymptomRepositoryImpl
import com.aroa.app.data.repository.UserProfileRepositoryImpl
import com.aroa.app.domain.repository.CycleRepository
import com.aroa.app.domain.repository.DailyLogRepository
import com.aroa.app.domain.repository.PeriodDayRepository
import com.aroa.app.domain.repository.ReminderRepository
import com.aroa.app.domain.repository.SymptomRepository
import com.aroa.app.domain.repository.UserProfileRepository
import com.aroa.app.domain.usecase.calendar.LogPeriodDayUseCase
import com.aroa.app.domain.usecase.calendar.RemovePeriodDayUseCase
import com.aroa.app.domain.usecase.dashboard.GetDailyHormonalInsightUseCase
import com.aroa.app.domain.usecase.dashboard.GetDashboardDataUseCase
import com.aroa.app.domain.usecase.onboarding.CompleteOnboardingUseCase
import com.aroa.app.domain.usecase.onboarding.IsOnboardingCompletedUseCase
import com.aroa.app.domain.usecase.reminder.GetRemindersUseCase
import com.aroa.app.domain.usecase.reminder.ToggleReminderUseCase
import com.aroa.app.domain.usecase.reminder.UpdateDiscreetModeUseCase
import com.aroa.app.domain.usecase.reminder.UpdateReminderDaysBeforeUseCase
import com.aroa.app.domain.usecase.reminder.UpdateReminderTimeUseCase
import com.aroa.app.notification.AndroidReminderScheduler
import com.aroa.app.notification.ReminderScheduler
import com.aroa.app.domain.usecase.settings.DeleteAllDataUseCase
import com.aroa.app.domain.usecase.settings.ExportEncryptedBackupUseCase
import com.aroa.app.domain.usecase.settings.ImportEncryptedBackupUseCase
import com.aroa.app.domain.usecase.symptom.GetDailyLogUseCase
import com.aroa.app.domain.usecase.symptom.GetSymptomCatalogUseCase
import com.aroa.app.domain.usecase.symptom.SaveDailyLogDetailsUseCase
import com.aroa.app.domain.usecase.symptom.ToggleSymptomUseCase
import com.aroa.app.domain.usecase.statistics.AnalyzeSymptomPatternsUseCase
import com.aroa.app.domain.usecase.statistics.GetBbtThermalShiftUseCase
import com.aroa.app.domain.usecase.statistics.GetCycleHistoryUseCase
import com.aroa.app.domain.usecase.statistics.GetCycleStatisticsUseCase
import com.aroa.app.domain.usecase.statistics.ToggleExcludeCycleUseCase
import com.aroa.app.domain.usecase.clinical.GetClinicalReportUseCase
import com.aroa.app.ui.calendar.CalendarViewModel
import com.aroa.app.ui.clinical.ClinicianGlanceViewModel
import com.aroa.app.ui.dashboard.DashboardViewModel
import com.aroa.app.ui.onboarding.OnboardingViewModel
import com.aroa.app.ui.reminder.ReminderViewModel
import com.aroa.app.ui.settings.SettingsViewModel
import com.aroa.app.ui.symptom.SymptomViewModel
import com.aroa.app.ui.statistics.StatisticsViewModel
import com.aroa.app.data.repository.HealthLibraryRepositoryImpl
import com.aroa.app.domain.repository.HealthLibraryRepository
import com.aroa.app.domain.usecase.health.GetHealthTopicDetailUseCase
import com.aroa.app.domain.usecase.health.GetHealthTopicsUseCase
import com.aroa.app.ui.health.HealthLibraryViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import net.sqlcipher.database.SupportFactory
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModules = module {
    // 1. DataStore Preferences, Keystore & Biometric Security
    single { UserPreferencesDataStore(get()) }
    single { DatabaseKeyProvider(get()) }
    single { com.aroa.app.data.security.BiometricAuthManager(get()) }
    single { com.aroa.app.ui.animation.SomaticHapticManager(get()) }

    // 1b. Multiplatform Zero-Knowledge Sync Client & Manager
    single { com.aroa.sync.SyncClient() }
    single { com.aroa.sync.SyncManager(get()) }

    // 2. Encrypted Room Database
    single {
        val keyProvider: DatabaseKeyProvider = get()
        val passphrase = keyProvider.getOrCreatePassphrase()
        val factory = SupportFactory(passphrase)
        val context: android.content.Context = get()

        fun buildDatabase(): AroaDatabase {
            return Room.databaseBuilder(
                context,
                AroaDatabase::class.java,
                "aroa_encrypted.db"
            )
                .openHelperFactory(factory)
                .addMigrations(AroaDatabase.MIGRATION_3_4)
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            val database: AroaDatabase = get()
                            database.symptomDao().insertCategories(AroaDatabase.DEFAULT_CATEGORIES)
                            database.symptomDao().insertOptions(AroaDatabase.DEFAULT_OPTIONS)
                            database.reminderDao().insertAll(AroaDatabase.DEFAULT_REMINDERS)
                        }
                    }
                })
                .fallbackToDestructiveMigration()
                .build()
        }

        try {
            buildDatabase()
        } catch (e: Exception) {
            context.deleteDatabase("aroa_encrypted.db")
            buildDatabase()
        }
    }

    // 3. DAOs
    single { get<AroaDatabase>().userProfileDao() }
    single { get<AroaDatabase>().cycleDao() }
    single { get<AroaDatabase>().periodDayDao() }
    single { get<AroaDatabase>().symptomDao() }
    single { get<AroaDatabase>().dailyLogDao() }
    single { get<AroaDatabase>().symptomEntryDao() }
    single { get<AroaDatabase>().reminderDao() }

    // 4. Repositories & Schedulers
    single<ReminderScheduler> { AndroidReminderScheduler(get(), get(), get(), get()) }
    single<UserProfileRepository> { UserProfileRepositoryImpl(get()) }
    single<CycleRepository> { CycleRepositoryImpl(get()) }
    single<PeriodDayRepository> { PeriodDayRepositoryImpl(get()) }
    single<DailyLogRepository> { DailyLogRepositoryImpl(get(), get()) }
    single<SymptomRepository> { SymptomRepositoryImpl(get()) }
    single<ReminderRepository> { ReminderRepositoryImpl(get(), get()) }
    single<HealthLibraryRepository> { HealthLibraryRepositoryImpl() }
    single<com.aroa.app.domain.repository.NutritionGuideRepository> { com.aroa.app.data.repository.NutritionGuideRepositoryImpl() }
    single<com.aroa.app.domain.repository.HygieneRepository> { com.aroa.app.data.repository.HygieneRepositoryImpl() }

    // 5. Use Cases
    single { CompleteOnboardingUseCase(get(), get(), get(), get()) }
    single { IsOnboardingCompletedUseCase(get()) }
    single { LogPeriodDayUseCase(get(), get()) }
    single { RemovePeriodDayUseCase(get(), get()) }
    single { GetDailyHormonalInsightUseCase() }
    single { GetDashboardDataUseCase(get(), get(), get(), get(), get()) }
    single { ToggleSymptomUseCase(get()) }
    single { SaveDailyLogDetailsUseCase(get()) }
    single { GetSymptomCatalogUseCase(get()) }
    single { GetDailyLogUseCase(get()) }
    single { GetCycleHistoryUseCase(get()) }
    single { GetCycleStatisticsUseCase(get()) }
    single { ToggleExcludeCycleUseCase(get()) }
    single { AnalyzeSymptomPatternsUseCase(get(), get(), get(), get()) }
    single { GetBbtThermalShiftUseCase(get(), get(), get()) }
    single { GetRemindersUseCase(get()) }
    single { ToggleReminderUseCase(get()) }
    single { UpdateReminderTimeUseCase(get()) }
    single { UpdateReminderDaysBeforeUseCase(get()) }
    single { UpdateDiscreetModeUseCase(get()) }
    single { DeleteAllDataUseCase(get(), get(), get(), get(), get(), get(), get()) }
    single { ExportEncryptedBackupUseCase(get(), get(), get(), get(), get(), get()) }
    single { ImportEncryptedBackupUseCase(get(), get(), get(), get(), get(), get(), get()) }
    single { GetClinicalReportUseCase(get(), get(), get(), get()) }
    single { com.aroa.app.domain.usecase.pregnancy.GetPregnancyStatusUseCase(get()) }
    single { GetHealthTopicsUseCase(get()) }
    single { GetHealthTopicDetailUseCase(get()) }
    single { com.aroa.app.domain.usecase.sleep.GetSleepGuidanceUseCase() }
    single { com.aroa.app.domain.usecase.sleep.LogSleepQualityUseCase(get()) }
    single { com.aroa.app.domain.usecase.sleep.GetSleepCycleTrendsUseCase(get(), get(), get(), get()) }
    single { com.aroa.app.domain.usecase.nutrition.GetPhaseNutritionGuideUseCase(get()) }
    single { com.aroa.app.domain.usecase.hygiene.GetDailyHygieneTipUseCase(get()) }
    single { com.aroa.app.domain.usecase.hygiene.GetHygieneProductsUseCase(get()) }
    single { com.aroa.app.domain.usecase.nutrition.GetSeedCyclingProtocolUseCase() }

    // 6. ViewModels (Cross-Platform)
    viewModel { OnboardingViewModel(get(), get()) }
    viewModel { CalendarViewModel(get(), get(), get(), get()) }
    viewModel { DashboardViewModel(get(), get(), get()) }
    viewModel { SymptomViewModel(get(), get(), get(), get()) }
    viewModel { StatisticsViewModel(get(), get(), get(), get(), get()) }
    viewModel { ReminderViewModel(get(), get(), get(), get(), get()) }
    viewModel { SettingsViewModel(get(), get(), get(), get(), get()) }
    viewModel { ClinicianGlanceViewModel(get()) }
    viewModel { HealthLibraryViewModel(get()) }
}
