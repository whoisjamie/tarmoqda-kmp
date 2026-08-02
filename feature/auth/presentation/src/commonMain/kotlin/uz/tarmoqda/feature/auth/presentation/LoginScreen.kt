package uz.tarmoqda.feature.auth.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.TarmoqdaSpacing
import uz.tarmoqda.core.designsystem.TarmoqdaTextField
import uz.tarmoqda.core.designsystem.premiumBackground
import uz.tarmoqda.feature.auth.resources.Res
import uz.tarmoqda.feature.auth.resources.create_account
import uz.tarmoqda.feature.auth.resources.forgot_password
import uz.tarmoqda.feature.auth.resources.login_heading
import uz.tarmoqda.feature.auth.resources.login_supporting
import uz.tarmoqda.feature.auth.resources.error_invalid_phone
import uz.tarmoqda.feature.auth.resources.error_password_short
import uz.tarmoqda.feature.auth.resources.error_required
import uz.tarmoqda.feature.auth.resources.error_invalid_credentials
import uz.tarmoqda.feature.auth.resources.error_offline
import uz.tarmoqda.feature.auth.resources.error_rate_limited
import uz.tarmoqda.feature.auth.resources.error_server
import uz.tarmoqda.feature.auth.resources.password_label
import uz.tarmoqda.feature.auth.resources.phone_label
import uz.tarmoqda.feature.auth.resources.sign_in

internal const val LOGIN_FORM_SCROLL_TEST_TAG = "login_form_scroll"

@Composable
fun LoginScreen(state: LoginState, onAction: (LoginAction) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .premiumBackground()
            .imePadding()
            .padding(horizontal = TarmoqdaSpacing.lg)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .testTag(LOGIN_FORM_SCROLL_TEST_TAG),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(Modifier.height(TarmoqdaSpacing.xl))
            Text(
                text = "Tarmoqda",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(TarmoqdaSpacing.xl))
            Text(
                text = stringResource(Res.string.login_heading),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(Res.string.login_supporting),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = TarmoqdaSpacing.xs, bottom = TarmoqdaSpacing.lg),
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(TarmoqdaSpacing.lg), horizontalAlignment = Alignment.Start) {
                    TarmoqdaTextField(
                        value = state.phone,
                        onValueChange = { onAction(LoginAction.PhoneChanged(it)) },
                        label = stringResource(Res.string.phone_label),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        isError = state.phoneError != null,
                        supportingText = state.phoneError?.message(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TarmoqdaTextField(
                        value = state.password,
                        onValueChange = { onAction(LoginAction.PasswordChanged(it)) },
                        label = stringResource(Res.string.password_label),
                        visualTransformation = PasswordVisualTransformation(),
                        isError = state.passwordError != null,
                        supportingText = state.passwordError?.message(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(top = TarmoqdaSpacing.sm),
                    )
                    Spacer(Modifier.height(TarmoqdaSpacing.xxs))
                    TextButton(
                        onClick = { onAction(LoginAction.ForgotPassword) },
                        modifier = Modifier
                            .align(Alignment.End)
                            .heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.forgot_password),
                            color = MaterialTheme.colorScheme.secondary,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    state.submissionError?.let {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth().padding(top = TarmoqdaSpacing.sm),
                        ) {
                            Text(it.message(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(TarmoqdaSpacing.sm))
                        }
                    }
                }
            }
            Spacer(Modifier.height(TarmoqdaSpacing.lg))
        }

        Spacer(Modifier.height(TarmoqdaSpacing.sm))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TarmoqdaButton(
                text = stringResource(Res.string.sign_in),
                onClick = { onAction(LoginAction.Submit) },
                enabled = !state.isSubmitting,
                loading = state.isSubmitting,
                modifier = Modifier.fillMaxWidth(),
            )
            TarmoqdaButton(
                text = stringResource(Res.string.create_account),
                onClick = { onAction(LoginAction.Register) },
                secondary = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(TarmoqdaSpacing.md))
        }
    }
}

@Composable
private fun LoginSubmissionError.message(): String = when (this) {
    LoginSubmissionError.INVALID_CREDENTIALS -> stringResource(Res.string.error_invalid_credentials)
    LoginSubmissionError.OFFLINE -> stringResource(Res.string.error_offline)
    LoginSubmissionError.RATE_LIMITED -> stringResource(Res.string.error_rate_limited)
    LoginSubmissionError.SERVER -> stringResource(Res.string.error_server)
}

@Composable
private fun LoginFieldError.message(): String = when (this) {
    LoginFieldError.REQUIRED -> stringResource(Res.string.error_required)
    LoginFieldError.INVALID_PHONE -> stringResource(Res.string.error_invalid_phone)
    LoginFieldError.PASSWORD_TOO_SHORT -> stringResource(Res.string.error_password_short)
}
