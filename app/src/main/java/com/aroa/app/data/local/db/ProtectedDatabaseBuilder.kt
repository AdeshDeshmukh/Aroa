package com.aroa.app.data.local.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import com.aroa.app.data.local.db.encryption.DatabasePassphrase
import com.aroa.app.data.local.db.encryption.DatabaseKeyProvider
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SQLiteOpenHelper

internal class DatabaseUnavailableException(cause: Exception? = null) :
    IllegalStateException("The local database could not be opened", cause)

internal fun protectedDatabaseBuilder(context: Context, name: String, keyProvider: DatabaseKeyProvider) =
    protectedDatabaseBuilder(context, name, keyProvider::getOrCreatePassphrase, keyProvider::protectLegacyPassphrase)

internal fun protectedDatabaseBuilder(
    context: Context,
    name: String,
    passphrase: () -> DatabasePassphrase,
    protectLegacyPassphrase: (ByteArray) -> Unit = {}
) = Room.databaseBuilder(context, AroaDatabase::class.java, name)
    .openHelperFactory { configuration ->
        PreservingDatabaseOpenHelper(configuration, passphrase, protectLegacyPassphrase)
    }
    .addMigrations(AroaDatabase.MIGRATION_3_4)

private class PreservingDatabaseOpenHelper(
    configuration: SupportSQLiteOpenHelper.Configuration,
    private val passphrase: () -> DatabasePassphrase,
    private val protectLegacyPassphrase: (ByteArray) -> Unit
) : SupportSQLiteOpenHelper {
    private val name = configuration.name
    private var openedDatabase: SQLiteDatabase? = null

    init {
        SQLiteDatabase.loadLibs(configuration.context)
    }

    private val helper = object : SQLiteOpenHelper(
        configuration.context,
        name,
        null,
        configuration.callback.version,
        null,
        // Throw before SQLCipher's corruption handler can return to its implicit reopen.
        { throw DatabaseUnavailableException() }
    ) {
        override fun onConfigure(db: SQLiteDatabase) = configuration.callback.onConfigure(db)
        override fun onCreate(db: SQLiteDatabase) = configuration.callback.onCreate(db)
        override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) =
            configuration.callback.onUpgrade(db, old, new)
        override fun onDowngrade(db: SQLiteDatabase, old: Int, new: Int) =
            configuration.callback.onDowngrade(db, old, new)
        override fun onOpen(db: SQLiteDatabase) = configuration.callback.onOpen(db)
    }

    override val databaseName: String? get() = name
    override val readableDatabase: SupportSQLiteDatabase get() = writableDatabase

    override val writableDatabase: SupportSQLiteDatabase
        @Synchronized get() {
            openedDatabase?.takeIf { it.isOpen }?.let { return it }
            try {
                val key = passphrase()
                try {
                    val database = helper.getWritableDatabase(key.bytes)
                    openedDatabase = database
                    if (key.usesLegacyStorage) {
                        try {
                            protectLegacyPassphrase(key.bytes)
                        } catch (_: Exception) {
                            // Existing durable key material remains usable on the next open.
                        }
                    }
                    return database
                } finally {
                    key.bytes.fill(0)
                }
            } catch (error: DatabaseUnavailableException) {
                throw error
            } catch (error: Exception) {
                throw DatabaseUnavailableException(error)
            }
        }

    @Synchronized
    override fun setWriteAheadLoggingEnabled(enabled: Boolean) = helper.setWriteAheadLoggingEnabled(enabled)

    @Synchronized
    override fun close() {
        helper.close()
        openedDatabase = null
    }
}
