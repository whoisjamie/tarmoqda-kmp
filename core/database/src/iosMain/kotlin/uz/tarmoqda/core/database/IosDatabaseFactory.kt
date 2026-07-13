package uz.tarmoqda.core.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask
import platform.Foundation.NSURLIsExcludedFromBackupKey

@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
class IosDatabaseFactory {
    fun create(): TarmoqdaDatabase {
        val directory = NSFileManager.defaultManager.URLForDirectory(
            directory = NSApplicationSupportDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        ) ?: error("Application support directory is unavailable")
        directory.setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = null)
        val path = directory.URLByAppendingPathComponent("tarmoqda.db")?.path
            ?: error("Database path is unavailable")
        return Room.databaseBuilder<TarmoqdaDatabase>(name = path)
            .setDriver(BundledSQLiteDriver())
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
            .setQueryCoroutineContext(Dispatchers.Default)
            .build()
    }
}
