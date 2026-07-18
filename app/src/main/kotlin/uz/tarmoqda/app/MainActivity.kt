package uz.tarmoqda.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import uz.tarmoqda.core.network.ApiEnvironment
import uz.tarmoqda.core.common.AppLogger
import uz.tarmoqda.core.database.AndroidDatabaseFactory
import uz.tarmoqda.core.network.platformHttpClient
import uz.tarmoqda.core.navigation.DeepLinkDispatcher
import uz.tarmoqda.core.security.AndroidKeystoreSessionStorage
import uz.tarmoqda.core.security.SessionInvalidationBus
import uz.tarmoqda.core.preferences.AndroidAppPreferences
import uz.tarmoqda.core.platform.initPlatformContext
import uz.tarmoqda.core.platform.observeConnectivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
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
import uz.tarmoqda.core.platform.AndroidExternalActions
import uz.tarmoqda.feature.settings.data.KtorAccountRepository
import uz.tarmoqda.feature.settings.domain.AppMetadata
import uz.tarmoqda.core.database.OfflineSyncManager

class MainActivity : ComponentActivity() {
    private val deepLinkDispatcher = DeepLinkDispatcher()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initPlatformContext(applicationContext)
        val storage = AndroidKeystoreSessionStorage(applicationContext)
        val appPreferences = AndroidAppPreferences(applicationContext)
        val invalidationBus = SessionInvalidationBus()
        val database = AndroidDatabaseFactory(applicationContext).create()
        val syncManager = OfflineSyncManager(database.pendingMutationDao())
        // Resync queued offline mutations (notification read/delete, conversation archive) the
        // moment connectivity returns, instead of waiting for the next app launch or new mutation.
        CoroutineScope(Dispatchers.Default + SupervisorJob()).launch {
            observeConnectivity().collect { online -> if (online) syncManager.triggerSync() }
        }
        val environment = ApiEnvironment.fromBuildValue(BuildConfig.API_ENVIRONMENT)
        AppLogger.enabled = environment != ApiEnvironment.Production
        val client = platformHttpClient(environment, storage, invalidationBus)
        val repository = SecureAuthRepository(
            remote = KtorAuthRemoteDataSource(client),
            storage = storage,
        )
        val profileRepository = OfflineFirstProfileRepository(
            remote = KtorProfileRemoteDataSource(client),
            dao = database.cachedResumeDao(),
            nowEpochMillis = System::currentTimeMillis,
        )
        deepLinkDispatcher.submit(intent?.dataString)
        setContent {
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
                jobsRepository = OfflineJobsRepository(KtorJobsRepository(client), database.cachedJobsDao(), System::currentTimeMillis),
                applicationsRepository = OfflineApplicationsRepository(KtorApplicationsRepository(client), database.cachedApplicationsDao(), System::currentTimeMillis),
                interviewsRepository = OfflineInterviewsRepository(KtorInterviewsRepository(client), database.cachedInterviewsDao(), System::currentTimeMillis),
                notificationsRepository = OfflineNotificationsRepository(
                    remote = KtorNotificationsRepository(client),
                    dao = database.cachedNotificationsDao(),
                    pendingDao = database.pendingMutationDao(),
                    syncManager = syncManager,
                    now = System::currentTimeMillis
                ),
                messagingRepository = OfflineMessagingRepository(
                    remote = KtorMessagingRepository(client),
                    dao = database.cachedConversationsDao(),
                    pendingDao = database.pendingMutationDao(),
                    syncManager = syncManager,
                    now = System::currentTimeMillis
                ),
                externalActions = AndroidExternalActions(applicationContext),
                appMetadata = AppMetadata(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE.toString(), "Android", environment.name),
                nowEpochMillis = System::currentTimeMillis,
                appPreferences = appPreferences,
                syncManager = syncManager,
                assetBaseUrl = environment.assetBaseUrl,
                accountRepository = KtorAccountRepository(client),
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkDispatcher.submit(intent.dataString)
    }
}
