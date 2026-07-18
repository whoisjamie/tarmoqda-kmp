package uz.tarmoqda.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

/**
 * Shared back-navigation + title header bar.
 *
 * Used by form screens and feature details to provide standard, accessible back behavior.
 * If title is empty, it acts as a simple back button header.
 *
 * @param title The localized heading text.
 * @param onBack Callback triggered on clicking the left arrow.
 * @param trailing Optional trailing content (e.g. action buttons).
 */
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

/**
 * Shared status chip denoting cached/offline data.
 *
 * Placed in headers or lists to inform candidates when data is stale-cache fallback
 * due to network failure.
 *
 * @param visible True if the data is stale/cached.
 * @param label The localized string warning (e.g. "Oflayn rejim").
 */
@Composable
fun CachedStatusChip(visible: Boolean, label: String) {
    if (visible) AssistChip(onClick = {}, label = { Text(label) })
}

/**
 * Chip indicating that offline changes are queued and will sync automatically once the device
 * is back online (e.g. a notification marked read, or a conversation archived, while offline).
 *
 * @param count Number of mutations currently queued; the chip renders only when this is positive.
 * @param label Pre-localized text to show (e.g. "3 changes will sync when online").
 */
@Composable
fun PendingSyncChip(count: Int, label: String) {
    if (count > 0) AssistChip(onClick = {}, label = { Text(label) })
}

/**
 * Helper component representing standard states of paginated or detailed lists.
 * Handles circular loaders, errors with retry callbacks, and empty list messages.
 */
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

/**
 * Branded main call-to-action button supporting primary/secondary colors and loading indicators.
 *
 * Ensures a minimum touch target height of 52dp. Disables interaction when loading or disabled.
 *
 * @param text The button label.
 * @param onClick Action callback on click.
 * @param loading Renders a spinner inside the button and disables clicks when true.
 * @param secondary Renders an outlined style instead of filled primary style.
 */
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

/**
 * Branded input field component.
 *
 * Wraps [OutlinedTextField] with a medium rounded-corner shape, error support,
 * custom icons (leading/trailing), and standard typography.
 */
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

/**
 * Branded card wrapper using clean outline borders and consistent medium rounding.
 * Used for listing job openings, screening steps, and application statuses.
 */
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

/**
 * Branded status badge pill.
 *
 * Typically used to display application stages (Applied, Screening, Interview, Offered, etc.)
 * with dedicated matching state colors.
 */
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
 * Shared scaffold for onboarding/auth form screens: back header, branded logo badge, a form
 * card, and a bottom-pinned primary action button. Used by every screen in the phone/OTP/password
 * signup and recovery flow so the chrome stays visually identical without copy-pasting it.
 *
 * @param onBack Callback for the header's back button.
 * @param footerText Label of the bottom-pinned primary action button.
 * @param onFooterClick Callback for the primary action button.
 * @param cardContent Form content placed inside the card, below the logo badge.
 */
@Composable
fun AuthScreenScaffold(
    onBack: () -> Unit,
    footerText: String,
    onFooterClick: () -> Unit,
    modifier: Modifier = Modifier,
    footerEnabled: Boolean = true,
    footerLoading: Boolean = false,
    cardContent: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxSize().premiumBackground().padding(24.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ScreenHeader(title = "", onBack = onBack, modifier = Modifier.align(Alignment.Start))
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier.size(72.dp).background(TarmoqdaColors.PrimaryBlue, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "T", color = Color.White, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(28.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, content = cardContent)
            }
            Spacer(Modifier.height(100.dp))
        }
        TarmoqdaButton(
            text = footerText,
            onClick = onFooterClick,
            enabled = footerEnabled,
            loading = footerLoading,
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter)
        )
    }
}

/**
 * Extension modifier that applies a premium, vertical gradient background.
 * Adapts automatically to light/dark themes to ensure professional styling.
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



