package uz.tarmoqda.app

import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import uz.tarmoqda.core.common.EpochClock
import uz.tarmoqda.core.database.OfflineSyncManager
import uz.tarmoqda.core.database.TarmoqdaDatabase
import uz.tarmoqda.core.database.UserDataCleaner
import uz.tarmoqda.core.network.platformHttpClient
import uz.tarmoqda.core.platform.currentEpochMillis
import uz.tarmoqda.core.security.SessionInvalidationBus
import uz.tarmoqda.feature.applications.data.applicationsDataModule
import uz.tarmoqda.feature.applications.presentation.applicationsPresentationModule
import uz.tarmoqda.feature.auth.data.authDataModule
import uz.tarmoqda.feature.auth.presentation.authPresentationModule
import uz.tarmoqda.feature.interviews.data.interviewsDataModule
import uz.tarmoqda.feature.interviews.presentation.interviewsPresentationModule
import uz.tarmoqda.feature.jobs.data.jobsDataModule
import uz.tarmoqda.feature.jobs.presentation.jobsPresentationModule
import uz.tarmoqda.feature.messaging.data.messagingDataModule
import uz.tarmoqda.feature.messaging.presentation.messagingPresentationModule
import uz.tarmoqda.feature.notifications.data.notificationsDataModule
import uz.tarmoqda.feature.notifications.presentation.notificationsPresentationModule
import uz.tarmoqda.feature.profile.data.profileDataModule
import uz.tarmoqda.feature.profile.presentation.profilePresentationModule
import uz.tarmoqda.feature.settings.data.settingsDataModule
import uz.tarmoqda.feature.settings.presentation.settingsPresentationModule

/**
 * Platform-specific singletons that require native construction: secure session storage,
 * preferences, the Room database, and external platform actions.
 */
expect val platformModule: Module

/**
 * App-wide singletons plus the app-shell ViewModels that live in this module.
 *
 * The HTTP client, sync manager, and invalidation bus are process-wide by design; DAOs are
 * exposed individually so feature data modules can depend on just the table they own.
 */
val coreModule: Module = module {
    single { SessionInvalidationBus() }
    single { EpochClock { currentEpochMillis() } }
    single { OfflineSyncManager(get()) }
    single { platformHttpClient(environment = get(), sessionStorage = get(), invalidationBus = get(), deviceIdStorage = get()) }
    single { UserDataCleaner(get()) }
    single { get<TarmoqdaDatabase>().cachedResumeDao() }
    single { get<TarmoqdaDatabase>().cachedJobsDao() }
    single { get<TarmoqdaDatabase>().cachedApplicationsDao() }
    single { get<TarmoqdaDatabase>().cachedInterviewsDao() }
    single { get<TarmoqdaDatabase>().cachedNotificationsDao() }
    single { get<TarmoqdaDatabase>().cachedConversationsDao() }
    single { get<TarmoqdaDatabase>().pendingMutationDao() }
    viewModelOf(::LanguageSelectionViewModel)
    viewModelOf(::OnboardingViewModel)
    viewModel { (accountId: String) -> HomeSummaryViewModel(accountId, get(), get(), get(), get<EpochClock>()::now) }
}

private fun appModules(): List<Module> = listOf(
    platformModule,
    coreModule,
    authDataModule,
    authPresentationModule,
    profileDataModule,
    profilePresentationModule,
    jobsDataModule,
    jobsPresentationModule,
    applicationsDataModule,
    applicationsPresentationModule,
    interviewsDataModule,
    interviewsPresentationModule,
    notificationsDataModule,
    notificationsPresentationModule,
    messagingDataModule,
    messagingPresentationModule,
    settingsDataModule,
    settingsPresentationModule,
)

/**
 * Starts the Koin container with every module in the app graph.
 *
 * [config] lets each platform entry point contribute what only it can provide — the Android
 * context, and the environment/metadata read from BuildConfig or the app bundle.
 */
fun initKoin(config: KoinApplication.() -> Unit = {}) {
    startKoin {
        config()
        modules(appModules())
    }
}
