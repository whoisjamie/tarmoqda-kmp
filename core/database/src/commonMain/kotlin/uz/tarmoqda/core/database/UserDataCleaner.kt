package uz.tarmoqda.core.database

/**
 * Clears every per-account cache table on logout or session expiry.
 *
 * Centralised here so both platform composition roots share one definition of "all user data" —
 * previously each root duplicated the DAO-by-DAO clearing and could silently drift when a new
 * cached table was added.
 */
class UserDataCleaner(private val database: TarmoqdaDatabase) {
    suspend fun clear() {
        database.cachedResumeDao().clearAll()
        database.cachedJobsDao().clearAllUserPages()
        database.cachedApplicationsDao().clearAllPages()
        database.cachedApplicationsDao().clearAllDetails()
        database.cachedInterviewsDao().clearAll()
        database.cachedNotificationsDao().clearAll()
        database.cachedConversationsDao().clearAll()
        database.pendingMutationDao().clearAll()
    }
}
