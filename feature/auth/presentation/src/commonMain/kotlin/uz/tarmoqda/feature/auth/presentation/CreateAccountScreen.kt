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
import uz.tarmoqda.feature.auth.domain.AccountValidationError
import uz.tarmoqda.feature.auth.resources.*

@Composable
fun CreateAccountScreen(state: CreateAccountState, onAction: (CreateAccountAction) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text(stringResource(Res.string.account_heading), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(stringResource(Res.string.account_supporting), modifier = Modifier.padding(top = 8.dp, bottom = 20.dp))
        AccountField(state.firstName, { onAction(CreateAccountAction.FirstNameChanged(it)) }, Res.string.first_name, state.fieldErrors["firstName"])
        AccountField(state.lastName, { onAction(CreateAccountAction.LastNameChanged(it)) }, Res.string.last_name, state.fieldErrors["lastName"])
        AccountField(state.username, { onAction(CreateAccountAction.UsernameChanged(it)) }, Res.string.username_label, state.fieldErrors["username"])
        OutlinedTextField(
            value = state.password,
            onValueChange = { onAction(CreateAccountAction.PasswordChanged(it)) },
            label = { Text(stringResource(Res.string.password_label)) },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            isError = state.fieldErrors["password"] != null,
            supportingText = state.fieldErrors["password"]?.let { { Text(it.message()) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        state.submissionError?.let { Text(it.message(), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp)) }
        Button(onClick = { onAction(CreateAccountAction.Submit) }, enabled = !state.isSubmitting, modifier = Modifier.fillMaxWidth().height(52.dp).padding(top = 16.dp)) {
            Text(stringResource(Res.string.finish_setup))
        }
    }
}

@Composable
private fun AccountField(value: String, onChange: (String) -> Unit, label: org.jetbrains.compose.resources.StringResource, error: AccountValidationError?) {
    OutlinedTextField(value, onChange, label = { Text(stringResource(label)) }, isError = error != null, supportingText = error?.let { { Text(it.message()) } }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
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
