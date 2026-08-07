package uz.tarmoqda.core.designsystem

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The navigation bar is the one control present on every tab root, so a rendering or semantics
 * regression here is felt everywhere. These render it for real rather than only compiling it.
 */
@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalTestApi::class)
class TarmoqdaBottomBarTest {

    private fun items(selectedIndex: Int, unread: Int = 0, onSelect: (String) -> Unit = {}) =
        listOf("Home", "Jobs", "Applications", "Messages", "Settings").mapIndexed { index, label ->
            BottomNavItem(
                label = label,
                icon = TarmoqdaIcons.Home,
                selected = index == selectedIndex,
                badgeCount = if (label == "Messages") unread else 0,
                onSelect = { onSelect(label) },
            )
        }

    @Test
    fun `renders every destination`() = runComposeUiTest {
        setContent { TarmoqdaTheme { TarmoqdaBottomBar(items(selectedIndex = 0)) } }

        listOf("Home", "Jobs", "Applications", "Messages", "Settings").forEach { label ->
            onNodeWithText(label).assertExists()
        }
    }

    /** Selection must be exposed to accessibility services, not only painted. */
    @Test
    fun `only the active destination reports itself as selected`() = runComposeUiTest {
        setContent { TarmoqdaTheme { TarmoqdaBottomBar(items(selectedIndex = 1)) } }

        onNodeWithText("Jobs").assertIsSelected()
        onNodeWithText("Home").assertIsNotSelected()
        onNodeWithText("Settings").assertIsNotSelected()
    }

    @Test
    fun `tapping a destination dispatches that destination`() = runComposeUiTest {
        var chosen: String? = null
        setContent { TarmoqdaTheme { TarmoqdaBottomBar(items(selectedIndex = 0) { chosen = it }) } }

        onNodeWithText("Applications").performClick()

        assertEquals("Applications", chosen)
    }

    /** Re-tapping the current tab still dispatches, so hosts can scroll-to-top on repeat taps. */
    @Test
    fun `tapping the active destination still dispatches`() = runComposeUiTest {
        var chosen: String? = null
        setContent { TarmoqdaTheme { TarmoqdaBottomBar(items(selectedIndex = 0) { chosen = it }) } }

        onNodeWithText("Home").performClick()

        assertEquals("Home", chosen)
    }

    @Test
    fun `unread badge renders without disturbing the label`() = runComposeUiTest {
        setContent { TarmoqdaTheme { TarmoqdaBottomBar(items(selectedIndex = 0, unread = 4)) } }

        onNodeWithText("Messages").assertExists()
    }
}
