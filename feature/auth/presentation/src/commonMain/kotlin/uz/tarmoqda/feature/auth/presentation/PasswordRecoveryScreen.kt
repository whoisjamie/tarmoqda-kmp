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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.TarmoqdaTextField
import uz.tarmoqda.core.designsystem.premiumBackground
import uz.tarmoqda.core.designsystem.ScreenHeader
import uz.tarmoqda.feature.auth.resources.*

@Composable
fun PasswordRecoveryScreen(state: PasswordRecoveryState, onAction: (RecoveryAction) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize().premiumBackground().padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ScreenHeader(title = "", onBack = onBack, modifier = Modifier.align(Alignment.Start))
            Spacer(Modifier.height(16.dp))
            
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
                        text = state.heading(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = state.supporting(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp, bottom = 20.dp)
                    )
                    when (state.step) {
                        RecoveryStep.PHONE -> TarmoqdaTextField(
                            value = state.localPhone,
                            onValueChange = { onAction(RecoveryAction.PhoneChanged(it)) },
                            leadingIcon = { Text("+998 ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
                            label = stringResource(Res.string.phone_label),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        RecoveryStep.OTP -> {
                            TarmoqdaTextField(
                                value = state.otp,
                                onValueChange = { onAction(RecoveryAction.OtpChanged(it)) },
                                label = stringResource(Res.string.otp_label),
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
                }
            }
            Spacer(Modifier.height(100.dp))
        }
        
        TarmoqdaButton(
            text = if (state.step == RecoveryStep.PASSWORD) stringResource(Res.string.reset_password) else stringResource(Res.string.continue_label),
            onClick = { onAction(RecoveryAction.Continue) },
            enabled = !state.isSubmitting,
            loading = state.isSubmitting,
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter)
        )
    }
}



@Composable
private fun RecoveryPasswordField(value: String, onChange: (String) -> Unit, label: org.jetbrains.compose.resources.StringResource) {
    TarmoqdaTextField(value, onChange, label = stringResource(label), visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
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
