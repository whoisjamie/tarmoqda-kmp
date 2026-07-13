package uz.tarmoqda.core.navigation

import kotlinx.serialization.Serializable

@Serializable data object SplashRoute
@Serializable data object LoginRoute
@Serializable data object PhoneEntryRoute
@Serializable data object ForgotPasswordRoute
@Serializable data class OtpRoute(val phone: String)
@Serializable data class RegisterRoute(val phone: String)
@Serializable data object HomeRoute
@Serializable data object ProfileRoute
@Serializable data object ProfileBasicsRoute
@Serializable data object ProfileContactRoute
@Serializable data object ProfileSkillsRoute
@Serializable data object ProfileExperienceRoute
@Serializable data object ProfileEducationRoute
@Serializable data object ProfileJobPreferenceRoute

@Serializable
data class JobDetailRoute(val jobId: String)
@Serializable data object SavedJobsRoute
@Serializable data class CompanyRoute(val companyId: String)
@Serializable data object ApplicationsRoute
@Serializable data class ApplicationDetailRoute(val applicationId: String)
@Serializable data class ApplyRoute(val jobId: String)
@Serializable data object InterviewsRoute
@Serializable data class InterviewDetailRoute(val interviewId: String)
@Serializable data object NotificationsRoute
@Serializable data object MessagesRoute
@Serializable data object SettingsRoute

@Serializable
data class ConversationRoute(val conversationId: String)

private val protectedRouteNames = setOf(
    HomeRoute::class.simpleName,
    ProfileRoute::class.simpleName,
    ProfileBasicsRoute::class.simpleName,
    ProfileContactRoute::class.simpleName,
    ProfileSkillsRoute::class.simpleName,
    ProfileExperienceRoute::class.simpleName,
    ProfileEducationRoute::class.simpleName,
    ProfileJobPreferenceRoute::class.simpleName,
    JobDetailRoute::class.simpleName,
    SavedJobsRoute::class.simpleName,
    CompanyRoute::class.simpleName,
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

fun isProtectedRoute(routeName: String): Boolean = routeName in protectedRouteNames

sealed interface DeepLinkResolution {
    data class Open(val route: Any) : DeepLinkResolution
    data class RequireAuthentication(val route: Any) : DeepLinkResolution
    data object Unsupported : DeepLinkResolution
}

/** Resolves only known app links. Entity IDs remain scalar and are validated before use. */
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

private fun String.isSafeId(): Boolean = length in 1..128 && all { it.isLetterOrDigit() || it == '-' || it == '_' }
