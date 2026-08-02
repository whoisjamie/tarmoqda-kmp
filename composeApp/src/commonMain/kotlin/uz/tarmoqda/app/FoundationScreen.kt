package uz.tarmoqda.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.TarmoqdaSpacing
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
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(TarmoqdaSpacing.lg),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(Res.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(Res.string.foundation_message),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = TarmoqdaSpacing.sm),
            )
            if (onOpenProfile != null) {
                TarmoqdaButton(
                    text = stringResource(Res.string.open_profile),
                    onClick = onOpenProfile,
                    modifier = Modifier.fillMaxWidth().padding(top = TarmoqdaSpacing.lg),
                )
            }
        }
    }
}
