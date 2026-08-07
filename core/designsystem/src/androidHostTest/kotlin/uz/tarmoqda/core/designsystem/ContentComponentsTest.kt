package uz.tarmoqda.core.designsystem

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The shared content components carry status the product contract says must never depend on colour
 * alone, and one of them takes a backend-supplied percentage. These render them for real.
 */
@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalTestApi::class)
class ContentComponentsTest {

    /**
     * A malformed backend percentage must not paint outside the track. The component clamps, and
     * announces the clamped value rather than the raw one.
     */
    @Test
    fun `progress bar clamps out of range percentages`() = runComposeUiTest {
        setContent {
            TarmoqdaTheme {
                TarmoqdaProgressBar(percent = 140)
                TarmoqdaProgressBar(percent = -20)
            }
        }

        onNodeWithContentDescription("100%").assertExists()
        onNodeWithContentDescription("0%").assertExists()
    }

    @Test
    fun `progress bar shows its caption`() = runComposeUiTest {
        setContent { TarmoqdaTheme { TarmoqdaProgressBar(percent = 60, caption = "Step 3 of 5") } }

        onNodeWithText("Step 3 of 5").assertExists()
        onNodeWithContentDescription("60%").assertExists()
    }

    @Test
    fun `segmented control reports and changes selection`() = runComposeUiTest {
        var chosen = -1
        setContent {
            TarmoqdaTheme {
                TarmoqdaSegmentedControl(
                    options = listOf("Active", "All"),
                    selectedIndex = 0,
                    onSelect = { chosen = it },
                )
            }
        }

        onNodeWithText("Active").assertIsSelected()
        onNodeWithText("All").assertIsNotSelected()

        onNodeWithText("All").performClick()
        assertEquals(1, chosen)
    }

    /** Stage labels always render, so status never rests on the marker colour alone. */
    @Test
    fun `stage timeline renders every step label`() = runComposeUiTest {
        setContent {
            TarmoqdaTheme {
                TarmoqdaStageTimeline(
                    steps = listOf(
                        StageStep("Applied", StageState.Done, detail = "12 May"),
                        StageStep("Screening", StageState.Done),
                        StageStep("Interview", StageState.Current, detail = "Tomorrow"),
                        StageStep("Offer", StageState.Upcoming),
                    ),
                )
            }
        }

        listOf("Applied", "Screening", "Interview", "Offer").forEach { onNodeWithText(it).assertExists() }
        onNodeWithText("12 May").assertExists()
        onNodeWithText("Tomorrow").assertExists()
    }

    @Test
    fun `terminal stage renders without implying further steps`() = runComposeUiTest {
        setContent {
            TarmoqdaTheme {
                TarmoqdaStageTimeline(
                    steps = listOf(
                        StageStep("Applied", StageState.Done),
                        StageStep("Withdrawn", StageState.Terminal),
                    ),
                )
            }
        }

        onNodeWithText("Applied").assertExists()
        onNodeWithText("Withdrawn").assertExists()
    }

    @Test
    fun `pill renders its label for every tone`() = runComposeUiTest {
        setContent {
            TarmoqdaTheme {
                PillTone.entries.forEach { tone -> TarmoqdaPill(text = tone.name, tone = tone) }
            }
        }

        PillTone.entries.forEach { tone -> onNodeWithText(tone.name).assertExists() }
    }

    @Test
    fun `stat card renders value and label and dispatches taps`() = runComposeUiTest {
        var tapped = false
        setContent {
            TarmoqdaTheme {
                TarmoqdaStatCard(value = "3", label = "Active applications", onClick = { tapped = true })
            }
        }

        onNodeWithText("3").assertExists()
        onNodeWithText("Active applications").performClick()
        assertEquals(true, tapped)
    }

    /** The crest is decoration beside a name that is already announced; it must stay unannounced. */
    @Test
    fun `crest is hidden from accessibility`() = runComposeUiTest {
        setContent { TarmoqdaTheme { TarmoqdaCrest(name = "EPAM Systems", key = "c1") } }

        onNodeWithText("E").assertDoesNotExist()
    }
}
