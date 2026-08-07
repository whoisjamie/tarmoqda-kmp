package uz.tarmoqda.core.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DeepLinkResolverTest {
    @Test
    fun protectedJobIsDeferredUntilAuthentication() {
        val result = resolveDeepLink("https://tarmoqda.uz/jobs/job_123?source=push", authenticated = false)
        val deferred = assertIs<DeepLinkResolution.RequireAuthentication>(result)
        assertEquals(JobDetailRoute("job_123"), deferred.route)
    }

    @Test
    fun authenticatedConversationOpens() {
        val result = resolveDeepLink("tarmoqda://conversations/chat-7", authenticated = true)
        val open = assertIs<DeepLinkResolution.Open>(result)
        assertEquals(ConversationRoute("chat-7"), open.route)
    }

    @Test
    fun unknownHostsAndUnsafeIdsAreRejected() {
        assertIs<DeepLinkResolution.Unsupported>(resolveDeepLink("https://evil.example/jobs/123", true))
        assertIs<DeepLinkResolution.Unsupported>(resolveDeepLink("tarmoqda://jobs/../../secret", true))
    }

    @Test fun notificationCenterDeepLinkIsProtected() {
        val result = assertIs<DeepLinkResolution.RequireAuthentication>(resolveDeepLink("tarmoqda://notifications", false))
        assertEquals(NotificationsRoute, result.route)
    }

    @Test fun messagesListDeepLinkIsProtected() {
        val result = assertIs<DeepLinkResolution.RequireAuthentication>(resolveDeepLink("tarmoqda://messages", false))
        assertEquals(MessagesRoute, result.route)
    }

    @Test
    fun companyDeepLinkIsResolved() {
        val result = resolveDeepLink("https://tarmoqda.uz/companies/comp-77", authenticated = true)
        val open = assertIs<DeepLinkResolution.Open>(result)
        assertEquals(CompanyRoute("comp-77"), open.route)
    }

    @Test
    fun applicationsListDeepLinkIsProtected() {
        val result = assertIs<DeepLinkResolution.RequireAuthentication>(resolveDeepLink("tarmoqda://applications", false))
        assertEquals(ApplicationsRoute, result.route)
    }

    @Test
    fun interviewsListDeepLinkIsProtected() {
        val result = assertIs<DeepLinkResolution.RequireAuthentication>(resolveDeepLink("tarmoqda://interviews", false))
        assertEquals(InterviewsRoute, result.route)
    }

    @Test
    fun idLengthAndCharactersSafetyBounds() {
        // Safe ID with max allowed length (128 characters)
        val maxLenId = "a".repeat(128)
        val maxResult = resolveDeepLink("tarmoqda://jobs/$maxLenId", authenticated = true)
        val openMax = assertIs<DeepLinkResolution.Open>(maxResult)
        assertEquals(JobDetailRoute(maxLenId), openMax.route)

        // Unsafe ID exceeding max allowed length (129 characters)
        val toolongId = "a".repeat(129)
        assertIs<DeepLinkResolution.Unsupported>(resolveDeepLink("tarmoqda://jobs/$toolongId", authenticated = true))

        // Unsafe ID containing illegal special characters
        assertIs<DeepLinkResolution.Unsupported>(resolveDeepLink("tarmoqda://jobs/job$123", authenticated = true))
        assertIs<DeepLinkResolution.Unsupported>(resolveDeepLink("tarmoqda://jobs/job.123", authenticated = true))
    }

    /**
     * An ID-less `jobs` path opens the job-search tab rather than being rejected.
     *
     * Before the Home/Jobs split (ADR 0007) search had no destination of its own, so this was
     * unsupported; the trailing slash is trimmed, making `jobs/` equivalent to `jobs`.
     */
    @Test
    fun jobsPathWithoutIdOpensSearchTab() {
        val withoutSlash = assertIs<DeepLinkResolution.Open>(resolveDeepLink("tarmoqda://jobs", authenticated = true))
        assertEquals(JobsRoute, withoutSlash.route)

        val withSlash = assertIs<DeepLinkResolution.Open>(resolveDeepLink("tarmoqda://jobs/", authenticated = true))
        assertEquals(JobsRoute, withSlash.route)

        // Still protected: signed out defers rather than opening.
        assertIs<DeepLinkResolution.RequireAuthentication>(resolveDeepLink("tarmoqda://jobs", authenticated = false))
    }
}
