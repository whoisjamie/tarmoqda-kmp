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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.TarmoqdaTextField
import uz.tarmoqda.core.designsystem.premiumBackground
import uz.tarmoqda.core.designsystem.ScreenHeader
import uz.tarmoqda.feature.auth.resources.*

@Composable
fun PhoneEntryScreen(state: PhoneEntryState, onAction: (PhoneEntryAction) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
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
                            isError = state.fieldError != null,
                            supportingText = state.fieldError?.message(),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(stringResource(Res.string.signup_consent), style = MaterialTheme.typography.bodySmall, color = Color.Gray, modifier = Modifier.padding(top = 16.dp))
                    state.submissionError?.let { Text(it.message(), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp)) }
                }
            }
            Spacer(Modifier.height(100.dp))
        }
        
        TarmoqdaButton(
            text = stringResource(Res.string.continue_label),
            onClick = { onAction(PhoneEntryAction.Submit) },
            enabled = !state.isSubmitting,
            loading = state.isSubmitting,
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter)
        )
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
