package uz.tarmoqda.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import uz.tarmoqda.core.designsystem.resources.Res
import uz.tarmoqda.core.designsystem.resources.tarmoqda_logo

/**
 * Screen title with an optional back affordance.
 *
 * [onBack] is nullable so tab roots can omit the arrow: a bottom-navigation destination has
 * nothing to pop to, and showing a dead back button there both misleads and wastes the slot.
 * Pushed screens keep it.
 */
@Composable
fun ScreenHeader(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineSmall,
    backContentDescription: String = title,
    trailing: @Composable () -> Unit = {},
) {
    Box(
        modifier = modifier.fillMaxWidth().heightIn(min = TarmoqdaSizes.minimumTouchTarget),
        contentAlignment = Alignment.Center,
    ) {
        // Centred title with the leading and trailing slots overlaid, so the title stays optically
        // centred in the bar regardless of whether a back arrow or trailing action is present —
        // a weighted row would shift it whenever one side appeared.
        if (title.isNotBlank()) {
            Text(
                text = title,
                style = style,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = titleModifier
                    .align(Alignment.Center)
                    // Keeps a long title clear of the 48dp slots on either side.
                    .padding(horizontal = TarmoqdaSizes.minimumTouchTarget)
                    .semantics { heading() },
            )
        }
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart).size(TarmoqdaSizes.minimumTouchTarget),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = backContentDescription.ifBlank { null },
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
        Box(Modifier.align(Alignment.CenterEnd)) { trailing() }
    }
}

/**
 * The brand lockup: mark plus wordmark, centred.
 *
 * Shared so the logo sits in exactly one place in the codebase — Login used to draw its own
 * text-only "Tarmoqda" while the rest of the auth flow drew mark + text, and the two drifted.
 */
@Composable
fun TarmoqdaWordmark(
    modifier: Modifier = Modifier,
    markSize: Dp = 32.dp,
    style: TextStyle = MaterialTheme.typography.titleLarge,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The mark carries no text, so the wordmark beside it is the accessible name and the image
        // stays decorative.
        Image(
            painter = painterResource(Res.drawable.tarmoqda_logo),
            contentDescription = null,
            modifier = Modifier.size(markSize),
        )
        Spacer(Modifier.width(TarmoqdaSpacing.xs))
        Text(
            text = "Tarmoqda",
            color = MaterialTheme.colorScheme.primary,
            style = style,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * Centred heading and supporting line for the auth and first-run screens.
 *
 * `textAlign` alone does not centre these: a `Text` that wraps its content is only as wide as the
 * line, so the alignment has no room to act. This fills the width first, which is why the previous
 * per-screen `textAlign = TextAlign.Center` calls read as left-aligned on screen.
 */
@Composable
fun AuthHeading(
    title: String,
    supportingText: String? = null,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineSmall,
) {
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = title,
            style = style,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().semantics { heading() },
        )
        if (supportingText != null) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = TarmoqdaSpacing.xs, bottom = TarmoqdaSpacing.lg),
            )
        }
    }
}

@Composable
fun ScreenTitle(
    title: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        if (supportingText != null) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    action: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xxs)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            if (supportingText != null) {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        action()
    }
}

@Composable
fun CachedStatusChip(visible: Boolean, label: String) {
    if (visible) {
        AssistChip(
            onClick = {},
            label = { Text(label) },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
            border = null,
        )
    }
}

@Composable
fun PendingSyncChip(count: Int, label: String) {
    if (count > 0) {
        AssistChip(
            onClick = {},
            label = { Text(label) },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = TarmoqdaColors.WarningContainer,
                labelColor = TarmoqdaColors.Warning,
            ),
            border = null,
        )
    }
}

@Composable
fun ListStatus(
    loading: Boolean,
    errorMessage: String? = null,
    retryLabel: String? = null,
    onRetry: (() -> Unit)? = null,
    emptyMessage: String? = null,
) {
    when {
        loading -> StatePanel { CircularProgressIndicator(strokeWidth = 2.dp) }
        errorMessage != null -> StatePanel {
            Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
            if (onRetry != null && retryLabel != null) {
                TarmoqdaButton(text = retryLabel, onClick = onRetry, secondary = true)
            }
        }
        emptyMessage != null -> StatePanel {
            Text(emptyMessage, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun StatePanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(TarmoqdaSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.md),
            content = content,
        )
    }
}

@Composable
fun TarmoqdaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    secondary: Boolean = false,
) {
    val buttonModifier = modifier.heightIn(min = TarmoqdaSizes.controlHeight)
    if (secondary) {
        OutlinedButton(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled && !loading,
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
            border = ButtonDefaults.outlinedButtonBorder(enabled && !loading),
        ) {
            ButtonContent(text = text, loading = loading, color = MaterialTheme.colorScheme.primary)
        }
    } else {
        Button(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled && !loading,
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
        ) {
            ButtonContent(text = text, loading = loading, color = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

@Composable
private fun ButtonContent(text: String, loading: Boolean, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = color, strokeWidth = 2.dp)
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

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
    minLines: Int = 1,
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
        minLines = minLines,
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            focusedBorderColor = MaterialTheme.colorScheme.secondary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
    )
}

@Composable
fun TarmoqdaCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    val elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.large, colors = colors, elevation = elevation, content = content)
    } else {
        Card(modifier = modifier, shape = MaterialTheme.shapes.large, colors = colors, elevation = elevation, content = content)
    }
}

@Composable
fun GroupedSurface(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(content = content)
    }
}

@Composable
fun GroupDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(start = TarmoqdaSpacing.md),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
fun TarmoqdaStatusBadge(
    label: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    Surface(modifier = modifier, shape = RoundedCornerShape(50), color = containerColor, contentColor = contentColor) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = TarmoqdaSpacing.sm, vertical = TarmoqdaSpacing.xs),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
fun ValidationStatusIcon(success: Boolean, modifier: Modifier = Modifier) {
    Icon(
        imageVector = if (success) Icons.Default.Check else Icons.Default.Close,
        contentDescription = null,
        tint = if (success) TarmoqdaColors.Success else MaterialTheme.colorScheme.error,
        modifier = modifier,
    )
}

@Composable
fun AuthScreenScaffold(
    onBack: (() -> Unit)?,
    footerText: String,
    onFooterClick: () -> Unit,
    modifier: Modifier = Modifier,
    footerEnabled: Boolean = true,
    footerLoading: Boolean = false,
    cardContent: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxSize().premiumBackground()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = TarmoqdaSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (onBack != null) {
                ScreenHeader(title = "", onBack = onBack, modifier = Modifier.fillMaxWidth())
            } else {
                Spacer(Modifier.height(TarmoqdaSizes.minimumTouchTarget))
            }
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(TarmoqdaSpacing.lg))
                TarmoqdaWordmark()
                Spacer(Modifier.height(TarmoqdaSpacing.xl))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        content = cardContent,
                    )
                }
                Spacer(Modifier.height(TarmoqdaSpacing.lg))
            }
            Surface(color = MaterialTheme.colorScheme.background) {
                TarmoqdaButton(
                    text = footerText,
                    onClick = onFooterClick,
                    enabled = footerEnabled,
                    loading = footerLoading,
                    modifier = Modifier.fillMaxWidth().padding(vertical = TarmoqdaSpacing.md),
                )
            }
        }
    }
}

@Composable
fun Modifier.premiumBackground(): Modifier = background(MaterialTheme.colorScheme.background)
