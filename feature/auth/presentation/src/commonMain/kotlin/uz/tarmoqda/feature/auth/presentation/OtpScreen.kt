package uz.tarmoqda.feature.auth.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.feature.auth.resources.*

@Composable
fun OtpScreen(phone: String, state: OtpState, onAction: (OtpAction) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(Res.string.otp_heading), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(stringResource(Res.string.otp_supporting, maskedPhone(phone)), modifier = Modifier.padding(top = 8.dp, bottom = 24.dp))
        OutlinedTextField(
            value = state.code,
            onValueChange = { onAction(OtpAction.CodeChanged(it)) },
            label = { Text(stringResource(Res.string.otp_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            isError = state.error != null,
            supportingText = state.error?.let { { Text(it.message()) } },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { onAction(OtpAction.Verify) },
            enabled = state.canVerify,
            modifier = Modifier.fillMaxWidth().height(52.dp).padding(top = 16.dp),
        ) { Text(stringResource(Res.string.verify_label)) }
        TextButton(onClick = { onAction(OtpAction.Resend) }, enabled = state.canResend, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.secondsRemaining > 0) stringResource(Res.string.resend_countdown, formatCountdown(state.secondsRemaining)) else stringResource(Res.string.resend_label))
        }
    }
}

private fun maskedPhone(phone: String): String = if (phone.length >= 4) "+${phone.take(3)} •• ••• •• ${phone.takeLast(2)}" else phone
private fun formatCountdown(seconds: Int) = "${(seconds / 60).toString().padStart(2, '0')}:${(seconds % 60).toString().padStart(2, '0')}"

@Composable private fun OtpError.message() = when (this) {
    OtpError.INVALID -> stringResource(Res.string.error_invalid_otp)
    OtpError.EXPIRED -> stringResource(Res.string.error_expired_otp)
    OtpError.OFFLINE -> stringResource(Res.string.error_offline)
    OtpError.RATE_LIMITED -> stringResource(Res.string.error_rate_limited)
    OtpError.SERVER -> stringResource(Res.string.error_server)
}
