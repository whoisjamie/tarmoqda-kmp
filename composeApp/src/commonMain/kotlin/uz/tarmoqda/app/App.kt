package uz.tarmoqda.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.navigation.NavBackStackEntry
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import uz.tarmoqda.core.common.CrashReporter
import uz.tarmoqda.core.navigation.HomeRoute
import uz.tarmoqda.core.navigation.JobsRoute
import uz.tarmoqda.core.navigation.OnboardingRoute
import uz.tarmoqda.core.navigation.isBottomNavigationRoute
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
import uz.tarmoqda.core.navigation.CompanySearchRoute
import uz.tarmoqda.core.navigation.ApplicationsRoute
import uz.tarmoqda.core.navigation.ApplicationDetailRoute
import uz.tarmoqda.core.navigation.ApplyRoute
import uz.tarmoqda.core.navigation.InterviewsRoute
import uz.tarmoqda.core.navigation.InterviewDetailRoute
import uz.tarmoqda.core.navigation.NotificationsRoute
import uz.tarmoqda.core.navigation.MessagesRoute
import uz.tarmoqda.core.navigation.ProfileRoute
import uz.tarmoqda.core.navigation.ProfilePreviewRoute
import uz.tarmoqda.core.navigation.SettingsRoute
import uz.tarmoqda.core.navigation.ProfileBasicsRoute
import uz.tarmoqda.core.navigation.ProfileContactRoute
import uz.tarmoqda.core.navigation.ProfileSkillsRoute
import uz.tarmoqda.core.navigation.ProfileExperienceRoute
import uz.tarmoqda.core.navigation.ProfileEducationRoute
import uz.tarmoqda.core.navigation.ProfileJobPreferenceRoute
import uz.tarmoqda.core.navigation.resolveDeepLink
import uz.tarmoqda.core.designsystem.BottomNavItem
import uz.tarmoqda.core.designsystem.TarmoqdaBottomBar
import uz.tarmoqda.core.designsystem.TarmoqdaIcons
import uz.tarmoqda.core.designsystem.TarmoqdaTheme
import uz.tarmoqda.core.designsystem.rememberTarmoqdaHaptics
import uz.tarmoqda.resources.Res
import uz.tarmoqda.resources.tab_applications
import uz.tarmoqda.resources.tab_home
import uz.tarmoqda.resources.tab_jobs
import uz.tarmoqda.resources.tab_messages
import uz.tarmoqda.resources.tab_settings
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
import uz.tarmoqda.core.preferences.AppPreferences
import uz.tarmoqda.core.preferences.AppPreferencesSnapshot
import uz.tarmoqda.core.preferences.ThemeMode
import uz.tarmoqda.core.database.OfflineSyncManager
import uz.tarmoqda.core.database.UserDataCleaner
import uz.tarmoqda.core.network.ApiEnvironment
import uz.tarmoqda.core.platform.currentEpochMillis
import uz.tarmoqda.core.platform.observeConnectivity
import uz.tarmoqda.feature.profile.domain.ProfileRepository
import uz.tarmoqda.feature.profile.presentation.ProfileOverviewScreen
import uz.tarmoqda.feature.profile.presentation.ProfilePreviewScreen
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
import uz.tarmoqda.feature.jobs.presentation.JobSearchScreen
import uz.tarmoqda.feature.jobs.presentation.JobSearchViewModel
import uz.tarmoqda.feature.jobs.presentation.JobDetailScreen
import uz.tarmoqda.feature.jobs.presentation.JobDetailViewModel
import uz.tarmoqda.feature.jobs.presentation.RecommendedJobsViewModel
import uz.tarmoqda.feature.jobs.presentation.SavedJobsViewModel
import uz.tarmoqda.feature.jobs.presentation.SavedJobsScreen
import uz.tarmoqda.feature.jobs.presentation.CompanyViewModel
import uz.tarmoqda.feature.jobs.presentation.CompanyScreen
import uz.tarmoqda.feature.jobs.presentation.CompanySearchViewModel
import uz.tarmoqda.feature.jobs.presentation.CompanySearchScreen
import uz.tarmoqda.feature.jobs.presentation.ReportViewModel
import uz.tarmoqda.feature.jobs.domain.ReportTarget
import uz.tarmoqda.feature.applications.presentation.ApplicationsViewModel
import uz.tarmoqda.feature.applications.presentation.ApplicationsScreen
import uz.tarmoqda.feature.applications.presentation.ApplicationDetailViewModel
import uz.tarmoqda.feature.applications.presentation.ApplicationDetailScreen
import uz.tarmoqda.feature.applications.presentation.ApplyQuestion
import uz.tarmoqda.feature.applications.presentation.ApplyViewModel
import uz.tarmoqda.feature.applications.presentation.ApplyScreen
import uz.tarmoqda.feature.interviews.presentation.InterviewsViewModel
import uz.tarmoqda.feature.interviews.presentation.InterviewsScreen
import uz.tarmoqda.feature.interviews.presentation.InterviewDetailScreen
import uz.tarmoqda.core.platform.ExternalActions
import uz.tarmoqda.feature.notifications.domain.NotificationDestination
import uz.tarmoqda.feature.notifications.domain.PushRegistrar
import uz.tarmoqda.feature.notifications.presentation.NotificationCenterViewModel
import uz.tarmoqda.feature.notifications.presentation.NotificationCenterScreen
import uz.tarmoqda.feature.messaging.presentation.ConversationsViewModel
import uz.tarmoqda.feature.messaging.presentation.ConversationsScreen
import uz.tarmoqda.feature.messaging.presentation.ChatViewModel
import uz.tarmoqda.feature.messaging.presentation.ChatScreen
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
 * All dependencies come from the Koin container started by each platform's entry point via
 * `initKoin`: singletons are read with `koinInject`, and every screen's ViewModel is created
 * with `koinViewModel`, passing runtime arguments (account/route IDs, navigation callbacks)
 * through Koin parameters.
 */
@Composable
fun App(
    onRequestNotificationPermission: () -> Unit = {},
    onAppearanceResolved: (darkTheme: Boolean) -> Unit = {},
) {
    val appPreferences = koinInject<AppPreferences>()
    val profileRepository = koinInject<ProfileRepository>()
    val syncManager = koinInject<OfflineSyncManager>()
    val externalActions = koinInject<ExternalActions>()
    val appMetadata = koinInject<AppMetadata>()
    val deepLinkDispatcher = koinInject<DeepLinkDispatcher>()
    val userDataCleaner = koinInject<UserDataCleaner>()
    val pushRegistrar = koinInject<PushRegistrar>()
    val crashReporter = koinInject<CrashReporter>()
    val assetBaseUrl = koinInject<ApiEnvironment>().assetBaseUrl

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
    // Drain any persisted legacy mutation rows when connectivity returns. Current user actions
    // remain server-confirmed and are not added to this queue.
    LaunchedEffect(Unit) {
        observeConnectivity().collect { online -> if (online) syncManager.triggerSync() }
    }
    LaunchedEffect(darkTheme) { onAppearanceResolved(darkTheme) }
    TarmoqdaTheme(darkTheme = darkTheme) {
        val sessionViewModel = koinViewModel<SessionViewModel>(parameters = { parametersOf(userDataCleaner::clear, pushRegistrar::clear) })
        val sessionState = sessionViewModel.state.collectAsStateWithLifecycle().value

        val accountId = sessionViewModel.accountId.collectAsStateWithLifecycle().value
        // Best-effort: registers/refreshes the device push token once a session exists, and
        // Token removal is coordinated by SessionViewModel before credentials are cleared.
        // Token rotation (Firebase's onNewToken) is handled separately by the platform messaging
        // service, which re-syncs against whatever account is signed in then.
        LaunchedEffect(accountId) { accountId?.let { pushRegistrar.sync(it) } }
        // Correlates crash reports with the signed-in account; null on sign-out clears it.
        LaunchedEffect(accountId) { crashReporter.identify(accountId) }
        val loadedPreferences = preferences
        if (sessionState == SessionState.Restoring || loadedPreferences == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@TarmoqdaTheme
        }
        val navController = rememberNavController()
        var deferredRoute by remember { mutableStateOf<Any?>(null) }
        // Language and onboarding are tracked separately: applying a language override can restart
        // the Android process mid-first-run, and a single "onboardingComplete" flag could not tell
        // "has not picked a language yet" apart from "picked one, has not seen the slides yet".
        val startDestination = when {
            loadedPreferences.languageCode == null -> LanguageSelectionRoute
            !loadedPreferences.onboardingComplete -> OnboardingRoute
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
        // The bar belongs to the shell rather than to each tab root, so switching tabs never
        // animates it and pushed screens (job detail, chat, editors) drop it automatically.
        val currentRouteName = navController.currentBackStackEntryAsState().value
            ?.destination?.route?.substringAfterLast('.')?.substringBefore('/')
        val summaryForBar = accountId?.let { id ->
            koinViewModel<HomeSummaryViewModel>(key = "home-summary-$id", parameters = { parametersOf(id) })
        }
        val barSummary = summaryForBar?.state?.collectAsStateWithLifecycle()?.value

        // Tab list state is hoisted here rather than owned by each screen so re-tapping the active
        // tab can scroll it back to the top — the platform convention on both iOS and Android — and
        // so each tab keeps its scroll position while the others are off-screen.
        val tabScope = rememberCoroutineScope()
        val tabHaptics = rememberTarmoqdaHaptics()
        val homeListState = rememberLazyListState()
        val jobsListState = rememberLazyListState()
        val applicationsListState = rememberLazyListState()
        val messagesListState = rememberLazyListState()
        val onTabSelected: (Any) -> Unit = { route ->
            val alreadyHere = currentRouteName == (route as Any)::class.simpleName
            if (alreadyHere) {
                val active = when (route) {
                    HomeRoute -> homeListState
                    JobsRoute -> jobsListState
                    ApplicationsRoute -> applicationsListState
                    MessagesRoute -> messagesListState
                    else -> null
                }
                active?.let {
                    // Re-tapping the active tab has no visible navigation, so the tick is the only
                    // signal that the gesture registered.
                    tabHaptics.threshold()
                    tabScope.launch { it.animateScrollToItem(0) }
                }
            } else {
                navController.navigateToTab(route)
            }
        }

        Scaffold(
            // The status-bar inset is applied as *content* padding rather than as a modifier on
            // the Scaffold: padding the Scaffold itself would shrink it away from the top edge and
            // let the window background show through behind the status bar — which reads as a pale
            // strip above a dark app whenever the in-app appearance differs from the system's. This
            // way the Scaffold paints its themed background edge to edge and only the content is
            // inset. The navigation inset is consumed by the bar itself.
            contentWindowInsets = WindowInsets.statusBars,
            bottomBar = {
                if (isBottomNavigationRoute(currentRouteName)) {
                    TarmoqdaBottomBar(
                        items = bottomNavItems(
                            currentRouteName = currentRouteName,
                            unreadMessages = barSummary?.unreadMessages ?: 0,
                            onSelect = onTabSelected,
                        ),
                    )
                }
            },
        ) { scaffoldPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(scaffoldPadding),
            // Two different motions, because the two navigations mean different things. Pushing a
            // detail screen slides in from the trailing edge — the standard "you went deeper"
            // gesture, reversed on back. Switching tabs is lateral, not deeper: sliding there would
            // imply a hierarchy the tabs do not have, and would fight the bar that stays put, so
            // tab roots cross-fade instead.
            enterTransition = { if (isTabSwitch()) tabFadeIn() else pushEnter() },
            exitTransition = { if (isTabSwitch()) tabFadeOut() else pushExit() },
            popEnterTransition = { if (isTabSwitch()) tabFadeIn() else popEnter() },
            popExitTransition = { if (isTabSwitch()) tabFadeOut() else popExit() },
        ) {
            composable<LanguageSelectionRoute> {
                val viewModel = koinViewModel<LanguageSelectionViewModel>()
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) {
                    viewModel.events.collect { event ->
                        if (event == LanguageSelectionEvent.Completed) {
                            navController.navigate(OnboardingRoute) { popUpTo<LanguageSelectionRoute> { inclusive = true } }
                        }
                    }
                }
                LanguageSelectionScreen(state, viewModel::select, viewModel::confirm)
            }
            composable<OnboardingRoute> {
                val viewModel = koinViewModel<OnboardingViewModel>()
                LaunchedEffect(viewModel) {
                    viewModel.events.collect { event ->
                        if (event == LanguageSelectionEvent.Completed) {
                            val destination = if (sessionState == SessionState.Authenticated) HomeRoute else LoginRoute
                            navController.navigate(destination) { popUpTo<OnboardingRoute> { inclusive = true } }
                        }
                    }
                }
                OnboardingScreen(onFinish = viewModel::complete)
            }
            composable<LoginRoute> {
                val viewModel = koinViewModel<LoginViewModel>()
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
                val viewModel = koinViewModel<PasswordRecoveryViewModel>()
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) {
                    viewModel.events.collect { event ->
                        if (event == RecoveryEvent.Completed) navController.popBackStack(LoginRoute, inclusive = false)
                    }
                }
                PasswordRecoveryScreen(state, viewModel::onAction, onBack = { navController.popBackStack() })
            }
            composable<PhoneEntryRoute> {
                val viewModel = koinViewModel<PhoneEntryViewModel>()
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
                val viewModel = koinViewModel<OtpViewModel>(parameters = { parametersOf(route.phone) })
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
                val viewModel = koinViewModel<CreateAccountViewModel>(parameters = { parametersOf(route.phone) })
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
                val completion = accountId?.let { id -> profileRepository.observe(id).collectAsStateWithLifecycle(ProfileSnapshot(null)).value.profile.completion().percent }
                val recommendations = accountId?.let { id -> koinViewModel<RecommendedJobsViewModel>(key = "recommendations-$id", parameters = { parametersOf(id) }) }
                val summary = accountId?.let { id -> koinViewModel<HomeSummaryViewModel>(key = "home-summary-$id", parameters = { parametersOf(id) }) }
                // Re-runs each time Home re-enters composition, so counts refresh after
                // returning from the notification center, a conversation, applications, or interviews.
                LaunchedEffect(summary) { summary?.refresh() }
                val summaryState = summary?.state?.collectAsStateWithLifecycle()?.value
                val pendingSyncCount = syncManager.pendingCount.collectAsStateWithLifecycle(0).value
                val profileForHeader = accountId?.let { id -> profileRepository.observe(id).collectAsStateWithLifecycle(ProfileSnapshot(null)).value.profile }
                HomeDashboardScreen(
                    displayName = listOfNotNull(profileForHeader?.firstName, profileForHeader?.lastName)
                        .filter(String::isNotBlank).joinToString(" ").takeIf(String::isNotBlank),
                    profileCompletionPercent = completion,
                    summary = summaryState ?: HomeSummaryState(),
                    recommended = recommendations?.state?.collectAsStateWithLifecycle()?.value,
                    pendingSyncCount = pendingSyncCount,
                    onOpenSearch = { navController.navigateToTab(JobsRoute) },
                    onOpenProfile = { navController.navigate(ProfileRoute) },
                    onOpenNotifications = { navController.navigate(NotificationsRoute) },
                    onOpenApplications = { navController.navigateToTab(ApplicationsRoute) },
                    onOpenInterviews = { navController.navigate(InterviewsRoute) },
                    onOpenJob = { navController.navigate(JobDetailRoute(it)) },
                    onRetryRecommended = { recommendations?.load() },
                    isRefreshing = summaryState?.isRefreshing == true,
                    onRefresh = {
                        summary?.refresh(visible = true)
                        recommendations?.load()
                    },
                    listState = homeListState,
                )
            }
            composable<JobsRoute> {
                val openJob: (String) -> Unit = { navController.navigate(JobDetailRoute(it)) }
                val viewModel = koinViewModel<JobSearchViewModel>(parameters = { parametersOf(openJob) })
                val summary = accountId?.let { id -> koinViewModel<HomeSummaryViewModel>(key = "home-summary-$id", parameters = { parametersOf(id) }) }
                val summaryState = summary?.state?.collectAsStateWithLifecycle()?.value
                val pendingSyncCount = syncManager.pendingCount.collectAsStateWithLifecycle(0).value
                JobSearchScreen(
                    state = viewModel.state.collectAsStateWithLifecycle().value,
                    onAction = viewModel::onAction,
                    onOpenSaved = { navController.navigate(SavedJobsRoute) },
                    onOpenCompanies = { navController.navigate(CompanySearchRoute) },
                    onOpenNotifications = { navController.navigate(NotificationsRoute) },
                    unreadNotifications = summaryState?.unreadNotifications ?: 0,
                    pendingSyncCount = pendingSyncCount,
                    listState = jobsListState,
                )
            }
            composable<ProfileRoute> {
                val id = accountId
                if (id == null) {
                    FoundationScreen()
                } else {
                    val viewModel = koinViewModel<ProfileOverviewViewModel>(key = "profile-$id", parameters = { parametersOf(id) })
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
                    ProfileOverviewScreen(state, viewModel::onAction, assetBaseUrl) { navController.navigate(ProfilePreviewRoute) }
                }
            }
            composable<ProfilePreviewRoute> {
                val id = accountId ?: return@composable
                val viewModel = koinViewModel<ProfileOverviewViewModel>(key = "profile-$id", parameters = { parametersOf(id) })
                ProfilePreviewScreen(viewModel.state.collectAsStateWithLifecycle().value.snapshot?.profile) { navController.popBackStack() }
            }
            composable<ProfileBasicsRoute> {
                val id = accountId ?: return@composable
                val viewModel = koinViewModel<BasicsEditorViewModel>(key = "profile-basics-$id", parameters = { parametersOf(id, it.savedStateHandle) })
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) { viewModel.events.collect { navController.popBackStack() } }
                BasicsEditorScreen(state, viewModel::onAction)
            }
            composable<ProfileContactRoute> {
                val id = accountId ?: return@composable
                val viewModel = koinViewModel<ContactEditorViewModel>(key = "profile-contact-$id", parameters = { parametersOf(id, it.savedStateHandle) })
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) { viewModel.events.collect { navController.popBackStack() } }
                ContactEditorScreen(state, viewModel::onAction)
            }
            composable<ProfileSkillsRoute> {
                val id = accountId ?: return@composable
                val viewModel = koinViewModel<SkillsEditorViewModel>(key = "profile-skills-$id", parameters = { parametersOf(id, it.savedStateHandle) })
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) { viewModel.events.collect { navController.popBackStack() } }
                SkillsEditorScreen(state, viewModel::onAction)
            }
            composable<ProfileExperienceRoute> {
                val id = accountId ?: return@composable
                val viewModel = koinViewModel<ExperienceEditorViewModel>(key = "profile-experience-$id", parameters = { parametersOf(id, it.savedStateHandle) })
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) { viewModel.events.collect { navController.popBackStack() } }
                ExperienceEditorScreen(state, viewModel::onAction)
            }
            composable<ProfileEducationRoute> {
                val id = accountId ?: return@composable
                val viewModel = koinViewModel<EducationEditorViewModel>(key = "profile-education-$id", parameters = { parametersOf(id, it.savedStateHandle) })
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) { viewModel.events.collect { navController.popBackStack() } }
                EducationEditorScreen(state, viewModel::onAction)
            }
            composable<ProfileJobPreferenceRoute> {
                val id = accountId ?: return@composable
                val viewModel = koinViewModel<JobPreferenceEditorViewModel>(key = "profile-job-preference-$id", parameters = { parametersOf(id, it.savedStateHandle) })
                val state = viewModel.state.collectAsStateWithLifecycle().value
                LaunchedEffect(viewModel) { viewModel.events.collect { navController.popBackStack() } }
                JobPreferenceEditorScreen(state, viewModel::onAction)
            }
            composable<JobDetailRoute> { entry ->
                val route = entry.toRoute<JobDetailRoute>()
                val viewModel = koinViewModel<JobDetailViewModel>(key = "job-${route.jobId}", parameters = { parametersOf(route.jobId) })
                val reportViewModel = koinViewModel<ReportViewModel>(key = "report-job-${route.jobId}", parameters = { parametersOf(ReportTarget.JOB, route.jobId) })
                JobDetailScreen(viewModel.state.collectAsStateWithLifecycle().value, viewModel::load, { navController.popBackStack() }, { navController.navigate(CompanyRoute(it)) }, { navController.navigate(ApplyRoute(it.id)) }, reportViewModel.state.collectAsStateWithLifecycle().value, reportViewModel::onAction)
            }
            composable<SavedJobsRoute> {
                val id = accountId ?: return@composable
                val openJob: (String) -> Unit = { navController.navigate(JobDetailRoute(it)) }
                val viewModel = koinViewModel<SavedJobsViewModel>(key = "saved-$id", parameters = { parametersOf(id, openJob) })
                SavedJobsScreen(viewModel.state.collectAsStateWithLifecycle().value, { navController.popBackStack() }, viewModel::retry, viewModel::loadMore, viewModel::open, viewModel::remove)
            }
            composable<CompanyRoute> { entry ->
                val route = entry.toRoute<CompanyRoute>()
                val viewModel = koinViewModel<CompanyViewModel>(key = "company-${route.companyId}", parameters = { parametersOf(route.companyId) })
                val reportViewModel = koinViewModel<ReportViewModel>(key = "report-company-${route.companyId}", parameters = { parametersOf(ReportTarget.COMPANY, route.companyId) })
                CompanyScreen(viewModel.state.collectAsStateWithLifecycle().value, { navController.popBackStack() }, viewModel::load, { navController.navigate(JobDetailRoute(it)) }, reportViewModel.state.collectAsStateWithLifecycle().value, reportViewModel::onAction)
            }
            composable<CompanySearchRoute> {
                val openCompany: (String) -> Unit = { navController.navigate(CompanyRoute(it)) }
                val viewModel = koinViewModel<CompanySearchViewModel>(parameters = { parametersOf(openCompany) })
                CompanySearchScreen(viewModel.state.collectAsStateWithLifecycle().value, { navController.popBackStack() }, viewModel::onAction)
            }
            composable<ApplicationsRoute> {
                val id = accountId ?: return@composable
                val openDetail: (String) -> Unit = { navController.navigate(ApplicationDetailRoute(it)) }
                val viewModel = koinViewModel<ApplicationsViewModel>(key = "applications-$id", parameters = { parametersOf(id, openDetail) })
                ApplicationsScreen(
                    state = viewModel.state.collectAsStateWithLifecycle().value,
                    onBack = null,
                    onStage = viewModel::select,
                    onRetry = viewModel::retry,
                    onMore = viewModel::loadMore,
                    onOpen = viewModel::open,
                    onRefresh = viewModel::refresh,
                    listState = applicationsListState,
                )
            }
            composable<ApplicationDetailRoute> { entry ->
                val id = accountId ?: return@composable; val route = entry.toRoute<ApplicationDetailRoute>()
                val viewModel = koinViewModel<ApplicationDetailViewModel>(key = "application-$id-${route.applicationId}", parameters = { parametersOf(id, route.applicationId) })
                ApplicationDetailScreen(viewModel.state.collectAsStateWithLifecycle().value, { navController.popBackStack() }, viewModel::load, viewModel::requestWithdraw, viewModel::dismissWithdraw, viewModel::confirmWithdraw) { navController.navigate(JobDetailRoute(it)) }
            }
            composable<ApplyRoute> { entry ->
                val id = accountId ?: return@composable; val route = entry.toRoute<ApplyRoute>()
                val jobViewModel = koinViewModel<JobDetailViewModel>(key = "apply-job-${route.jobId}", parameters = { parametersOf(route.jobId) })
                val jobState = jobViewModel.state.collectAsStateWithLifecycle().value
                val job = jobState.job
                val snapshot = profileRepository.observe(id).collectAsStateWithLifecycle(ProfileSnapshot(null)).value
                if (job == null) JobDetailScreen(jobState, jobViewModel::load, { navController.popBackStack() }) else {
                    val applyViewModel = koinViewModel<ApplyViewModel>(key = "apply-$id-${route.jobId}", parameters = { parametersOf(id, route.jobId, snapshot.profile != null, job.questions.map { ApplyQuestion(it.text, it.required) }, entry.savedStateHandle) })
                    ApplyScreen(applyViewModel.state.collectAsStateWithLifecycle().value, { navController.popBackStack() }, { navController.navigate(ProfileRoute) }, applyViewModel::answer, applyViewModel::submit, { navController.navigateToTab(ApplicationsRoute) })
                }
            }
            composable<InterviewsRoute> {
                val id = accountId ?: return@composable
                val viewModel = koinViewModel<InterviewsViewModel>(key = "interviews-$id", parameters = { parametersOf(id) })
                InterviewsScreen(viewModel.state.collectAsStateWithLifecycle().value, currentEpochMillis(), { navController.popBackStack() }, viewModel::load) { navController.navigate(InterviewDetailRoute(it)) }
            }
            composable<InterviewDetailRoute> { entry ->
                val id = accountId ?: return@composable; val route = entry.toRoute<InterviewDetailRoute>()
                val viewModel = koinViewModel<InterviewsViewModel>(key = "interviews-$id", parameters = { parametersOf(id) })
                val interviewState = viewModel.state.collectAsStateWithLifecycle().value
                val interview = interviewState.items.firstOrNull { it.id == route.interviewId }
                if (interviewState.loading) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() } else InterviewDetailScreen(interview, currentEpochMillis(), { navController.popBackStack() }, externalActions::openWeb, externalActions::call, externalActions::directions, externalActions.canAddCalendar, externalActions::addToCalendar) { navController.navigate(CompanyRoute(it)) }
            }
            composable<NotificationsRoute> {
                val id = accountId ?: return@composable
                LaunchedEffect(Unit) { onRequestNotificationPermission() }
                val viewModel = koinViewModel<NotificationCenterViewModel>(key = "notifications-$id", parameters = { parametersOf(id) })
                NotificationCenterScreen(
                    viewModel.state.collectAsStateWithLifecycle().value,
                    { navController.popBackStack() },
                    viewModel::refresh,
                    viewModel::loadMore,
                    viewModel::setUnreadOnly,
                    viewModel::markAllRead,
                    viewModel::clearRead,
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
                val viewModel = koinViewModel<ConversationsViewModel>(key = "messages-$id", parameters = { parametersOf(id) })
                ConversationsScreen(viewModel.state.collectAsStateWithLifecycle().value, null, viewModel::refresh, viewModel::showArchived, { navController.navigate(ConversationRoute(it)) }, viewModel::requestArchive, viewModel::cancelArchive, viewModel::confirmArchive, viewModel::toggleMute, viewModel::clearMutationError, messagesListState)
            }
            composable<ConversationRoute> { entry ->
                val id = accountId ?: return@composable; val route = entry.toRoute<ConversationRoute>()
                val viewModel = koinViewModel<ChatViewModel>(key = "chat-$id-${route.conversationId}", parameters = { parametersOf(id, route.conversationId) })
                ChatScreen(viewModel.state.collectAsStateWithLifecycle().value, { navController.popBackStack() }, viewModel::load, viewModel::draft, viewModel::send, viewModel::retry, viewModel::cancel, viewModel::loadOlder)
            }
            composable<SettingsRoute> {
                val onThemeModeChanged: (ThemeMode) -> Unit = { mode -> preferences = preferences?.copy(themeMode = mode) }
                // The backend's DELETE /client/me contract is now confirmed (see docs/API_CONTRACTS.md),
                // so this account-scoped session teardown mirrors onLogout below exactly.
                val onAccountDeleted: () -> Unit = {
                    sessionViewModel.signOut()
                    navController.navigate(LoginRoute) { popUpTo(0); launchSingleTop = true }
                }
                val viewModel = koinViewModel<SettingsViewModel>(parameters = { parametersOf(onThemeModeChanged, onAccountDeleted) })
                SettingsScreen(
                    state = viewModel.state.collectAsStateWithLifecycle().value,
                    metadata = appMetadata,
                    capabilities = SettingsCapabilities(accountDeletion = true),
                    onBack = null,
                    onAction = viewModel::onAction,
                    onOpenPrivacy = { externalActions.openWeb("https://tarmoqda.uz/privacy") },
                    onOpenTerms = { externalActions.openWeb("https://tarmoqda.uz/terms") },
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
}

private const val PUSH_DURATION_MILLIS = 280
private const val TAB_FADE_DURATION_MILLIS = 160

/** Route name of a back stack entry, matching the form used by [isBottomNavigationRoute]. */
private fun NavBackStackEntry.routeName(): String? =
    destination.route?.substringAfterLast('.')?.substringBefore('/')

/** True when both sides of the transition are tab roots, i.e. a lateral move rather than a push. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch(): Boolean =
    isBottomNavigationRoute(initialState.routeName()) && isBottomNavigationRoute(targetState.routeName())

private fun AnimatedContentTransitionScope<NavBackStackEntry>.pushEnter() =
    slideIntoContainer(
        AnimatedContentTransitionScope.SlideDirection.Start,
        tween(PUSH_DURATION_MILLIS),
    ) + fadeIn(tween(PUSH_DURATION_MILLIS))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.pushExit() =
    slideOutOfContainer(
        AnimatedContentTransitionScope.SlideDirection.Start,
        tween(PUSH_DURATION_MILLIS),
    ) + fadeOut(tween(PUSH_DURATION_MILLIS))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popEnter() =
    slideIntoContainer(
        AnimatedContentTransitionScope.SlideDirection.End,
        tween(PUSH_DURATION_MILLIS),
    ) + fadeIn(tween(PUSH_DURATION_MILLIS))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popExit() =
    slideOutOfContainer(
        AnimatedContentTransitionScope.SlideDirection.End,
        tween(PUSH_DURATION_MILLIS),
    ) + fadeOut(tween(PUSH_DURATION_MILLIS))

private fun tabFadeIn() = fadeIn(tween(TAB_FADE_DURATION_MILLIS))

private fun tabFadeOut() = fadeOut(tween(TAB_FADE_DURATION_MILLIS))

/**
 * Switches to a tab root the way a tab bar is expected to behave: one entry per tab on the back
 * stack, state preserved per tab, and back from any tab returning to the start destination rather
 * than walking through every tab previously visited.
 */
private fun NavHostController.navigateToTab(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Bar contents, in declaration order from `bottomNavigationRoutes`. */
@Composable
private fun bottomNavItems(
    currentRouteName: String?,
    unreadMessages: Int,
    onSelect: (Any) -> Unit,
): List<BottomNavItem> = listOf(
    BottomNavItem(
        label = stringResource(Res.string.tab_home),
        icon = TarmoqdaIcons.Home,
        selected = currentRouteName == HomeRoute::class.simpleName,
        onSelect = { onSelect(HomeRoute) },
    ),
    BottomNavItem(
        label = stringResource(Res.string.tab_jobs),
        icon = TarmoqdaIcons.Briefcase,
        selected = currentRouteName == JobsRoute::class.simpleName,
        onSelect = { onSelect(JobsRoute) },
    ),
    BottomNavItem(
        label = stringResource(Res.string.tab_applications),
        icon = TarmoqdaIcons.Checklist,
        selected = currentRouteName == ApplicationsRoute::class.simpleName,
        onSelect = { onSelect(ApplicationsRoute) },
    ),
    BottomNavItem(
        label = stringResource(Res.string.tab_messages),
        icon = TarmoqdaIcons.Chat,
        selected = currentRouteName == MessagesRoute::class.simpleName,
        badgeCount = unreadMessages,
        onSelect = { onSelect(MessagesRoute) },
    ),
    BottomNavItem(
        label = stringResource(Res.string.tab_settings),
        icon = TarmoqdaIcons.Gear,
        selected = currentRouteName == SettingsRoute::class.simpleName,
        onSelect = { onSelect(SettingsRoute) },
    ),
)
