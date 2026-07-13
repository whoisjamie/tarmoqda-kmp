package uz.tarmoqda.feature.auth.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.feature.auth.resources.*

@Composable
fun PhoneEntryScreen(state: PhoneEntryState, onAction: (PhoneEntryAction) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(Res.string.signup_phone_heading), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(stringResource(Res.string.signup_phone_supporting), modifier = Modifier.padding(top = 8.dp, bottom = 24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("+998", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 12.dp))
            OutlinedTextField(
                value = state.localNumber,
                onValueChange = { onAction(PhoneEntryAction.NumberChanged(it)) },
                label = { Text(stringResource(Res.string.phone_label)) },
                placeholder = { Text("90 123 45 67") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                isError = state.fieldError != null,
                supportingText = state.fieldError?.let { { Text(it.message()) } },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        Text(stringResource(Res.string.signup_consent), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 16.dp))
        state.submissionError?.let { Text(it.message(), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp)) }
        Button(
            onClick = { onAction(PhoneEntryAction.Submit) },
            enabled = !state.isSubmitting,
            modifier = Modifier.fillMaxWidth().height(52.dp).padding(top = 16.dp),
        ) { Text(stringResource(Res.string.continue_label)) }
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
