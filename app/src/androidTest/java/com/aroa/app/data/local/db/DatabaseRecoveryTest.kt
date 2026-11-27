package com.aroa.app.data.local.db

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.util.Base64
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.aroa.app.data.local.db.encryption.DatabasePassphrase
import com.aroa.app.data.local.db.encryption.DatabaseKeyProvider
import com.aroa.app.data.local.db.entity.CycleEntity
import java.io.File
import java.security.KeyStore
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseRecoveryTest {
    private val target = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "recovery-test-${UUID.randomUUID()}"
    private val fixtureFile: File get() = target.getDatabasePath(name)
    private val fixturePrefs: SharedPreferences get() = target.getSharedPreferences(name, Context.MODE_PRIVATE)
    private var rejectNextKeyCommit = false
    private val context = object : ContextWrapper(target) {
        override fun getDatabasePath(name: String): File = fixtureFile
        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
            object : SharedPreferences by fixturePrefs {
                override fun edit(): SharedPreferences.Editor {
                    val editor = fixturePrefs.edit()
                    return object : SharedPreferences.Editor by editor {
                        override fun commit(): Boolean {
                            val saved = editor.commit()
                            if (!rejectNextKeyCommit) return saved
                            rejectNextKeyCommit = false
                            return false
                        }
                    }
                }
            }
        override fun deleteDatabase(name: String): Boolean = target.deleteDatabase(this@DatabaseRecoveryTest.name)
    }
    private fun keyProvider() = DatabaseKeyProvider(context, keyAlias = name)
    private val existingCycle = CycleEntity(id = "existing", startDate = LocalDate.of(2026, 1, 1))

    @After
    fun cleanFixtures() {
        target.deleteDatabase(name)
        target.deleteSharedPreferences(name)
        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(name)
    }

    @Test
    fun unreadableKeyDoesNotDeleteDatabaseOrReplaceKeyMetadata() {
        fixtureFile.parentFile!!.mkdirs()
        val originalBytes = "preserve this fixture".toByteArray()
        fixtureFile.writeBytes(originalBytes)
        fixturePrefs.edit()
            .putString("enc_db_passphrase_b64", "corrupt key metadata")
            .putString("enc_db_iv_b64", "corrupt IV")
            .commit()
        val originalPreferences = fixturePrefs.all.toMap()

        assertThrows(IllegalStateException::class.java) {
            keyProvider().getOrCreatePassphrase()
        }

        assertArrayEquals(originalBytes, fixtureFile.readBytes())
        assertEquals(originalPreferences, fixturePrefs.all)
    }

    @Test
    fun missingKeyDoesNotGenerateReplacementForAnExistingDatabase() {
        fixtureFile.parentFile!!.mkdirs()
        val originalBytes = "existing database fixture".toByteArray()
        fixtureFile.writeBytes(originalBytes)

        assertThrows(IllegalStateException::class.java) {
            keyProvider().getOrCreatePassphrase()
        }

        assertTrue(fixturePrefs.all.isEmpty())
        assertArrayEquals(originalBytes, fixtureFile.readBytes())
    }

    @Test
    fun missingDatabaseWithSidecarDoesNotCreateReplacement() {
        fixtureFile.parentFile!!.mkdirs()
        val wal = File(fixtureFile.path + "-wal")
        val original = "preserve database sidecar".toByteArray()
        wal.writeBytes(original)

        assertThrows(IllegalStateException::class.java) { keyProvider().getOrCreatePassphrase() }

        assertFalse(fixtureFile.exists())
        assertTrue(fixturePrefs.all.isEmpty())
        assertArrayEquals(original, wal.readBytes())
    }

    @Test
    fun aFailedFreshKeyCommitBlocksOpeningUntilRetry() = runBlocking {
        rejectNextKeyCommit = true
        protectedDatabaseBuilder(target, name, keyProvider()).build().useDatabase { database ->
            assertThrows(DatabaseUnavailableException::class.java) { database.openHelper.writableDatabase }
            assertFalse(fixtureFile.exists())
            val attemptedRecord = fixturePrefs.all.toMap()
            assertTrue(attemptedRecord.isNotEmpty())

            database.cycleDao().insertNew(existingCycle)
            assertEquals(attemptedRecord, fixturePrefs.all)
        }
        protectedDatabaseBuilder(target, name, keyProvider()).build().useDatabase { database ->
            assertEquals(existingCycle, database.cycleDao().getCycleById(existingCycle.id))
        }
    }

    @Test
    fun legacyRawPassphraseCanBeReadAndRewrappedAfterOpening() = runBlocking {
        val passphrase = ByteArray(32) { 17 }
        val provider = keyProvider()
        protectedDatabaseBuilder(target, name, { DatabasePassphrase(passphrase.copyOf()) })
            .build().useDatabase { database -> database.cycleDao().insertNew(existingCycle) }

        val rawKey = "enc_db_fallback_raw_b64"
        fixturePrefs.edit()
            .putString(rawKey, Base64.encodeToString(ByteArray(32) { 5 }, Base64.NO_WRAP))
            .commit()
        val originalDb = fixtureFile.readBytes()
        val originalMetadata = fixturePrefs.all.toMap()

        protectedDatabaseBuilder(target, name, provider).build().useDatabase { database ->
            assertThrows(DatabaseUnavailableException::class.java) { database.openHelper.writableDatabase }
            assertArrayEquals(originalDb, fixtureFile.readBytes())
            assertEquals(originalMetadata, fixturePrefs.all)

            fixturePrefs.edit().putString(rawKey, Base64.encodeToString(passphrase, Base64.NO_WRAP)).commit()
            assertEquals(existingCycle, database.cycleDao().getCycleById(existingCycle.id))
        }

        assertFalse(fixturePrefs.contains(rawKey))
        val protected = provider.getOrCreatePassphrase()
        assertFalse(protected.usesLegacyStorage)
        assertArrayEquals(passphrase, protected.bytes)
        protectedDatabaseBuilder(target, name, keyProvider()).build().useDatabase { database ->
            assertEquals(existingCycle, database.cycleDao().getCycleById(existingCycle.id))
        }
    }

    @Test
    fun supportedMigrationPreservesExistingCycle() = runBlocking {
        openDatabase().useDatabase { database ->
            database.cycleDao().insertNew(existingCycle)
            val sqlite = database.openHelper.writableDatabase
            sqlite.execSQL("ALTER TABLE daily_log DROP COLUMN sleep_quality")
            sqlite.version = 3
        }

        openDatabase().useDatabase { database ->
            assertEquals(existingCycle, database.cycleDao().getCycleById(existingCycle.id))
            assertEquals(4, database.openHelper.writableDatabase.version)
        }
    }

    @Test
    fun unsupportedMigrationLeavesExistingRowsRecoverable() = runBlocking {
        openDatabase().useDatabase { database ->
            database.cycleDao().insertNew(existingCycle)
            database.openHelper.writableDatabase.version = 2
        }

        openDatabase().useDatabase { database ->
            assertThrows(DatabaseUnavailableException::class.java) { database.openHelper.writableDatabase }
        }

        val factory = net.sqlcipher.database.SupportFactory(ByteArray(32) { 9 })
        val configuration = androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(target)
            .name(name)
            .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) = Unit
                override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) =
                    error("The failed migration changed the database version")
            })
            .build()
        factory.create(configuration).use { helper ->
            helper.readableDatabase.query("SELECT id FROM cycle").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(existingCycle.id, cursor.getString(0))
            }
        }
    }

    private inline fun <T> AroaDatabase.useDatabase(block: (AroaDatabase) -> T): T =
        try {
            block(this)
        } finally {
            close()
        }

    private fun openDatabase(): AroaDatabase =
        protectedDatabaseBuilder(target, name, { DatabasePassphrase(ByteArray(32) { 9 }) }).build()
}
