package uz.tarmoqda.core.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.ConstructedBy
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.sqlite.execSQL
import androidx.sqlite.SQLiteConnection
import kotlinx.coroutines.flow.Flow

/**
 * Cache schemas for offline-first synchronization.
 * Each entity includes an `updatedAtEpochMillis` to support stale-while-revalidate logic.
 * Security notice: Account-isolated entities must store and verify the active `accountId`
 * to prevent cross-account cache leakage.
 */

@Entity(tableName = "cached_resume")
data class CachedResumeEntity(
    @PrimaryKey val accountId: String,
    val payload: String?,
    val updatedAtEpochMillis: Long,
)

@Entity(tableName = "cached_job_page", primaryKeys = ["searchKey", "page"])
data class CachedJobPageEntity(
    val searchKey: String,
    val page: Int,
    val payload: String,
    val updatedAtEpochMillis: Long,
)

@Entity(tableName = "cached_job_detail")
data class CachedJobDetailEntity(
    @PrimaryKey val jobId: String,
    val payload: String,
    val updatedAtEpochMillis: Long,
)

@Entity(tableName = "cached_user_job_page", primaryKeys = ["accountId", "kind", "page"])
data class CachedUserJobPageEntity(
    val accountId: String,
    val kind: String, // e.g. "saved", "recommended"
    val page: Int,
    val payload: String,
    val updatedAtEpochMillis: Long,
)

@Entity(tableName = "cached_company")
data class CachedCompanyEntity(
    @PrimaryKey val companyId: String,
    val payload: String,
    val updatedAtEpochMillis: Long,
)

@Entity(tableName = "cached_company_page", primaryKeys = ["searchKey", "page"])
data class CachedCompanyPageEntity(
    val searchKey: String,
    val page: Int,
    val payload: String,
    val updatedAtEpochMillis: Long,
)

@Entity(tableName = "cached_application_page", primaryKeys = ["accountId", "stage", "page"])
data class CachedApplicationPageEntity(
    val accountId: String,
    val stage: String,
    val page: Int,
    val payload: String,
    val updatedAtEpochMillis: Long,
)

@Entity(tableName = "cached_application_detail", primaryKeys = ["accountId", "applicationId"])
data class CachedApplicationDetailEntity(
    val accountId: String,
    val applicationId: String,
    val payload: String,
    val updatedAtEpochMillis: Long,
)

@Entity(tableName = "cached_interviews")
data class CachedInterviewsEntity(
    @PrimaryKey val accountId: String,
    val payload: String,
    val updatedAtEpochMillis: Long,
)

@Entity(tableName = "cached_notification_page", primaryKeys = ["accountId", "unreadOnly", "page"])
data class CachedNotificationPageEntity(
    val accountId: String,
    val unreadOnly: Boolean,
    val page: Int,
    val payload: String,
    val updatedAtEpochMillis: Long,
)

@Entity(tableName = "cached_conversations")
data class CachedConversationsEntity(
    @PrimaryKey val accountId: String,
    val payload: String,
    val updatedAtEpochMillis: Long,
)

@Entity(tableName = "pending_mutations")
data class PendingMutationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: String,
    val type: String,
    val targetId: String,
    val createdAtEpochMillis: Long,
)

// --- DAOs (Data Access Objects) ---

@Dao
interface CachedResumeDao {
    @Query("SELECT * FROM cached_resume WHERE accountId = :accountId LIMIT 1")
    fun observe(accountId: String): Flow<CachedResumeEntity?>

    @Query("SELECT * FROM cached_resume WHERE accountId = :accountId LIMIT 1")
    suspend fun get(accountId: String): CachedResumeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CachedResumeEntity)

    @Query("DELETE FROM cached_resume WHERE accountId = :accountId")
    suspend fun delete(accountId: String)

    @Query("DELETE FROM cached_resume")
    suspend fun clearAll()
}

@Dao
interface CachedJobsDao {
    @Query("SELECT * FROM cached_job_page WHERE searchKey = :searchKey AND page = :page LIMIT 1") 
    suspend fun page(searchKey: String, page: Int): CachedJobPageEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE) 
    suspend fun upsertPage(entity: CachedJobPageEntity)
    
    @Query("SELECT * FROM cached_job_detail WHERE jobId = :jobId LIMIT 1") 
    suspend fun detail(jobId: String): CachedJobDetailEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE) 
    suspend fun upsertDetail(entity: CachedJobDetailEntity)
    
    @Query("DELETE FROM cached_job_page") 
    suspend fun clearPages()
    
    @Query("DELETE FROM cached_job_detail") 
    suspend fun clearDetails()
    
    @Query("SELECT * FROM cached_user_job_page WHERE accountId = :accountId AND kind = :kind AND page = :page LIMIT 1") 
    suspend fun userPage(accountId: String, kind: String, page: Int): CachedUserJobPageEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE) 
    suspend fun upsertUserPage(entity: CachedUserJobPageEntity)
    
    @Query("DELETE FROM cached_user_job_page WHERE accountId = :accountId") 
    suspend fun clearUserPages(accountId: String)
    
    @Query("DELETE FROM cached_user_job_page WHERE accountId = :accountId AND kind = :kind") 
    suspend fun clearUserPages(accountId: String, kind: String)
    
    @Query("DELETE FROM cached_user_job_page") 
    suspend fun clearAllUserPages()
    
    @Query("SELECT * FROM cached_company WHERE companyId = :companyId LIMIT 1")
    suspend fun company(companyId: String): CachedCompanyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompany(entity: CachedCompanyEntity)

    @Query("SELECT * FROM cached_company_page WHERE searchKey = :searchKey AND page = :page LIMIT 1")
    suspend fun companyPage(searchKey: String, page: Int): CachedCompanyPageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCompanyPage(entity: CachedCompanyPageEntity)

    @Query("DELETE FROM cached_company_page")
    suspend fun clearCompanyPages()
}

@Dao 
interface CachedApplicationsDao {
    @Query("SELECT * FROM cached_application_page WHERE accountId = :accountId AND stage = :stage AND page = :page LIMIT 1") 
    suspend fun page(accountId: String, stage: String, page: Int): CachedApplicationPageEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE) 
    suspend fun upsertPage(entity: CachedApplicationPageEntity)
    
    @Query("SELECT * FROM cached_application_detail WHERE accountId = :accountId AND applicationId = :applicationId LIMIT 1") 
    suspend fun detail(accountId: String, applicationId: String): CachedApplicationDetailEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE) 
    suspend fun upsertDetail(entity: CachedApplicationDetailEntity)
    
    @Query("DELETE FROM cached_application_page WHERE accountId = :accountId") 
    suspend fun clearPages(accountId: String)
    
    @Query("DELETE FROM cached_application_detail WHERE accountId = :accountId") 
    suspend fun clearDetails(accountId: String)
    
    @Query("DELETE FROM cached_application_page") 
    suspend fun clearAllPages()
    
    @Query("DELETE FROM cached_application_detail") 
    suspend fun clearAllDetails()
}

@Dao 
interface CachedInterviewsDao {
    @Query("SELECT * FROM cached_interviews WHERE accountId = :accountId LIMIT 1") 
    suspend fun get(accountId: String): CachedInterviewsEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE) 
    suspend fun upsert(entity: CachedInterviewsEntity)
    
    @Query("DELETE FROM cached_interviews WHERE accountId = :accountId") 
    suspend fun clear(accountId: String)
    
    @Query("DELETE FROM cached_interviews") 
    suspend fun clearAll()
}

@Dao 
interface CachedNotificationsDao {
    @Query("SELECT * FROM cached_notification_page WHERE accountId = :accountId")
    suspend fun allPages(accountId: String): List<CachedNotificationPageEntity>

    @Query("SELECT * FROM cached_notification_page WHERE accountId = :accountId AND unreadOnly = :unreadOnly AND page = :page LIMIT 1") 
    suspend fun page(accountId: String, unreadOnly: Boolean, page: Int): CachedNotificationPageEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE) 
    suspend fun upsert(entity: CachedNotificationPageEntity)
    
    @Query("DELETE FROM cached_notification_page WHERE accountId = :accountId") 
    suspend fun clear(accountId: String)
    
    @Query("DELETE FROM cached_notification_page") 
    suspend fun clearAll()
}

@Dao 
interface CachedConversationsDao {
    @Query("SELECT * FROM cached_conversations WHERE accountId = :accountId LIMIT 1") 
    suspend fun get(accountId: String): CachedConversationsEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE) 
    suspend fun upsert(entity: CachedConversationsEntity)
    
    @Query("DELETE FROM cached_conversations WHERE accountId = :accountId") 
    suspend fun clear(accountId: String)
    
    @Query("DELETE FROM cached_conversations") 
    suspend fun clearAll()
}

@Dao
interface PendingMutationDao {
    @Query("SELECT * FROM pending_mutations WHERE accountId = :accountId ORDER BY createdAtEpochMillis ASC")
    suspend fun getPending(accountId: String): List<PendingMutationEntity>

    @Query("SELECT * FROM pending_mutations ORDER BY createdAtEpochMillis ASC")
    suspend fun getPendingAll(): List<PendingMutationEntity>

    @Query("SELECT COUNT(*) FROM pending_mutations")
    fun observePendingCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PendingMutationEntity)

    @Query("DELETE FROM pending_mutations WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM pending_mutations WHERE accountId = :accountId")
    suspend fun clear(accountId: String)

    @Query("DELETE FROM pending_mutations")
    suspend fun clearAll()
}

/**
 * Main Room Database configuration class for the KMP application.
 * Manages caching tables and migrations.
 */
@Database(
    entities = [
        CachedResumeEntity::class, 
        CachedJobPageEntity::class, 
        CachedJobDetailEntity::class, 
        CachedUserJobPageEntity::class, 
        CachedCompanyEntity::class,
        CachedCompanyPageEntity::class,
        CachedApplicationPageEntity::class,
        CachedApplicationDetailEntity::class,
        CachedInterviewsEntity::class,
        CachedNotificationPageEntity::class,
        CachedConversationsEntity::class,
        PendingMutationEntity::class
    ],
    version = 9,
    exportSchema = true
)
@ConstructedBy(TarmoqdaDatabaseConstructor::class)
abstract class TarmoqdaDatabase : RoomDatabase() {
    abstract fun cachedResumeDao(): CachedResumeDao
    abstract fun cachedJobsDao(): CachedJobsDao
    abstract fun cachedApplicationsDao(): CachedApplicationsDao
    abstract fun cachedInterviewsDao(): CachedInterviewsDao
    abstract fun cachedNotificationsDao(): CachedNotificationsDao
    abstract fun cachedConversationsDao(): CachedConversationsDao
    abstract fun pendingMutationDao(): PendingMutationDao
}

// --- Database Schema Migrations ---

val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS cached_job_page (searchKey TEXT NOT NULL, page INTEGER NOT NULL, payload TEXT NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, PRIMARY KEY(searchKey, page))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS cached_job_detail (jobId TEXT NOT NULL, payload TEXT NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, PRIMARY KEY(jobId))")
    }
}

val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS cached_user_job_page (accountId TEXT NOT NULL, kind TEXT NOT NULL, page INTEGER NOT NULL, payload TEXT NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, PRIMARY KEY(accountId, kind, page))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS cached_company (companyId TEXT NOT NULL, payload TEXT NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, PRIMARY KEY(companyId))")
    }
}

val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS cached_application_page (accountId TEXT NOT NULL, stage TEXT NOT NULL, page INTEGER NOT NULL, payload TEXT NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, PRIMARY KEY(accountId, stage, page))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS cached_application_detail (accountId TEXT NOT NULL, applicationId TEXT NOT NULL, payload TEXT NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, PRIMARY KEY(accountId, applicationId))")
    }
}

val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) { 
        connection.execSQL("CREATE TABLE IF NOT EXISTS cached_interviews (accountId TEXT NOT NULL, payload TEXT NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, PRIMARY KEY(accountId))") 
    }
}

val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) { 
        connection.execSQL("CREATE TABLE IF NOT EXISTS cached_notification_page (accountId TEXT NOT NULL, unreadOnly INTEGER NOT NULL, page INTEGER NOT NULL, payload TEXT NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, PRIMARY KEY(accountId, unreadOnly, page))") 
    }
}

val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
    override fun migrate(connection: SQLiteConnection) { 
        connection.execSQL("CREATE TABLE IF NOT EXISTS cached_conversations (accountId TEXT NOT NULL, payload TEXT NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, PRIMARY KEY(accountId))") 
    }
}

val MIGRATION_7_8 = object : androidx.room.migration.Migration(7, 8) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS pending_mutations (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, accountId TEXT NOT NULL, type TEXT NOT NULL, targetId TEXT NOT NULL, createdAtEpochMillis INTEGER NOT NULL)")
    }
}

val MIGRATION_8_9 = object : androidx.room.migration.Migration(8, 9) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS cached_company_page (searchKey TEXT NOT NULL, page INTEGER NOT NULL, payload TEXT NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, PRIMARY KEY(searchKey, page))")
    }
}

/**
 * Expected database constructor implemented on each platform target.
 * Room KMP uses this constructor object to instantiate the database.
 */
@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object TarmoqdaDatabaseConstructor : RoomDatabaseConstructor<TarmoqdaDatabase> {
    override fun initialize(): TarmoqdaDatabase
}

