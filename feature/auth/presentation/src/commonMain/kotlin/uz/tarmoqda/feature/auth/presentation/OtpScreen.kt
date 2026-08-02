package uz.tarmoqda.feature.auth.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.AuthScreenScaffold
import uz.tarmoqda.core.designsystem.TarmoqdaSpacing
import uz.tarmoqda.feature.auth.resources.*

@Composable
fun OtpScreen(
    phone: String,
    state: OtpState,
    onAction: (OtpAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    AuthScreenScaffold(
        onBack = onBack,
        modifier = modifier,
        footerText = stringResource(Res.string.verify_label),
        onFooterClick = { onAction(OtpAction.Verify) },
        footerEnabled = state.canVerify,
        footerLoading = state.isVerifying,
    ) {
        Text(
            text = stringResource(Res.string.otp_heading),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(Res.string.otp_supporting, maskedPhone(phone)),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = TarmoqdaSpacing.xs, bottom = TarmoqdaSpacing.lg),
        )

        Box(
            modifier = Modifier.fillMaxWidth().clickable { focusRequester.requestFocus() },
            contentAlignment = Alignment.Center,
        ) {
            BasicTextField(
                value = state.code,
                onValueChange = { onAction(OtpAction.CodeChanged(it)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth().height(56.dp).focusRequester(focusRequester).alpha(0.01f),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs),
            ) {
                repeat(6) { index ->
                    val character = state.code.getOrNull(index)
                    val active = state.code.length == index
                    val borderColor = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.shapes.small)
                            .border(1.dp, borderColor, MaterialTheme.shapes.small),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = character?.toString().orEmpty(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        state.error?.let { error ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(top = TarmoqdaSpacing.sm),
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(error.message(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(TarmoqdaSpacing.sm))
            }
        }

        Spacer(Modifier.height(TarmoqdaSpacing.md))
        val time = formatOtpTime(state.secondsRemaining)
        TextButton(
            onClick = { onAction(OtpAction.Resend) },
            enabled = state.canResend,
            modifier = Modifier.align(Alignment.End),
        ) {
            Text(
                text = if (state.canResend) stringResource(Res.string.resend_label)
                else stringResource(Res.string.resend_countdown, time),
                style = MaterialTheme.typography.labelLarge,
            )
        }
        LinearProgressIndicator(
            progress = { (state.secondsRemaining / 180f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(4.dp),
            color = MaterialTheme.colorScheme.secondary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }
}

private fun maskedPhone(phone: String): String =
    if (phone.length >= 4) "+${phone.take(3)} •• ••• •• ${phone.takeLast(2)}" else phone

private fun formatOtpTime(seconds: Int): String =
    "${(seconds / 60).toString().padStart(2, '0')}:${(seconds % 60).toString().padStart(2, '0')}"

@Composable
private fun OtpError.message() = when (this) {
    OtpError.INVALID -> stringResource(Res.string.error_invalid_otp)
    OtpError.EXPIRED -> stringResource(Res.string.error_expired_otp)
    OtpError.OFFLINE -> stringResource(Res.string.error_offline)
    OtpError.RATE_LIMITED -> stringResource(Res.string.error_rate_limited)
    OtpError.SERVER -> stringResource(Res.string.error_server)
}
