package uz.tarmoqda.app

import androidx.compose.ui.window.ComposeUIViewController
import uz.tarmoqda.core.network.ApiEnvironment
import uz.tarmoqda.core.common.AppLogger
import uz.tarmoqda.core.database.IosDatabaseFactory
import uz.tarmoqda.core.network.platformHttpClient
import uz.tarmoqda.core.navigation.DeepLinkDispatcher
import uz.tarmoqda.core.security.IosKeychainSessionStorage
import uz.tarmoqda.core.security.SessionInvalidationBus
import uz.tarmoqda.core.preferences.IosAppPreferences
import uz.tarmoqda.feature.auth.data.KtorAuthRemoteDataSource
import uz.tarmoqda.feature.auth.data.SecureAuthRepository
import uz.tarmoqda.feature.profile.data.KtorProfileRemoteDataSource
import uz.tarmoqda.feature.profile.data.OfflineFirstProfileRepository
import uz.tarmoqda.feature.jobs.data.KtorJobsRepository
import uz.tarmoqda.feature.jobs.data.OfflineJobsRepository
import uz.tarmoqda.feature.applications.data.KtorApplicationsRepository
import uz.tarmoqda.feature.applications.data.OfflineApplicationsRepository
import uz.tarmoqda.feature.interviews.data.KtorInterviewsRepository
import uz.tarmoqda.feature.interviews.data.OfflineInterviewsRepository
import uz.tarmoqda.feature.notifications.data.KtorNotificationsRepository
import uz.tarmoqda.feature.notifications.data.OfflineNotificationsRepository
import uz.tarmoqda.feature.messaging.data.KtorMessagingRepository
import uz.tarmoqda.feature.messaging.data.OfflineMessagingRepository
import uz.tarmoqda.core.platform.IosExternalActions
import uz.tarmoqda.feature.settings.data.KtorAccountRepository
import uz.tarmoqda.feature.settings.domain.AppMetadata
import uz.tarmoqda.core.database.OfflineSyncManager
import uz.tarmoqda.core.platform.observeConnectivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import platform.posix.gettimeofday
import platform.posix.timeval
import platform.Foundation.NSBundle

private val deepLinkDispatcher = DeepLinkDispatcher()

fun handleDeepLink(uri: String) {
    deepLinkDispatcher.submit(uri)
}

@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
fun MainViewController(): platform.UIKit.UIViewController {
    val storage = IosKeychainSessionStorage()
    val appPreferences = IosAppPreferences()
    val invalidationBus = SessionInvalidationBus()
    val database = IosDatabaseFactory().create()
    val syncManager = OfflineSyncManager(database.pendingMutationDao())
    // Resync queued offline mutations (notification read/delete, conversation archive) the
    // moment connectivity returns, instead of waiting for the next app launch or new mutation.
    CoroutineScope(Dispatchers.Default + SupervisorJob()).launch {
        observeConnectivity().collect { online -> if (online) syncManager.triggerSync() }
    }
    val bundle = NSBundle.mainBundle
    val environment = ApiEnvironment.fromBuildValue(bundle.objectForInfoDictionaryKey("TarmoqdaApiEnvironment") as? String)
    AppLogger.enabled = environment != ApiEnvironment.Production
    val version = bundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: "Unknown"
    val build = bundle.objectForInfoDictionaryKey("CFBundleVersion") as? String ?: "Unknown"
    val client = platformHttpClient(environment, storage, invalidationBus)
    val repository = SecureAuthRepository(
        remote = KtorAuthRemoteDataSource(client),
        storage = storage,
    )
    val profileRepository = OfflineFirstProfileRepository(
        remote = KtorProfileRemoteDataSource(client),
        dao = database.cachedResumeDao(),
        nowEpochMillis = ::currentEpochMillis,
    )
    return ComposeUIViewController {
        App(
            repository = repository,
            invalidationBus = invalidationBus,
            deepLinkDispatcher = deepLinkDispatcher,
            clearUserData = { 
                database.cachedResumeDao().clearAll()
                database.cachedJobsDao().clearAllUserPages()
                database.cachedApplicationsDao().clearAllPages()
                database.cachedApplicationsDao().clearAllDetails()
                database.cachedInterviewsDao().clearAll()
                database.cachedNotificationsDao().clearAll()
                database.cachedConversationsDao().clearAll()
                database.pendingMutationDao().clearAll()
            },
            profileRepository = profileRepository,
            jobsRepository = OfflineJobsRepository(KtorJobsRepository(client), database.cachedJobsDao(), ::currentEpochMillis),
            applicationsRepository = OfflineApplicationsRepository(KtorApplicationsRepository(client), database.cachedApplicationsDao(), ::currentEpochMillis),
            interviewsRepository = OfflineInterviewsRepository(KtorInterviewsRepository(client), database.cachedInterviewsDao(), ::currentEpochMillis),
            notificationsRepository = OfflineNotificationsRepository(
                remote = KtorNotificationsRepository(client),
                dao = database.cachedNotificationsDao(),
                pendingDao = database.pendingMutationDao(),
                syncManager = syncManager,
                now = ::currentEpochMillis
            ),
            messagingRepository = OfflineMessagingRepository(
                remote = KtorMessagingRepository(client),
                dao = database.cachedConversationsDao(),
                pendingDao = database.pendingMutationDao(),
                syncManager = syncManager,
                now = ::currentEpochMillis
            ),
            externalActions = IosExternalActions(),
            appMetadata = AppMetadata(version, build, "iOS", environment.name),
            nowEpochMillis = ::currentEpochMillis,
            appPreferences = appPreferences,
            syncManager = syncManager,
            assetBaseUrl = environment.assetBaseUrl,
            accountRepository = KtorAccountRepository(client),
        )
    }
}

@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
private fun currentEpochMillis(): Long = memScoped {
    val value = alloc<timeval>()
    gettimeofday(value.ptr, null)
    value.tv_sec * 1_000L + value.tv_usec / 1_000L
}
