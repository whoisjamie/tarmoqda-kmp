package uz.tarmoqda.feature.auth.presentation

import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.semantics.SemanticsActions
import org.jetbrains.compose.resources.stringResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import uz.tarmoqda.feature.auth.resources.Res
import uz.tarmoqda.feature.auth.resources.create_account
import uz.tarmoqda.feature.auth.resources.error_invalid_phone
import uz.tarmoqda.feature.auth.resources.forgot_password
import uz.tarmoqda.feature.auth.resources.phone_label
import uz.tarmoqda.feature.auth.resources.sign_in
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalTestApi::class)
class LoginScreenRobolectricTest {
    @Test
    fun `typing in the phone field dispatches PhoneChanged`() = runComposeUiTest {
        val actions = mutableListOf<LoginAction>()
        lateinit var phoneLabel: String
        setContent {
            phoneLabel = stringResource(Res.string.phone_label)
            LoginScreen(state = LoginState(phone = ""), onAction = { actions += it })
        }
        onNodeWithText(phoneLabel).performTextInput("998901234567")
        assertEquals(listOf<LoginAction>(LoginAction.PhoneChanged("998901234567")), actions)
    }

    @Test
    fun `submit button dispatches Submit when not submitting`() = runComposeUiTest {
        val actions = mutableListOf<LoginAction>()
        lateinit var signInLabel: String
        setContent {
            signInLabel = stringResource(Res.string.sign_in)
            LoginScreen(state = LoginState(), onAction = { actions += it })
        }
        onNodeWithText(signInLabel).performClick()
        assertEquals(listOf<LoginAction>(LoginAction.Submit), actions)
    }

    @Test
    fun `submitting state keeps context and disables submission`() = runComposeUiTest {
        val actions = mutableListOf<LoginAction>()
        lateinit var signInLabel: String
        setContent {
            signInLabel = stringResource(Res.string.sign_in)
            LoginScreen(state = LoginState(isSubmitting = true), onAction = { actions += it })
        }
        onNodeWithText(signInLabel).assertExists().assertIsNotEnabled().performClick()
        assertEquals(emptyList<LoginAction>(), actions)
    }

    @Test
    fun `a field error renders its message below the field`() = runComposeUiTest {
        lateinit var errorMessage: String
        setContent {
            errorMessage = stringResource(Res.string.error_invalid_phone)
            LoginScreen(state = LoginState(phoneError = LoginFieldError.INVALID_PHONE), onAction = {})
        }
        onNodeWithText(errorMessage).assertExists()
    }

    @Test
    fun `forgot password and create account dispatch their actions`() = runComposeUiTest {
        val actions = mutableListOf<LoginAction>()
        lateinit var forgotLabel: String
        lateinit var createAccountLabel: String
        setContent {
            forgotLabel = stringResource(Res.string.forgot_password)
            createAccountLabel = stringResource(Res.string.create_account)
            LoginScreen(state = LoginState(), onAction = { actions += it })
        }
        onNodeWithTag(LOGIN_FORM_SCROLL_TEST_TAG).performTouchInput { swipeUp() }
        onNodeWithText(forgotLabel)
            .assertIsDisplayed()
            .assertHasClickAction()
            .performSemanticsAction(SemanticsActions.OnClick)
        onNodeWithText(createAccountLabel).performClick()
        assertEquals(listOf(LoginAction.ForgotPassword, LoginAction.Register), actions)
    }
}
