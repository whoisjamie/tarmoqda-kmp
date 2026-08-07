package uz.tarmoqda.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.v2.runComposeUiTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * Skeletons and empty states are what a user sees before any real content exists, so both have
 * accessibility obligations the visual design cannot show: the skeletons must stay silent, and the
 * empty state must read as a message rather than as a decorative circle.
 */
@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalTestApi::class)
class LoadingAndEmptyStateTest {

    /**
     * Placeholders describe nothing. If they leaked into the semantics tree a screen reader would
     * announce a row of meaningless blocks while the screen is still loading.
     */
    @Test
    fun `skeletons are invisible to accessibility`() = runComposeUiTest {
        setContent { TarmoqdaTheme { TarmoqdaListSkeleton(count = 3) } }

        val tree = onRoot().printToString()
        assertFalse(tree.contains("ContentDescription"), tree)
        assertFalse(tree.contains("Text = "), tree)
    }

    @Test
    fun `empty state shows its heading and guidance`() = runComposeUiTest {
        setContent {
            TarmoqdaTheme {
                TarmoqdaEmptyState(
                    icon = TarmoqdaIcons.Briefcase,
                    title = "No jobs found",
                    description = "Try a broader search.",
                )
            }
        }

        onNodeWithText("No jobs found").assertExists()
        onNodeWithText("Try a broader search.").assertExists()
    }

    @Test
    fun `empty state action is reachable`() = runComposeUiTest {
        var clicks = 0
        setContent {
            TarmoqdaTheme {
                Column {
                    TarmoqdaEmptyState(
                        icon = TarmoqdaIcons.Bell,
                        title = "You are all caught up",
                        action = { TarmoqdaButton(text = "Refresh", onClick = { clicks += 1 }) },
                    )
                }
            }
        }

        onNodeWithText("Refresh").performClick()
        assertEquals(1, clicks)
    }
}
