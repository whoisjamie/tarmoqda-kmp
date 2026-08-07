package uz.tarmoqda.core.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The navigation bar belongs to tab roots only.
 *
 * A pushed screen showing the bar would read as a top-level destination and let the user swap tabs
 * mid-task (part-way through an application, say) with no way back to what they were doing.
 */
class BottomNavigationRoutesTest {

    @Test
    fun barShowsOnEveryTabRoot() {
        bottomNavigationRoutes.forEach { route ->
            assertTrue(
                isBottomNavigationRoute(route::class.simpleName),
                "${route::class.simpleName} is declared a tab root but would not render the bar.",
            )
        }
    }

    @Test
    fun barIsHiddenOnPushedAndPreAuthScreens() {
        listOf(
            JobDetailRoute::class.simpleName,
            ApplyRoute::class.simpleName,
            ApplicationDetailRoute::class.simpleName,
            ConversationRoute::class.simpleName,
            NotificationsRoute::class.simpleName,
            InterviewsRoute::class.simpleName,
            InterviewDetailRoute::class.simpleName,
            ProfileRoute::class.simpleName,
            SavedJobsRoute::class.simpleName,
            CompanyRoute::class.simpleName,
            CompanySearchRoute::class.simpleName,
            LoginRoute::class.simpleName,
            LanguageSelectionRoute::class.simpleName,
            OnboardingRoute::class.simpleName,
        ).forEach { name ->
            assertFalse(isBottomNavigationRoute(name), "$name must not render the navigation bar.")
        }
    }

    @Test
    fun barHasFiveDestinationsInDeclaredOrder() {
        assertEquals(
            listOf("HomeRoute", "JobsRoute", "ApplicationsRoute", "MessagesRoute", "SettingsRoute"),
            bottomNavigationRoutes.map { it::class.simpleName },
        )
    }

    @Test
    fun unknownAndMissingRouteNamesHideTheBar() {
        assertFalse(isBottomNavigationRoute(null))
        assertFalse(isBottomNavigationRoute(""))
        assertFalse(isBottomNavigationRoute("SomeRouteThatDoesNotExist"))
    }

    /** Every tab root is behind the session guard; the bar must never appear signed out. */
    @Test
    fun everyTabRootIsProtected() {
        bottomNavigationRoutes.forEach { route ->
            val name = route::class.simpleName
            assertTrue(name != null && isProtectedRoute(name), "$name must require a session.")
        }
    }
}
