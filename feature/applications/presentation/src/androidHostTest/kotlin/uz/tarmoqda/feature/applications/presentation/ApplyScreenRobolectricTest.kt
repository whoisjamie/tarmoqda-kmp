package uz.tarmoqda.feature.applications.presentation

import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import org.jetbrains.compose.resources.stringResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.feature.applications.resources.Res
import uz.tarmoqda.feature.applications.resources.apply_complete_profile
import uz.tarmoqda.feature.applications.resources.apply_submit
import uz.tarmoqda.feature.applications.resources.apply_submitting
import uz.tarmoqda.feature.applications.resources.apply_success
import uz.tarmoqda.feature.applications.resources.apply_view_status
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalTestApi::class)
class ApplyScreenRobolectricTest {
    @Test
    fun `ineligible state offers to complete the profile instead of a question form`() = runComposeUiTest {
        var profileClicked = false
        lateinit var completeProfileLabel: String
        setContent {
            completeProfileLabel = stringResource(Res.string.apply_complete_profile)
            ApplyScreen(
                state = ApplyState(eligible = false, questions = emptyList()),
                onBack = {},
                onProfile = { profileClicked = true },
                onAnswer = { _, _ -> },
                onSubmit = {},
                onApplications = {},
            )
        }
        onNodeWithText(completeProfileLabel).performClick()
        assertEquals(true, profileClicked)
    }

    @Test
    fun `answering a question forwards its text and value`() = runComposeUiTest {
        var answered: Pair<String, String>? = null
        setContent {
            ApplyScreen(
                state = ApplyState(eligible = true, questions = listOf(ApplyQuestion("Why this role?", required = true))),
                onBack = {},
                onProfile = {},
                onAnswer = { question, answer -> answered = question to answer },
                onSubmit = {},
                onApplications = {},
            )
        }
        onNodeWithText("Why this role? *").performTextInput("Because I'm a great fit")
        assertEquals("Why this role?" to "Because I'm a great fit", answered)
    }

    @Test
    fun `submit is disabled and relabeled while submitting`() = runComposeUiTest {
        var submitted = false
        lateinit var submittingLabel: String
        lateinit var submitLabel: String
        setContent {
            submittingLabel = stringResource(Res.string.apply_submitting)
            submitLabel = stringResource(Res.string.apply_submit)
            ApplyScreen(
                state = ApplyState(eligible = true, questions = emptyList(), submitting = true),
                onBack = {},
                onProfile = {},
                onAnswer = { _, _ -> },
                onSubmit = { submitted = true },
                onApplications = {},
            )
        }
        onNodeWithText(submittingLabel).assertExists()
        onNodeWithText(submitLabel).assertDoesNotExist()
        onNodeWithText(submittingLabel).performClick()
        assertEquals(false, submitted)
    }

    @Test
    fun `submitted state shows the view-status action instead of the question form`() = runComposeUiTest {
        var viewStatusClicked = false
        lateinit var successLabel: String
        lateinit var viewStatusLabel: String
        setContent {
            successLabel = stringResource(Res.string.apply_success)
            viewStatusLabel = stringResource(Res.string.apply_view_status)
            ApplyScreen(
                state = ApplyState(eligible = true, questions = emptyList(), submitted = true),
                onBack = {},
                onProfile = {},
                onAnswer = { _, _ -> },
                onSubmit = {},
                onApplications = { viewStatusClicked = true },
            )
        }
        onNodeWithText(successLabel).assertExists()
        onNodeWithText(viewStatusLabel).performClick()
        assertEquals(true, viewStatusClicked)
    }

    @Test
    fun `a not-found error additionally offers to complete the profile`() = runComposeUiTest {
        var profileClicked = false
        lateinit var completeProfileLabel: String
        setContent {
            completeProfileLabel = stringResource(Res.string.apply_complete_profile)
            ApplyScreen(
                state = ApplyState(eligible = true, questions = emptyList(), error = DataError.Network.NOT_FOUND),
                onBack = {},
                onProfile = { profileClicked = true },
                onAnswer = { _, _ -> },
                onSubmit = {},
                onApplications = {},
            )
        }
        onNodeWithText(completeProfileLabel).performClick()
        assertEquals(true, profileClicked)
    }
}
