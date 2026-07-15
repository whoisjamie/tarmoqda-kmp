package uz.tarmoqda.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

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

/** Branded action button supporting primary/secondary layouts and loading states. */
@Composable
fun TarmoqdaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    secondary: Boolean = false,
) {
    val shape = MaterialTheme.shapes.medium
    if (secondary) {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(52.dp),
            enabled = enabled && !loading,
            shape = shape,
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.primary
            )
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp
                )
            } else {
                Text(text, style = MaterialTheme.typography.labelLarge)
            }
        }
    } else {
        Button(
            onClick = onClick,
            modifier = modifier.height(52.dp),
            enabled = enabled && !loading,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text(text, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Branded text input field using shared shape, typography, and clean validation error visuals. */
@Composable
fun TarmoqdaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    supportingText: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        isError = isError,
        supportingText = supportingText?.let { { Text(it) } },
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        singleLine = singleLine,
        shape = MaterialTheme.shapes.medium,
    )
}

/** Branded card wrapper using clean outlines and consistent roundings. */
@Composable
fun TarmoqdaCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = MaterialTheme.shapes.medium
    if (onClick != null) {
        OutlinedCard(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            content = content
        )
    } else {
        OutlinedCard(
            modifier = modifier,
            shape = shape,
            content = content
        )
    }
}

/** Branded status badge pill. */
@Composable
fun TarmoqdaStatusBadge(
    label: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    androidx.compose.material3.Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * A beautiful, premium gradient background.
 * Light mode: soft off-white/slate to pure white.
 * Dark mode: deep navy-black to dark slate-black.
 */
@Composable
fun Modifier.premiumBackground(): Modifier {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    val startColor = if (isDark) Color(0xFF080C14) else Color(0xFFF8FAFC)
    val endColor = if (isDark) Color(0xFF04060A) else Color(0xFFFFFFFF)
    return this.background(
        brush = androidx.compose.ui.graphics.Brush.verticalGradient(
            colors = listOf(startColor, endColor)
        )
    )
}


