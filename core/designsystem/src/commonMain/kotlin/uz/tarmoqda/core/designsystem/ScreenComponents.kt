package uz.tarmoqda.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle

/** Shared back-button + title row used by protected list/detail screens. */
@Composable
fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineMedium,
    trailing: @Composable () -> Unit = {},
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("←") }
            Text(title, style = style, modifier = titleModifier)
        }
        trailing()
    }
}

/** Shared offline/stale-cache indicator chip; callers supply the already-localized label. */
@Composable
fun CachedStatusChip(visible: Boolean, label: String) {
    if (visible) AssistChip(onClick = {}, label = { Text(label) })
}

/** Shared loading / error+retry / empty ladder for list screens. */
@Composable
fun ListStatus(
    loading: Boolean,
    errorMessage: String? = null,
    retryLabel: String? = null,
    onRetry: (() -> Unit)? = null,
    emptyMessage: String? = null,
) {
    when {
        loading -> CircularProgressIndicator()
        errorMessage != null -> {
            Text(errorMessage, color = MaterialTheme.colorScheme.error)
            if (onRetry != null && retryLabel != null) Button(onClick = onRetry) { Text(retryLabel) }
        }
        emptyMessage != null -> Text(emptyMessage)
    }
}
