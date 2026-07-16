package uz.tarmoqda.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.resources.Res
import uz.tarmoqda.resources.app_name
import uz.tarmoqda.resources.foundation_message
import uz.tarmoqda.resources.open_profile

/**
 * Baseline placeholder/landing screen displayed when candidate credentials are being restored
 * or if there is a session error.
 *
 * @param onOpenProfile Optional action trigger to redirect the candidate to the profile setup screen.
 */
@Composable
fun FoundationScreen(onOpenProfile: (() -> Unit)? = null) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(Res.string.app_name), fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Text(stringResource(Res.string.foundation_message), modifier = Modifier.padding(top = 12.dp))
        if (onOpenProfile != null) {
            Button(onClick = onOpenProfile, modifier = Modifier.padding(top = 24.dp)) {
                Text(stringResource(Res.string.open_profile))
            }
        }
    }
}

