package uz.tarmoqda.core.navigation

import kotlinx.serialization.Serializable

// --- Serializable Navigation Routes ---

/** First-run language selection, shown once before onboarding so later copy is localized. */
@Serializable data object LanguageSelectionRoute

/** Three-slide first-run value proposition, shown after language and before Login. */
@Serializable data object OnboardingRoute

/** Core sign-in landing screen. */
@Serializable data object LoginRoute

/** Onboarding phone registration/identification entry point. */
@Serializable data object PhoneEntryRoute

/** Password recovery screen. */
@Serializable data object ForgotPasswordRoute

/** One-Time Password verification screen. Passes the target [phone] payload. */
@Serializable data class OtpRoute(val phone: String)

/** New account basic registration step. Passes the verified [phone] identifier. */
@Serializable data class RegisterRoute(val phone: String)

/**
 * Personalized dashboard: profile completion, activity counters, next interview, recommendations.
 *
 * Distinct from [JobsRoute] since the redesign — Home answers "what changed since I last opened
 * this?", while Jobs owns intent-driven search. See ADR 0007.
 */
@Serializable data object HomeRoute

/** Job search with filters, sort and pagination. Owns the search surface Home used to host. */
@Serializable data object JobsRoute

/** Shared entry page representing the candidate's recruiter-ready profile dashboard. */
@Serializable data object ProfileRoute

/** Read-only recruiter-facing preview of the candidate's current profile. */
@Serializable data object ProfilePreviewRoute

/** Profile sub-editor for basic name and birthday metrics. */
@Serializable data object ProfileBasicsRoute

/** Profile sub-editor for contact details (email, public URLs). */
@Serializable data object ProfileContactRoute

/** Profile sub-editor for skill badges. */
@Serializable data object ProfileSkillsRoute

/** Profile sub-editor for experience timeline (companies, durations). */
@Serializable data object ProfileExperienceRoute

/** Profile sub-editor for education milestones (universities, degrees). */
@Serializable data object ProfileEducationRoute

/** Profile sub-editor for candidate job preferences (roles, salaries). */
@Serializable data object ProfileJobPreferenceRoute

/** Job details preview screen. Requires a scalar [jobId]. */
@Serializable data class JobDetailRoute(val jobId: String)

/** Saved job listings bookmark tab. */
@Serializable data object SavedJobsRoute

/** Company detail and info profile card. Requires a scalar [companyId]. */
@Serializable data class CompanyRoute(val companyId: String)

/** Public company search/browse tab, opened from Home. */
@Serializable data object CompanySearchRoute

/** Applications list dashboard showing status stages. */
@Serializable data object ApplicationsRoute

/** Application details with historical timeline tracking. Requires a scalar [applicationId]. */
@Serializable data class ApplicationDetailRoute(val applicationId: String)

/** Screening questionnaire application submission screen. Requires a scalar [jobId]. */
@Serializable data class ApplyRoute(val jobId: String)

/** Interviews classifier page (upcoming, past, cancelled). */
@Serializable data object InterviewsRoute

/** Interview details and timezone-safe meeting actions. Requires a scalar [interviewId]. */
@Serializable data class InterviewDetailRoute(val interviewId: String)

/** Paginated push notification history view. */
@Serializable data object NotificationsRoute

/** Chat conversations inbox tab. */
@Serializable data object MessagesRoute

/** General user settings (language selectors, diagnostic tests, account deletion). */
@Serializable data object SettingsRoute

/** Active conversation chat view. Requires a scalar [conversationId]. */
@Serializable data class ConversationRoute(val conversationId: String)

// --- Route Protection Allowlist ---

private val protectedRouteNames = setOf(
    HomeRoute::class.simpleName,
    JobsRoute::class.simpleName,
    ProfileRoute::class.simpleName,
    ProfilePreviewRoute::class.simpleName,
    ProfileBasicsRoute::class.simpleName,
    ProfileContactRoute::class.simpleName,
    ProfileSkillsRoute::class.simpleName,
    ProfileExperienceRoute::class.simpleName,
    ProfileEducationRoute::class.simpleName,
    ProfileJobPreferenceRoute::class.simpleName,
    JobDetailRoute::class.simpleName,
    SavedJobsRoute::class.simpleName,
    CompanyRoute::class.simpleName,
    CompanySearchRoute::class.simpleName,
    ApplicationsRoute::class.simpleName,
    ApplicationDetailRoute::class.simpleName,
    ApplyRoute::class.simpleName,
    InterviewsRoute::class.simpleName,
    InterviewDetailRoute::class.simpleName,
    NotificationsRoute::class.simpleName,
    MessagesRoute::class.simpleName,
    SettingsRoute::class.simpleName,
    ConversationRoute::class.simpleName,
)

/**
 * Checks whether the destination [routeName] requires a valid authenticated session storage state.
 */
fun isProtectedRoute(routeName: String): Boolean = routeName in protectedRouteNames

// --- Bottom navigation ---

/**
 * The five destinations that render the bottom navigation bar, in bar order.
 *
 * Everything else is a pushed screen and hides the bar, so a detail screen never looks like a
 * top-level destination. Notifications and Interviews are deliberately absent: with nine
 * top-level destinations and five slots, they are reached from the Home bell and the Home
 * "next up" card respectively (ADR 0007).
 */
val bottomNavigationRoutes: List<Any> = listOf(
    HomeRoute,
    JobsRoute,
    ApplicationsRoute,
    MessagesRoute,
    SettingsRoute,
)

private val bottomNavigationRouteNames: Set<String?> =
    bottomNavigationRoutes.map { it::class.simpleName }.toSet()

/** True when [routeName] is a tab root and should therefore display the navigation bar. */
fun isBottomNavigationRoute(routeName: String?): Boolean = routeName in bottomNavigationRouteNames

// --- Deep Link Resolution Engine ---

/**
 * Resolution states for raw deep links.
 */
sealed interface DeepLinkResolution {
    /** Target destination can be opened immediately. */
    data class Open(val route: Any) : DeepLinkResolution
    
    /** Target destination requires authentication first; route payload is deferred. */
    data class RequireAuthentication(val route: Any) : DeepLinkResolution
    
    /** The deep link scheme, host, or resource identifier is invalid/unsafe. */
    data object Unsupported : DeepLinkResolution
}

/**
 * Resolves a raw deep-link URI into a typed [DeepLinkResolution].
 *
 * Implements security requirements (Security 13):
 * - Scheme must be `tarmoqda://` or secure host `https://tarmoqda.uz/` / `https://www.tarmoqda.uz/`.
 * - Only allowlisted paths are matched (home, jobs, companies, conversations, notifications, messages, applications, interviews).
 * - Identifiers parsed from paths must be safe (alphanumeric/hyphen/underscore, max 128 characters).
 * - Unauthenticated requests for protected routes are resolved as [DeepLinkResolution.RequireAuthentication].
 */
fun resolveDeepLink(uri: String, authenticated: Boolean): DeepLinkResolution {
    val normalized = uri.trim()
    val path = when {
        normalized.startsWith("tarmoqda://", ignoreCase = true) -> normalized.substringAfter("://")
        normalized.startsWith("https://tarmoqda.uz/", ignoreCase = true) -> normalized.substringAfter("tarmoqda.uz/")
        normalized.startsWith("https://www.tarmoqda.uz/", ignoreCase = true) -> normalized.substringAfter("tarmoqda.uz/")
        else -> return DeepLinkResolution.Unsupported
    }.substringBefore('?').trim('/')

    val parts = path.split('/').filter(String::isNotBlank)
    val route = when {
        parts == listOf("home") -> HomeRoute
        parts == listOf("jobs") -> JobsRoute
        parts.size == 2 && parts[0] == "jobs" && parts[1].isSafeId() -> JobDetailRoute(parts[1])
        parts.size == 2 && parts[0] == "companies" && parts[1].isSafeId() -> CompanyRoute(parts[1])
        parts.size == 2 && parts[0] == "conversations" && parts[1].isSafeId() -> ConversationRoute(parts[1])
        parts == listOf("notifications") -> NotificationsRoute
        parts == listOf("messages") || parts == listOf("conversations") -> MessagesRoute
        parts == listOf("applications") -> ApplicationsRoute
        parts == listOf("interviews") -> InterviewsRoute
        else -> return DeepLinkResolution.Unsupported
    }
    return if (authenticated) DeepLinkResolution.Open(route) else DeepLinkResolution.RequireAuthentication(route)
}

/** Checks that ID parameters contain only safe characters and do not exceed length limits. */
private fun String.isSafeId(): Boolean = length in 1..128 && all { it.isLetterOrDigit() || it == '-' || it == '_' }
