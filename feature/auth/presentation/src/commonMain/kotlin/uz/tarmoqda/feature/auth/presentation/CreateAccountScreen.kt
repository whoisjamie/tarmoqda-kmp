package uz.tarmoqda.feature.auth.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.AuthScreenScaffold
import uz.tarmoqda.core.designsystem.TarmoqdaTextField
import uz.tarmoqda.feature.auth.domain.AccountValidationError
import uz.tarmoqda.feature.auth.resources.*

@Composable
fun CreateAccountScreen(state: CreateAccountState, onAction: (CreateAccountAction) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    AuthScreenScaffold(
        onBack = onBack,
        modifier = modifier,
        footerText = stringResource(Res.string.finish_setup),
        onFooterClick = { onAction(CreateAccountAction.Submit) },
        footerEnabled = !state.isSubmitting,
        footerLoading = state.isSubmitting,
    ) {
        Text(
            text = stringResource(Res.string.account_heading),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = stringResource(Res.string.account_supporting),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, bottom = 20.dp)
        )
        AccountField(state.firstName, { onAction(CreateAccountAction.FirstNameChanged(it)) }, Res.string.first_name, state.fieldErrors["firstName"])
        AccountField(state.lastName, { onAction(CreateAccountAction.LastNameChanged(it)) }, Res.string.last_name, state.fieldErrors["lastName"])
        UsernameField(
            value = state.username,
            onChange = { onAction(CreateAccountAction.UsernameChanged(it)) },
            error = state.fieldErrors["username"],
            availability = state.usernameAvailability,
        )
        TarmoqdaTextField(
            value = state.password,
            onValueChange = { onAction(CreateAccountAction.PasswordChanged(it)) },
            label = stringResource(Res.string.password_label),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            isError = state.fieldErrors["password"] != null,
            supportingText = state.fieldErrors["password"]?.message(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        state.submissionError?.let { Text(it.message(), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp)) }
    }
}



@Composable
private fun AccountField(value: String, onChange: (String) -> Unit, label: org.jetbrains.compose.resources.StringResource, error: AccountValidationError?) {
    TarmoqdaTextField(value, onChange, label = stringResource(label), isError = error != null, supportingText = error?.message(), singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
}

@Composable
private fun UsernameField(value: String, onChange: (String) -> Unit, error: AccountValidationError?, availability: UsernameAvailability) {
    val supportingText = when {
        error != null -> error.message()
        availability == UsernameAvailability.TAKEN -> stringResource(Res.string.error_username_taken)
        availability == UsernameAvailability.AVAILABLE -> stringResource(Res.string.username_available)
        availability == UsernameAvailability.CHECKING -> stringResource(Res.string.username_checking)
        else -> null
    }
    TarmoqdaTextField(
        value = value,
        onValueChange = onChange,
        label = stringResource(Res.string.username_label),
        isError = error != null || availability == UsernameAvailability.TAKEN,
        supportingText = supportingText,
        trailingIcon = availabilityIndicator(availability),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
}

@Composable
private fun availabilityIndicator(availability: UsernameAvailability): (@Composable () -> Unit)? = when (availability) {
    UsernameAvailability.CHECKING -> { { CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp) } }
    UsernameAvailability.AVAILABLE -> { { Text("✓", color = Color(0xFF059669), fontWeight = FontWeight.Bold) } }
    UsernameAvailability.TAKEN -> { { Text("✕", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold) } }
    UsernameAvailability.IDLE -> null
}


@Composable private fun AccountValidationError.message() = when (this) {
    AccountValidationError.REQUIRED -> stringResource(Res.string.error_required)
    AccountValidationError.USERNAME_INVALID -> stringResource(Res.string.error_username_invalid)
    AccountValidationError.PASSWORD_TOO_SHORT -> stringResource(Res.string.error_password_short)
}
@Composable private fun CreateAccountError.message() = when (this) {
    CreateAccountError.USERNAME_TAKEN -> stringResource(Res.string.error_username_taken)
    CreateAccountError.OFFLINE -> stringResource(Res.string.error_offline)
    CreateAccountError.RATE_LIMITED -> stringResource(Res.string.error_rate_limited)
    CreateAccountError.SERVER -> stringResource(Res.string.error_account_create)
}
