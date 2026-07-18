package uz.tarmoqda.feature.auth.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.AuthScreenScaffold
import uz.tarmoqda.core.designsystem.TarmoqdaTextField
import uz.tarmoqda.feature.auth.resources.*

@Composable
fun PhoneEntryScreen(state: PhoneEntryState, onAction: (PhoneEntryAction) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    AuthScreenScaffold(
        onBack = onBack,
        modifier = modifier,
        footerText = stringResource(Res.string.continue_label),
        onFooterClick = { onAction(PhoneEntryAction.Submit) },
        footerEnabled = !state.isSubmitting,
        footerLoading = state.isSubmitting,
    ) {
        Text(
            text = stringResource(Res.string.signup_phone_heading),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(Res.string.signup_phone_supporting),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("+998", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 12.dp))
            TarmoqdaTextField(
                value = state.localNumber,
                onValueChange = { onAction(PhoneEntryAction.NumberChanged(it)) },
                label = stringResource(Res.string.phone_label),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                isError = state.fieldError != null || state.phoneAvailability == PhoneAvailability.TAKEN,
                supportingText = state.fieldError?.message() ?: phoneAvailabilityMessage(state.phoneAvailability),
                trailingIcon = phoneAvailabilityIndicator(state.phoneAvailability),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        Text(stringResource(Res.string.signup_consent), style = MaterialTheme.typography.bodySmall, color = Color.Gray, modifier = Modifier.padding(top = 16.dp))
        state.submissionError?.let { Text(it.message(), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp)) }
    }
}



@Composable private fun PhoneEntryError.message() = when (this) {
    PhoneEntryError.REQUIRED -> stringResource(Res.string.error_required)
    PhoneEntryError.INCOMPLETE -> stringResource(Res.string.error_incomplete_phone)
}

@Composable private fun PhoneSubmissionError.message() = when (this) {
    PhoneSubmissionError.ALREADY_REGISTERED -> stringResource(Res.string.error_phone_registered)
    PhoneSubmissionError.OFFLINE -> stringResource(Res.string.error_offline)
    PhoneSubmissionError.RATE_LIMITED -> stringResource(Res.string.error_rate_limited)
    PhoneSubmissionError.SERVER -> stringResource(Res.string.error_server)
}

@Composable private fun phoneAvailabilityMessage(availability: PhoneAvailability): String? = when (availability) {
    PhoneAvailability.TAKEN -> stringResource(Res.string.error_phone_registered)
    PhoneAvailability.AVAILABLE -> stringResource(Res.string.phone_available)
    PhoneAvailability.CHECKING -> stringResource(Res.string.phone_checking)
    PhoneAvailability.IDLE -> null
}

@Composable private fun phoneAvailabilityIndicator(availability: PhoneAvailability): (@Composable () -> Unit)? = when (availability) {
    PhoneAvailability.CHECKING -> { { CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp) } }
    PhoneAvailability.AVAILABLE -> { { Text("✓", color = Color(0xFF059669), fontWeight = FontWeight.Bold) } }
    PhoneAvailability.TAKEN -> { { Text("✕", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) } }
    PhoneAvailability.IDLE -> null
}
