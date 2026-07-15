package uz.tarmoqda.feature.auth.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.premiumBackground
import uz.tarmoqda.core.designsystem.ScreenHeader
import uz.tarmoqda.feature.auth.resources.*

@Composable
fun OtpScreen(phone: String, state: OtpState, onAction: (OtpAction) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val focusRequester = remember { FocusRequester() }
    
    Column(
        modifier = modifier.fillMaxSize().premiumBackground().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Back navigation header
        ScreenHeader(title = "", onBack = onBack, modifier = Modifier.align(Alignment.Start))
        
        Spacer(Modifier.height(16.dp))
        
        // Branded Logo Card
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
        
        // Main Premium Form Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(Res.string.otp_heading),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                
                Text(
                    text = stringResource(Res.string.otp_supporting, maskedPhone(phone)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp, bottom = 28.dp)
                )
                
                // Custom 6-digit OTP code cells
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { focusRequester.requestFocus() },
                    contentAlignment = Alignment.Center
                ) {
                    // Hidden BasicTextField that receives inputs
                    BasicTextField(
                        value = state.code,
                        onValueChange = { onAction(OtpAction.CodeChanged(it)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .focusRequester(focusRequester)
                            .alpha(0.01f)
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        for (i in 0 until 6) {
                            val char = state.code.getOrNull(i)
                            val isFocused = state.code.length == i
                            val cellBgColor = if (isFocused) Color(0xFFF1F5F9) else Color(0xFFF8FAFC)
                            val cellBorderColor = if (isFocused) Color(0xFF0F2C59) else Color(0xFFE2E8F0)
                            
                            Box(
                                modifier = Modifier
                                    .size(width = 44.dp, height = 54.dp)
                                    .background(cellBgColor, RoundedCornerShape(12.dp))
                                    .border(width = 1.dp, color = cellBorderColor, shape = RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = char?.toString() ?: "",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F2C59)
                                )
                                if (isFocused) {
                                    // Soft indicator cursor
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height(20.dp)
                                            .background(Color(0xFF0F2C59))
                                    )
                                }
                            }
                        }
                    }
                }
                
                // Error display if present
                state.error?.let {
                    Text(
                        text = it.message(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                
                Spacer(Modifier.height(24.dp))
                
                // Links row: Resend and Help
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { onAction(OtpAction.Resend) },
                        enabled = state.canResend
                    ) {
                        Text(
                            text = stringResource(Res.string.resend_label),
                            fontWeight = FontWeight.Bold,
                            color = if (state.canResend) Color(0xFF0F2C59) else Color.Gray
                        )
                    }
                    
                    TextButton(onClick = {}) {
                        Text(
                            text = "Need Help?",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F2C59)
                        )
                    }
                }
                
                Spacer(Modifier.height(20.dp))
                
                // Premium Linear Countdown Progress Slider
                val totalDuration = 180f
                val progress = (state.secondsRemaining / totalDuration).coerceIn(0f, 1f)
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFF1F5F9))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF34D399), Color(0xFF059669)) // Premium Green gradient
                                )
                            )
                    )
                }
                
                Text(
                    text = "${state.secondsRemaining}s remaining",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
        
        Spacer(Modifier.height(28.dp))
        
        // Large action verify button under the card
        TarmoqdaButton(
            text = stringResource(Res.string.verify_label),
            onClick = { onAction(OtpAction.Verify) },
            enabled = state.canVerify,
            loading = state.isVerifying,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun maskedPhone(phone: String): String = if (phone.length >= 4) "+${phone.take(3)} •• ••• •• ${phone.takeLast(2)}" else phone

@Composable
private fun OtpError.message() = when (this) {
    OtpError.INVALID -> stringResource(Res.string.error_invalid_otp)
    OtpError.EXPIRED -> stringResource(Res.string.error_expired_otp)
    OtpError.OFFLINE -> stringResource(Res.string.error_offline)
    OtpError.RATE_LIMITED -> stringResource(Res.string.error_rate_limited)
    OtpError.SERVER -> stringResource(Res.string.error_server)
}

