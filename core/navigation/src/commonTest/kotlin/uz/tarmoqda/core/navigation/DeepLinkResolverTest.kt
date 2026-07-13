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
}
