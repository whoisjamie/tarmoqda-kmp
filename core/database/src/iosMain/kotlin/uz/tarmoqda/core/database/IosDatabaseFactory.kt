package uz.tarmoqda.core.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask
import platform.Foundation.NSURLIsExcludedFromBackupKey

/**
 * iOS implementation of the database factory.
 *
 * Plugs into native Foundation APIs to locate the secure Application Support directory,
 * configures database backup exclusion, and instantiates [TarmoqdaDatabase] using Room's native builder.
 */
@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
class IosDatabaseFactory {
    
    /**
     * Creates and configures the Room database for iOS.
     *
     * In accordance with iOS security guidelines:
     * 1. Resolves the `NSApplicationSupportDirectory` URL.
     * 2. Sets the `NSURLIsExcludedFromBackupKey` flag to prevent iCloud / iTunes backups.
     * 3. Configures standard schema migrations and routes queries on Dispatchers.Default.
     */
    fun create(): TarmoqdaDatabase {
        val directory = NSFileManager.defaultManager.URLForDirectory(
            directory = NSApplicationSupportDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        ) ?: error("Application support directory is unavailable")
        
        // Exclude the folder contents from iCloud/iTunes backups
        directory.setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = null)
        
        val path = directory.URLByAppendingPathComponent("tarmoqda.db")?.path
            ?: error("Database path is unavailable")
            
        return Room.databaseBuilder<TarmoqdaDatabase>(name = path)
            .setDriver(BundledSQLiteDriver())
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
            .setQueryCoroutineContext(Dispatchers.Default)
            .build()
    }
}

