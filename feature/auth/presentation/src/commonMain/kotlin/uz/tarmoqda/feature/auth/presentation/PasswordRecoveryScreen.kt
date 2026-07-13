package uz.tarmoqda.feature.auth.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.feature.auth.resources.*

@Composable
fun PasswordRecoveryScreen(state: PasswordRecoveryState, onAction: (RecoveryAction) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text(state.heading(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(state.supporting(), modifier = Modifier.padding(top = 8.dp, bottom = 20.dp))
        when (state.step) {
            RecoveryStep.PHONE -> OutlinedTextField(
                value = state.localPhone,
                onValueChange = { onAction(RecoveryAction.PhoneChanged(it)) },
                prefix = { Text("+998 ") },
                label = { Text(stringResource(Res.string.phone_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            RecoveryStep.OTP -> {
                OutlinedTextField(
                    value = state.otp,
                    onValueChange = { onAction(RecoveryAction.OtpChanged(it)) },
                    label = { Text(stringResource(Res.string.otp_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = { onAction(RecoveryAction.Resend) }, enabled = state.canResend, modifier = Modifier.fillMaxWidth()) {
                    Text(if (state.secondsRemaining > 0) stringResource(Res.string.resend_countdown, formatRecoveryTime(state.secondsRemaining)) else stringResource(Res.string.resend_label))
                }
            }
            RecoveryStep.PASSWORD -> {
                RecoveryPasswordField(state.password, { onAction(RecoveryAction.PasswordChanged(it)) }, Res.string.new_password)
                RecoveryPasswordField(state.confirmPassword, { onAction(RecoveryAction.ConfirmPasswordChanged(it)) }, Res.string.confirm_password)
            }
        }
        state.error?.let { Text(it.message(), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp)) }
        Button(onClick = { onAction(RecoveryAction.Continue) }, enabled = !state.isSubmitting, modifier = Modifier.fillMaxWidth().height(52.dp).padding(top = 16.dp)) {
            Text(if (state.step == RecoveryStep.PASSWORD) stringResource(Res.string.reset_password) else stringResource(Res.string.continue_label))
        }
    }
}

@Composable private fun RecoveryPasswordField(value: String, onChange: (String) -> Unit, label: org.jetbrains.compose.resources.StringResource) {
    OutlinedTextField(value, onChange, label = { Text(stringResource(label)) }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
}
@Composable private fun PasswordRecoveryState.heading() = stringResource(when (step) { RecoveryStep.PHONE -> Res.string.recovery_phone_heading; RecoveryStep.OTP -> Res.string.recovery_otp_heading; RecoveryStep.PASSWORD -> Res.string.recovery_password_heading })
@Composable private fun PasswordRecoveryState.supporting() = stringResource(when (step) { RecoveryStep.PHONE -> Res.string.recovery_phone_supporting; RecoveryStep.OTP -> Res.string.recovery_otp_supporting; RecoveryStep.PASSWORD -> Res.string.recovery_password_supporting })
private fun formatRecoveryTime(seconds: Int) = "${(seconds / 60).toString().padStart(2, '0')}:${(seconds % 60).toString().padStart(2, '0')}"
@Composable private fun RecoveryError.message() = when (this) {
    RecoveryError.REQUIRED -> stringResource(Res.string.error_required)
    RecoveryError.PHONE_INVALID -> stringResource(Res.string.error_incomplete_phone)
    RecoveryError.OTP_INVALID -> stringResource(Res.string.error_invalid_otp)
    RecoveryError.OTP_EXPIRED -> stringResource(Res.string.error_expired_otp)
    RecoveryError.PASSWORD_SHORT -> stringResource(Res.string.error_password_short)
    RecoveryError.PASSWORD_MISMATCH -> stringResource(Res.string.error_password_mismatch)
    RecoveryError.OFFLINE -> stringResource(Res.string.error_offline)
    RecoveryError.RATE_LIMITED -> stringResource(Res.string.error_rate_limited)
    RecoveryError.SERVER -> stringResource(Res.string.error_recovery)
}
