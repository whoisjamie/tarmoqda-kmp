package uz.tarmoqda.feature.auth.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.TarmoqdaButton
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

@Composable
fun LoginScreen(state: LoginState, onAction: (LoginAction) -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize().premiumBackground().padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(32.dp))
            
            // App Logo
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(Color(0xFF0F2C59), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "T",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            
            Spacer(Modifier.height(28.dp))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(Res.string.login_heading),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(Res.string.login_supporting),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 20.dp)
                    )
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
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = { onAction(LoginAction.ForgotPassword) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            text = stringResource(Res.string.forgot_password),
                            color = Color(0xFF0F2C59),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    state.submissionError?.let {
                        Text(it.message(), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp))
                    }
                }
            }
            Spacer(Modifier.height(140.dp))
        }
        
        Column(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TarmoqdaButton(
                text = stringResource(Res.string.sign_in),
                onClick = { onAction(LoginAction.Submit) },
                enabled = !state.isSubmitting,
                loading = state.isSubmitting,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = { onAction(LoginAction.Register) }, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(Res.string.create_account),
                    color = Color(0xFF0F2C59),
                    fontWeight = FontWeight.Bold
                )
            }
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

