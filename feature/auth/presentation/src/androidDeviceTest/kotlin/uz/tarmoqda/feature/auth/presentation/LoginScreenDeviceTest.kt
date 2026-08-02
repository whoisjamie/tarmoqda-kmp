package uz.tarmoqda.feature.auth.presentation

import android.app.Activity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import org.jetbrains.compose.resources.stringResource
import org.junit.Test
import org.junit.runner.RunWith
import uz.tarmoqda.feature.auth.resources.Res
import uz.tarmoqda.feature.auth.resources.create_account
import uz.tarmoqda.feature.auth.resources.error_invalid_phone
import uz.tarmoqda.feature.auth.resources.forgot_password
import uz.tarmoqda.feature.auth.resources.sign_in

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalTestApi::class)
class LoginScreenDeviceTest {
    @Test
    fun textFieldsExposeInputSemanticsAndAccessibleTouchTargets() = runComposeUiTest {
        setContent { LoginScreen(state = LoginState(), onAction = {}) }

        onAllNodes(hasSetTextAction())
            .assertCountEquals(2)
            .apply {
                get(0).assertHeightIsAtLeast(48.dp)
                get(1)
                    .assertHeightIsAtLeast(48.dp)
                    .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
            }
    }

    @Test
    fun actionsExposeLabelsClicksAndAccessibleTouchTargets() = runComposeUiTest {
        lateinit var signIn: String
        lateinit var forgotPassword: String
        lateinit var createAccount: String
        setContent {
            signIn = stringResource(Res.string.sign_in)
            forgotPassword = stringResource(Res.string.forgot_password)
            createAccount = stringResource(Res.string.create_account)
            LoginScreen(state = LoginState(), onAction = {})
        }

        listOf(signIn, forgotPassword, createAccount).forEach { label ->
            onNodeWithText(label)
                .assertHasClickAction()
                .assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun invalidPhoneIsExposedAsFieldErrorSemantics() = runComposeUiTest {
        lateinit var errorMessage: String
        setContent {
            errorMessage = stringResource(Res.string.error_invalid_phone)
            LoginScreen(
                state = LoginState(phoneError = LoginFieldError.INVALID_PHONE),
                onAction = {},
            )
        }

        onAllNodes(hasSetTextAction())[0]
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error))
            .assert(hasText(errorMessage))
        onNodeWithText(errorMessage).assertIsDisplayed()
    }

    @Test
    fun keyboardOpensAndPrimaryActionsRemainVisible() = runComposeUiTest {
        lateinit var signIn: String
        lateinit var createAccount: String
        setContent {
            signIn = stringResource(Res.string.sign_in)
            createAccount = stringResource(Res.string.create_account)
            LoginScreen(state = LoginState(), onAction = {})
        }

        onAllNodes(hasSetTextAction())[0].performClick()
        waitUntil(timeoutMillis = 5_000) { isImeVisible() }

        onNodeWithText(signIn).assertIsDisplayed()
        onNodeWithText(createAccount).assertIsDisplayed()
    }

    private fun isImeVisible(): Boolean {
        var isVisible = false
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val activity = resumedActivity()
            val insets = ViewCompat.getRootWindowInsets(activity.window.decorView)
            isVisible = insets?.isVisible(WindowInsetsCompat.Type.ime()) == true
        }
        return isVisible
    }

    private fun resumedActivity(): Activity =
        ActivityLifecycleMonitorRegistry.getInstance()
            .getActivitiesInStage(Stage.RESUMED)
            .single()
}
