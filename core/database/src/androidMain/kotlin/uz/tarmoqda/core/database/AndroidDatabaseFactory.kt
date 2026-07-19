package uz.tarmoqda.core.database

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/**
 * Android implementation of the database factory.
 * Constructs the [TarmoqdaDatabase] using Room's android builder, applying migrations
 * and directing queries to the [Dispatchers.IO] coroutine context.
 */
class AndroidDatabaseFactory(context: Context) {
    private val applicationContext = context.applicationContext

    /**
     * Creates and configures the Room database builder with the bundled SQLite driver.
     */
    fun create(): TarmoqdaDatabase = Room.databaseBuilder<TarmoqdaDatabase>(
        context = applicationContext,
        name = applicationContext.getDatabasePath(DATABASE_NAME).absolutePath,
    ).setDriver(BundledSQLiteDriver())
        .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

    private companion object { 
        const val DATABASE_NAME = "tarmoqda.db" 
    }
}

