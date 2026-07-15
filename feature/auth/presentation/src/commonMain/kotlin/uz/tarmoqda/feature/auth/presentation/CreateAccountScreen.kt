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
import uz.tarmoqda.core.designsystem.ScreenHeader
import uz.tarmoqda.feature.auth.domain.AccountValidationError
import uz.tarmoqda.feature.auth.resources.*

@Composable
fun CreateAccountScreen(state: CreateAccountState, onAction: (CreateAccountAction) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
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
                    AccountField(state.username, { onAction(CreateAccountAction.UsernameChanged(it)) }, Res.string.username_label, state.fieldErrors["username"])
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
            Spacer(Modifier.height(100.dp))
        }
        
        TarmoqdaButton(
            text = stringResource(Res.string.finish_setup),
            onClick = { onAction(CreateAccountAction.Submit) },
            enabled = !state.isSubmitting,
            loading = state.isSubmitting,
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter)
        )
    }
}



@Composable
private fun AccountField(value: String, onChange: (String) -> Unit, label: org.jetbrains.compose.resources.StringResource, error: AccountValidationError?) {
    TarmoqdaTextField(value, onChange, label = stringResource(label), isError = error != null, supportingText = error?.message(), singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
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
