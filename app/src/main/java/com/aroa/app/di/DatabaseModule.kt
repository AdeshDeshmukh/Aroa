package com.aroa.app.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.aroa.app.data.local.db.AroaDatabase
import com.aroa.app.data.local.db.dao.CycleDao
import com.aroa.app.data.local.db.dao.PeriodDayDao
import com.aroa.app.data.local.db.dao.SymptomDao
import com.aroa.app.data.local.db.dao.UserProfileDao
import com.aroa.app.data.local.db.encryption.DatabaseKeyProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import net.zetetic.database.sqlcipher.SupportFactory
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
        keyProvider: DatabaseKeyProvider,
        databaseProvider: Provider<AroaDatabase>
    ): AroaDatabase {
        val passphrase = keyProvider.getOrCreatePassphrase()
        val factory = SupportFactory(passphrase)

        return Room.databaseBuilder(
            context,
            AroaDatabase::class.java,
            DATABASE_NAME
        )
            .openHelperFactory(factory)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    // Pre-populate default symptom categories and options asynchronously
                    CoroutineScope(Dispatchers.IO).launch {
                        val database = databaseProvider.get()
                        database.symptomDao().insertCategories(AroaDatabase.DEFAULT_CATEGORIES)
                        database.symptomDao().insertOptions(AroaDatabase.DEFAULT_OPTIONS)
                    }
                }
            })
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideUserProfileDao(database: AroaDatabase): UserProfileDao = database.userProfileDao()

    @Provides
    fun provideCycleDao(database: AroaDatabase): CycleDao = database.cycleDao()

    @Provides
    fun providePeriodDayDao(database: AroaDatabase): PeriodDayDao = database.periodDayDao()

    @Provides
    fun provideSymptomDao(database: AroaDatabase): SymptomDao = database.symptomDao()

    private const val DATABASE_NAME = "aroa_encrypted.db"
}
