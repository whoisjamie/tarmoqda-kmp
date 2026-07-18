package uz.tarmoqda.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import uz.tarmoqda.core.navigation.HomeRoute
import uz.tarmoqda.core.navigation.LanguageSelectionRoute
import uz.tarmoqda.core.navigation.LoginRoute
import uz.tarmoqda.core.navigation.PhoneEntryRoute
import uz.tarmoqda.core.navigation.OtpRoute
import uz.tarmoqda.core.navigation.RegisterRoute
import uz.tarmoqda.core.navigation.ForgotPasswordRoute
import uz.tarmoqda.core.navigation.ConversationRoute
import uz.tarmoqda.core.navigation.DeepLinkDispatcher
import uz.tarmoqda.core.navigation.DeepLinkResolution
import uz.tarmoqda.core.navigation.JobDetailRoute
import uz.tarmoqda.core.navigation.SavedJobsRoute
import uz.tarmoqda.core.navigation.CompanyRoute
import uz.tarmoqda.core.navigation.ApplicationsRoute
import uz.tarmoqda.core.navigation.ApplicationDetailRoute
import uz.tarmoqda.core.navigation.ApplyRoute
import uz.tarmoqda.core.navigation.InterviewsRoute
import uz.tarmoqda.core.navigation.InterviewDetailRoute
import uz.tarmoqda.core.navigation.NotificationsRoute
import uz.tarmoqda.core.navigation.MessagesRoute
import uz.tarmoqda.core.navigation.ProfileRoute
import uz.tarmoqda.core.navigation.SettingsRoute
import uz.tarmoqda.core.navigation.ProfileBasicsRoute
import uz.tarmoqda.core.navigation.ProfileContactRoute
import uz.tarmoqda.core.navigation.ProfileSkillsRoute
import uz.tarmoqda.core.navigation.ProfileExperienceRoute
import uz.tarmoqda.core.navigation.ProfileEducationRoute
import uz.tarmoqda.core.navigation.ProfileJobPreferenceRoute
import uz.tarmoqda.core.navigation.resolveDeepLink
import uz.tarmoqda.core.designsystem.TarmoqdaTheme
import uz.tarmoqda.feature.auth.presentation.LoginScreen
import uz.tarmoqda.feature.auth.presentation.LoginEvent
import uz.tarmoqda.feature.auth.presentation.LoginViewModel
import uz.tarmoqda.feature.auth.presentation.SessionState
import uz.tarmoqda.feature.auth.presentation.SessionViewModel
import uz.tarmoqda.feature.auth.presentation.PhoneEntryEvent
import uz.tarmoqda.feature.auth.presentation.PhoneEntryScreen
import uz.tarmoqda.feature.auth.presentation.PhoneEntryViewModel
import uz.tarmoqda.feature.auth.presentation.OtpEvent
import uz.tarmoqda.feature.auth.presentation.OtpScreen
import uz.tarmoqda.feature.auth.presentation.OtpViewModel
import uz.tarmoqda.feature.auth.presentation.CreateAccountEvent
import uz.tarmoqda.feature.auth.presentation.CreateAccountScreen
import uz.tarmoqda.feature.auth.presentation.CreateAccountViewModel
import uz.tarmoqda.feature.auth.presentation.PasswordRecoveryScreen
import uz.tarmoqda.feature.auth.presentation.PasswordRecoveryViewModel
import uz.tarmoqda.feature.auth.presentation.RecoveryEvent
import androidx.navigation.toRoute
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.network.ktor3.KtorNetworkFetcherFactory
import uz.tarmoqda.feature.auth.domain.AuthRepository
import uz.tarmoqda.core.security.SessionInvalidationBus
import uz.tarmoqda.core.preferences.AppPreferences
import uz.tarmoqda.core.preferences.AppPreferencesSnapshot
import uz.tarmoqda.core.preferences.ThemeMode
import uz.tarmoqda.core.database.OfflineSyncManager
import uz.tarmoqda.feature.profile.domain.ProfileRepository
import uz.tarmoqda.feature.profile.presentation.ProfileOverviewScreen
import uz.tarmoqda.feature.profile.presentation.ProfileOverviewViewModel
import uz.tarmoqda.feature.profile.presentation.ProfileOverviewEvent
import uz.tarmoqda.feature.profile.presentation.BasicsEditorScreen
import uz.tarmoqda.feature.profile.presentation.BasicsEditorViewModel
import uz.tarmoqda.feature.profile.presentation.ContactEditorScreen
import uz.tarmoqda.feature.profile.presentation.ContactEditorViewModel
import uz.tarmoqda.feature.profile.presentation.SkillsEditorScreen
import uz.tarmoqda.feature.profile.presentation.SkillsEditorViewModel
import uz.tarmoqda.feature.profile.presentation.ExperienceEditorScreen
import uz.tarmoqda.feature.profile.presentation.ExperienceEditorViewModel
import uz.tarmoqda.feature.profile.presentation.EducationEditorScreen
import uz.tarmoqda.feature.profile.presentation.EducationEditorViewModel
import uz.tarmoqda.feature.profile.presentation.JobPreferenceEditorScreen
import uz.tarmoqda.feature.profile.presentation.JobPreferenceEditorViewModel
import uz.tarmoqda.feature.profile.domain.ProfileSection
import uz.tarmoqda.feature.profile.domain.ProfileSnapshot
import uz.tarmoqda.feature.profile.domain.completion
import uz.tarmoqda.feature.jobs.domain.JobDiscoveryRepository
import uz.tarmoqda.feature.jobs.presentation.JobSearchScreen
import uz.tarmoqda.feature.jobs.presentation.JobSearchViewModel
import uz.tarmoqda.feature.jobs.presentation.JobDetailScreen
import uz.tarmoqda.feature.jobs.presentation.JobDetailViewModel
import uz.tarmoqda.feature.jobs.presentation.RecommendedJobsViewModel
import uz.tarmoqda.feature.jobs.presentation.SavedJobsViewModel
import uz.tarmoqda.feature.jobs.presentation.SavedJobsScreen
import uz.tarmoqda.feature.jobs.presentation.CompanyViewModel
import uz.tarmoqda.feature.jobs.presentation.CompanyScreen
import uz.tarmoqda.feature.applications.domain.ApplicationsRepository
import uz.tarmoqda.feature.applications.presentation.ApplicationsViewModel
import uz.tarmoqda.feature.applications.presentation.ApplicationsScreen
import uz.tarmoqda.feature.applications.presentation.ApplicationDetailViewModel
import uz.tarmoqda.feature.applications.presentation.ApplicationDetailScreen
import uz.tarmoqda.feature.applications.presentation.ApplyQuestion
import uz.tarmoqda.feature.applications.presentation.ApplyViewModel
import uz.tarmoqda.feature.applications.presentation.ApplyScreen
import uz.tarmoqda.feature.interviews.domain.InterviewsRepository
import uz.tarmoqda.feature.interviews.presentation.InterviewsViewModel
import uz.tarmoqda.feature.interviews.presentation.InterviewsScreen
import uz.tarmoqda.feature.interviews.presentation.InterviewDetailScreen
import uz.tarmoqda.core.platform.ExternalActions
import uz.tarmoqda.feature.notifications.domain.NotificationsRepository
import uz.tarmoqda.feature.notifications.domain.NotificationDestination
import uz.tarmoqda.feature.notifications.presentation.NotificationCenterViewModel
import uz.tarmoqda.feature.notifications.presentation.NotificationCenterScreen
import uz.tarmoqda.feature.messaging.domain.MessagingRepository
import uz.tarmoqda.feature.messaging.presentation.ConversationsViewModel
import uz.tarmoqda.feature.messaging.presentation.ConversationsScreen
import uz.tarmoqda.feature.messaging.presentation.ChatViewModel
import uz.tarmoqda.feature.messaging.presentation.ChatScreen
import uz.tarmoqda.feature.settings.domain.AccountRepository
import uz.tarmoqda.feature.settings.domain.AppMetadata
import uz.tarmoqda.feature.settings.domain.SettingsCapabilities
import uz.tarmoqda.feature.settings.presentation.SettingsAction
import uz.tarmoqda.feature.settings.presentation.SettingsScreen
import uz.tarmoqda.feature.settings.presentation.SettingsViewModel

/**
 * The main Compose Multiplatform entry point and Composition Root of the Tarmoqda application.
 *
 * Configures [TarmoqdaTheme], manages session restoration/expiry states, coordinates deep link
 * dispatching, and holds the central navigation host ([NavHost]) connecting all feature screens.
 *
 * ViewModels are dynamically instantiated at each screen's navigation destination composable block,
 * passing platform services and repositories injected via the application composition context.
 *
 * @param repository The repository managing authentication sessions.
 * @param invalidationBus Event bus for detecting unauthorized/session-expired conditions.
 * @param deepLinkDispatcher Central receiver for incoming system deep links.
 * @param clearUserData Callback to clear user data caches upon logout or token expiry.
 * @param profileRepository Repository for candidate profile snapshot queries.
 * @param jobsRepository Repository for job posting details and search filters.
 * @param applicationsRepository Repository for submitted job applications.
 * @param interviewsRepository Repository for scheduled candidate interviews.
 * @param notificationsRepository Repository for user push notifications.
 * @param messagingRepository Repository for real-time text chats.
 * @param externalActions Platform interface to open maps, browsers, dialers, and calendar items.
 * @param appMetadata General app diagnostics details (app version, build config).
 * @param nowEpochMillis Timestamp supplier for epoch milliseconds.
 * @param assetBaseUrl Root URL for backend-served static assets (uploaded avatars, images).
 * @param accountRepository Repository for the account's email and notification preferences.
 */
@Composable
fun App(
    repository: AuthRepository,
    invalidationBus: SessionInvalidationBus,
    deepLinkDispatcher: DeepLinkDispatcher,
    clearUserData: suspend () -> Unit,
    profileRepository: ProfileRepository,
    jobsRepository: JobDiscoveryRepository,
    applicationsRepository: ApplicationsRepository,
    interviewsRepository: InterviewsRepository,
    notificationsRepository: NotificationsRepository,
    messagingRepository: MessagingRepository,
    externalActions: ExternalActions,
    appMetadata: AppMetadata,
    nowEpochMillis: () -> Long,
    appPreferences: AppPreferences,
    syncManager: OfflineSyncManager,
    assetBaseUrl: String,
    accountRepository: AccountRepository,
) {
    // Tracked separately from the session restore below so a returning user's start destination
    // is never briefly miscomputed as "first run" while this read is still in flight.
    var preferences by remember { mutableStateOf<AppPreferencesSnapshot?>(null) }
    LaunchedEffect(Unit) { preferences = appPreferences.read() }
    val darkTheme = when (preferences?.themeMode ?: ThemeMode.SYSTEM) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    // Registers the network fetcher once, before any AsyncImage composable can call
    // SingletonImageLoader.get() first (which would lock in Coil's plain default loader).
    remember {
        SingletonImageLoader.setSafe {
            ImageLoader.Builder(it).components { add(KtorNetworkFetcherFactory()) }.build()
        }
    }
    TarmoqdaTheme(darkTheme = darkTheme) {
        val sessionViewModel = viewModel { SessionViewModel(repository, invalidationBus, clearUserData) }
        val sessionState = sessionViewModel.state.collectAsStateWithLifecycle().value

        val accountId = sessionViewModel.accountId.collectAsStateWithLifecycle().value
        val loadedPreferences = preferences
        if (sessionState == SessionState.Restoring || loadedPreferences == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@TarmoqdaTheme
        }
        val navController = rememberNavController()
        var deferredRoute by remember { mutableStateOf<Any?>(null) }
        val startDestination = when {
            !loadedPreferences.onboardingComplete -> LanguageSelectionRoute
            sessionState == SessionState.Authenticated -> HomeRoute
            else -> LoginRoute
        }
        LaunchedEffect(sessionState) {
            if (sessionState == SessionState.Expired) {
                navController.navigate(LoginRoute) {
                    popUpTo(0)
                    launchSingleTop = true
                }
            }
        }
        val pendingUri = deepLinkDispatcher.pendingUri.collectAsStateWithLifecycle().value
        LaunchedEffect(pendingUri, sessionState) {
            val uri = pendingUri ?: return@LaunchedEffect
            when (val resolution = resolveDeepLink(uri, sessionState == SessionState.Authenticated)) {
                is DeepLinkResolution.Open -> {
                    deferredRoute = null
                    navController.navigate(resolution.route) { launchSingleTop = true }
                    deepLinkDispatcher.consume(uri)
                }
                is DeepLinkResolution.RequireAuthentication -> {
                    deferredRoute = resolution.route
                    deepLinkDispatcher.consume(uri)
                }
                DeepLinkResolution.Unsupported -> {
                    deferredRoute = null
                    deepLinkDispatcher.consume(uri)
                }
            }
        }
        NavHost(navController = navController, startDestination = startDestination) {
            composable<LanguageSelectionRoute> {
                val viewModel = viewModel { LanguageSelectionViewModel(appPreferences) }
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) {
                    viewModel.events.collect { event ->
                        if (event == LanguageSelectionEvent.Completed) {
                            val destination = if (sessionState == SessionState.Authenticated) HomeRoute else LoginRoute
                            navController.navigate(destination) { popUpTo<LanguageSelectionRoute> { inclusive = true } }
                        }
                    }
                }
                LanguageSelectionScreen(state, viewModel::select, viewModel::confirm)
            }
            composable<LoginRoute> {
                val viewModel = viewModel { LoginViewModel(repository) }
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) {
                    viewModel.events.collect { event ->
                        when (event) {
                            LoginEvent.Authenticated -> {
                                sessionViewModel.onAuthenticated()
                                val destination = deferredRoute ?: HomeRoute
                                deferredRoute = null
                                navController.navigate(destination) { popUpTo<LoginRoute> { inclusive = true } }
                            }
                            LoginEvent.OpenRegistration -> navController.navigate(PhoneEntryRoute)
                            LoginEvent.OpenForgotPassword -> navController.navigate(ForgotPasswordRoute)
                        }
                    }
                }
                LoginScreen(state = state, onAction = viewModel::onAction)
            }
            composable<ForgotPasswordRoute> {
                val viewModel = viewModel { PasswordRecoveryViewModel(repository) }
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) {
                    viewModel.events.collect { event ->
                        if (event == RecoveryEvent.Completed) navController.popBackStack(LoginRoute, inclusive = false)
                    }
                }
                PasswordRecoveryScreen(state, viewModel::onAction, onBack = { navController.popBackStack() })
            }
            composable<PhoneEntryRoute> {
                val viewModel = viewModel { PhoneEntryViewModel(repository) }
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) {
                    viewModel.events.collect { event ->
                        if (event is PhoneEntryEvent.OtpRequested) navController.navigate(OtpRoute(event.phone))
                    }
                }
                PhoneEntryScreen(state, viewModel::onAction, onBack = { navController.popBackStack() })
            }
            composable<OtpRoute> { entry ->
                val route = entry.toRoute<OtpRoute>()
                val viewModel = viewModel { OtpViewModel(route.phone, repository) }
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) {
                    viewModel.events.collect { event ->
                        if (event is OtpEvent.Verified) navController.navigate(RegisterRoute(event.phone))
                    }
                }
                OtpScreen(route.phone, state, viewModel::onAction, onBack = { navController.popBackStack() })
            }
            composable<RegisterRoute> { entry ->
                val route = entry.toRoute<RegisterRoute>()
                val viewModel = viewModel { CreateAccountViewModel(route.phone, repository) }
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) {
                    viewModel.events.collect { event ->
                        if (event == CreateAccountEvent.Authenticated) {
                            sessionViewModel.onAuthenticated()
                            val destination = deferredRoute ?: HomeRoute
                            deferredRoute = null
                            navController.navigate(destination) { popUpTo<LoginRoute> { inclusive = true } }
                        }
                    }
                }
                CreateAccountScreen(state, viewModel::onAction, onBack = { navController.popBackStack() })
            }
            composable<HomeRoute> {
                val viewModel = viewModel { JobSearchViewModel(jobsRepository) { navController.navigate(JobDetailRoute(it)) } }
                val completion = accountId?.let { id -> profileRepository.observe(id).collectAsStateWithLifecycle(ProfileSnapshot(null)).value.profile.completion().percent }
                val recommendations = accountId?.let { id -> viewModel(key = "recommendations-$id") { RecommendedJobsViewModel(id, jobsRepository) } }
                val badges = accountId?.let { id -> viewModel(key = "home-badges-$id") { HomeBadgesViewModel(id, notificationsRepository, messagingRepository) } }
                // Re-runs each time Home re-enters composition, so counts refresh after
                // returning from the notification center or a conversation.
                LaunchedEffect(badges) { badges?.refresh() }
                val badgesState = badges?.state?.collectAsStateWithLifecycle()?.value
                val pendingSyncCount = syncManager.pendingCount.collectAsStateWithLifecycle(0).value
                JobSearchScreen(viewModel.state.collectAsStateWithLifecycle().value, viewModel::onAction, completion, { navController.navigate(ProfileRoute) }, recommendations?.state?.collectAsStateWithLifecycle()?.value, { recommendations?.load() }, { navController.navigate(SavedJobsRoute) }, { navController.navigate(ApplicationsRoute) }, { navController.navigate(InterviewsRoute) }, { navController.navigate(NotificationsRoute) }, { navController.navigate(MessagesRoute) }, { navController.navigate(SettingsRoute) }, unreadNotifications = badgesState?.unreadNotifications ?: 0, unreadMessages = badgesState?.unreadMessages ?: 0, pendingSyncCount = pendingSyncCount)
            }
            composable<ProfileRoute> {
                val id = accountId
                if (id == null) {
                    FoundationScreen()
                } else {
                    val viewModel = viewModel(key = "profile-$id") { ProfileOverviewViewModel(id, profileRepository) }
                    val state = viewModel.state.collectAsStateWithLifecycle().value
                    LaunchedEffect(viewModel) {
                        viewModel.events.collect { event ->
                            when (event) {
                                ProfileOverviewEvent.NavigateBack -> navController.popBackStack()
                                is ProfileOverviewEvent.NavigateToSection -> when (event.section) {
                                    ProfileSection.BASICS -> navController.navigate(ProfileBasicsRoute)
                                    // Summary is a field inside the Basics editor, not a standalone screen.
                                    ProfileSection.SUMMARY -> navController.navigate(ProfileBasicsRoute)
                                    ProfileSection.CONTACT -> navController.navigate(ProfileContactRoute)
                                    ProfileSection.SKILLS -> navController.navigate(ProfileSkillsRoute)
                                    ProfileSection.EXPERIENCE -> navController.navigate(ProfileExperienceRoute)
                                    ProfileSection.EDUCATION -> navController.navigate(ProfileEducationRoute)
                                    ProfileSection.JOB_PREFERENCES -> navController.navigate(ProfileJobPreferenceRoute)
                                }
                            }
                        }
                    }
                    ProfileOverviewScreen(state, viewModel::onAction, assetBaseUrl)
                }
            }
            composable<ProfileBasicsRoute> {
                val id = accountId ?: return@composable
                val viewModel = viewModel(key = "profile-basics-$id") { BasicsEditorViewModel(id, profileRepository) }
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) { viewModel.events.collect { navController.popBackStack() } }
                BasicsEditorScreen(state, viewModel::onAction)
            }
            composable<ProfileContactRoute> {
                val id = accountId ?: return@composable
                val viewModel = viewModel(key = "profile-contact-$id") { ContactEditorViewModel(id, profileRepository) }
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) { viewModel.events.collect { navController.popBackStack() } }
                ContactEditorScreen(state, viewModel::onAction)
            }
            composable<ProfileSkillsRoute> {
                val id = accountId ?: return@composable
                val viewModel = viewModel(key = "profile-skills-$id") { SkillsEditorViewModel(id, profileRepository) }
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) { viewModel.events.collect { navController.popBackStack() } }
                SkillsEditorScreen(state, viewModel::onAction)
            }
            composable<ProfileExperienceRoute> {
                val id = accountId ?: return@composable
                val viewModel = viewModel(key = "profile-experience-$id") { ExperienceEditorViewModel(id, profileRepository) }
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) { viewModel.events.collect { navController.popBackStack() } }
                ExperienceEditorScreen(state, viewModel::onAction)
            }
            composable<ProfileEducationRoute> {
                val id = accountId ?: return@composable
                val viewModel = viewModel(key = "profile-education-$id") { EducationEditorViewModel(id, profileRepository) }
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) { viewModel.events.collect { navController.popBackStack() } }
                EducationEditorScreen(state, viewModel::onAction)
            }
            composable<ProfileJobPreferenceRoute> {
                val id = accountId ?: return@composable
                val viewModel = viewModel(key = "profile-job-preference-$id") { JobPreferenceEditorViewModel(id, profileRepository) }
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) { viewModel.events.collect { navController.popBackStack() } }
                JobPreferenceEditorScreen(state, viewModel::onAction)
            }
            composable<JobDetailRoute> { entry ->
                val route = entry.toRoute<JobDetailRoute>()
                val viewModel = viewModel(key = "job-${route.jobId}") { JobDetailViewModel(route.jobId, jobsRepository) }
                JobDetailScreen(viewModel.state.collectAsStateWithLifecycle().value, viewModel::load, { navController.popBackStack() }, { navController.navigate(CompanyRoute(it)) }) { navController.navigate(ApplyRoute(it.id)) }
            }
            composable<SavedJobsRoute> {
                val id = accountId ?: return@composable
                val viewModel = viewModel(key = "saved-$id") { SavedJobsViewModel(id, jobsRepository) { navController.navigate(JobDetailRoute(it)) } }
                SavedJobsScreen(viewModel.state.collectAsStateWithLifecycle().value, { navController.popBackStack() }, viewModel::retry, viewModel::loadMore, viewModel::open, viewModel::remove)
            }
            composable<CompanyRoute> { entry ->
                val route = entry.toRoute<CompanyRoute>()
                val viewModel = viewModel(key = "company-${route.companyId}") { CompanyViewModel(route.companyId, jobsRepository) }
                CompanyScreen(viewModel.state.collectAsStateWithLifecycle().value, { navController.popBackStack() }, viewModel::load) { navController.navigate(JobDetailRoute(it)) }
            }
            composable<ApplicationsRoute> {
                val id = accountId ?: return@composable
                val viewModel = viewModel(key = "applications-$id") { ApplicationsViewModel(id, applicationsRepository) { navController.navigate(ApplicationDetailRoute(it)) } }
                ApplicationsScreen(viewModel.state.collectAsStateWithLifecycle().value, { navController.popBackStack() }, viewModel::select, viewModel::retry, viewModel::loadMore, viewModel::open)
            }
            composable<ApplicationDetailRoute> { entry ->
                val id = accountId ?: return@composable; val route = entry.toRoute<ApplicationDetailRoute>()
                val viewModel = viewModel(key = "application-$id-${route.applicationId}") { ApplicationDetailViewModel(id, route.applicationId, applicationsRepository) }
                ApplicationDetailScreen(viewModel.state.collectAsStateWithLifecycle().value, { navController.popBackStack() }, viewModel::load, viewModel::requestWithdraw, viewModel::dismissWithdraw, viewModel::confirmWithdraw) { navController.navigate(JobDetailRoute(it)) }
            }
            composable<ApplyRoute> { entry ->
                val id = accountId ?: return@composable; val route = entry.toRoute<ApplyRoute>()
                val jobViewModel = viewModel(key = "apply-job-${route.jobId}") { JobDetailViewModel(route.jobId, jobsRepository) }
                val jobState = jobViewModel.state.collectAsStateWithLifecycle().value
                val job = jobState.job
                val snapshot = profileRepository.observe(id).collectAsStateWithLifecycle(ProfileSnapshot(null)).value
                if (job == null) JobDetailScreen(jobState, jobViewModel::load, { navController.popBackStack() }) else {
                    val applyViewModel = viewModel(key = "apply-$id-${route.jobId}") { ApplyViewModel(id, route.jobId, snapshot.profile != null, job.questions.map { ApplyQuestion(it.text, it.required) }, applicationsRepository) }
                    ApplyScreen(applyViewModel.state.collectAsStateWithLifecycle().value, { navController.popBackStack() }, { navController.navigate(ProfileRoute) }, applyViewModel::answer, applyViewModel::submit, { navController.navigate(ApplicationsRoute) { popUpTo<ApplyRoute> { inclusive = true } } })
                }
            }
            composable<InterviewsRoute> {
                val id = accountId ?: return@composable
                val viewModel = viewModel(key = "interviews-$id") { InterviewsViewModel(id, interviewsRepository) }
                InterviewsScreen(viewModel.state.collectAsStateWithLifecycle().value, nowEpochMillis(), { navController.popBackStack() }, viewModel::load) { navController.navigate(InterviewDetailRoute(it)) }
            }
            composable<InterviewDetailRoute> { entry ->
                val id = accountId ?: return@composable; val route = entry.toRoute<InterviewDetailRoute>()
                val viewModel = viewModel(key = "interviews-$id") { InterviewsViewModel(id, interviewsRepository) }
                val interviewState = viewModel.state.collectAsStateWithLifecycle().value
                val interview = interviewState.items.firstOrNull { it.id == route.interviewId }
                if (interviewState.loading) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() } else InterviewDetailScreen(interview, nowEpochMillis(), { navController.popBackStack() }, externalActions::openWeb, externalActions::call, externalActions::directions, externalActions.canAddCalendar, externalActions::addToCalendar) { navController.navigate(CompanyRoute(it)) }
            }
            composable<NotificationsRoute> {
                val id = accountId ?: return@composable
                val viewModel = viewModel(key = "notifications-$id") { NotificationCenterViewModel(id, notificationsRepository) }
                NotificationCenterScreen(
                    viewModel.state.collectAsStateWithLifecycle().value,
                    { navController.popBackStack() },
                    viewModel::refresh,
                    viewModel::loadMore,
                    viewModel::setUnreadOnly,
                    viewModel::markAllRead,
                    { notification ->
                        if (!notification.read) viewModel.markRead(listOf(notification.id))
                        when (val destination = notification.destination) {
                            is NotificationDestination.Conversation -> navController.navigate(ConversationRoute(destination.id))
                            is NotificationDestination.Job -> navController.navigate(JobDetailRoute(destination.id))
                            is NotificationDestination.Application -> navController.navigate(destination.id?.let(::ApplicationDetailRoute) ?: ApplicationsRoute)
                            is NotificationDestination.Interview -> navController.navigate(destination.id?.let(::InterviewDetailRoute) ?: InterviewsRoute)
                            null -> Unit
                        }
                    },
                    viewModel::delete,
                    viewModel::clearMutationError,
                )
            }
            composable<MessagesRoute> {
                val id = accountId ?: return@composable
                val viewModel = viewModel(key = "messages-$id") { ConversationsViewModel(id, messagingRepository) }
                ConversationsScreen(viewModel.state.collectAsStateWithLifecycle().value, { navController.popBackStack() }, viewModel::refresh, viewModel::showArchived, { navController.navigate(ConversationRoute(it)) }, viewModel::requestArchive, viewModel::cancelArchive, viewModel::confirmArchive, viewModel::clearMutationError)
            }
            composable<ConversationRoute> { entry ->
                val id = accountId ?: return@composable; val route = entry.toRoute<ConversationRoute>()
                val viewModel = viewModel(key = "chat-$id-${route.conversationId}") { ChatViewModel(id, route.conversationId, messagingRepository, nowEpochMillis) }
                ChatScreen(viewModel.state.collectAsStateWithLifecycle().value, { navController.popBackStack() }, viewModel::load, viewModel::draft, viewModel::send, viewModel::retry, viewModel::cancel)
            }
            composable<SettingsRoute> {
                val viewModel = viewModel {
                    SettingsViewModel(appPreferences, accountRepository, onThemeModeChanged = { mode -> preferences = preferences?.copy(themeMode = mode) })
                }
                SettingsScreen(
                    state = viewModel.state.collectAsStateWithLifecycle().value,
                    metadata = appMetadata,
                    capabilities = SettingsCapabilities(),
                    onBack = { navController.popBackStack() },
                    onAction = viewModel::onAction,
                    onOpenPrivacy = { externalActions.openWeb("https://tarmoqda.uz/privacy") },
                    onOpenTerms = { externalActions.openWeb("https://tarmoqda.uz/terms") },
                    onContactSupport = { externalActions.email("support@tarmoqda.uz") },
                    onLogout = {
                        viewModel.onAction(SettingsAction.DismissLogout)
                        sessionViewModel.signOut()
                        navController.navigate(LoginRoute) { popUpTo(0); launchSingleTop = true }
                    },
                )
            }
        }
    }
}
