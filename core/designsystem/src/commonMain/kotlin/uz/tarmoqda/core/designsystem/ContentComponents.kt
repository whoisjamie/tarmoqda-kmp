package uz.tarmoqda.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Company/person crest: a gradient tile carrying the first letter of [name].
 *
 * The gradient is chosen deterministically from [key] (falling back to [name]) so the same company
 * always gets the same colour across screens without the backend supplying a logo — it currently
 * supplies none for most posts. Purely decorative: the adjacent title already names the entity, so
 * the crest is hidden from screen readers rather than repeating it.
 */
@Composable
fun TarmoqdaCrest(
    name: String,
    modifier: Modifier = Modifier,
    key: String? = null,
    size: androidx.compose.ui.unit.Dp = TarmoqdaSizes.crest,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(size / 3.4f),
) {
    val seed = (key ?: name).ifBlank { "?" }
    val gradient = TarmoqdaColors.CrestGradients[seed.sumStableHash() % TarmoqdaColors.CrestGradients.size]
    val letter = name.trim().firstOrNull()?.uppercase() ?: "?"
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(gradient.first, gradient.second)))
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
        )
    }
}

/** Stable non-negative hash; `String.hashCode()` is not guaranteed identical across KMP targets. */
private fun String.sumStableHash(): Int {
    var acc = 0
    for (char in this) acc = (acc * 31 + char.code) and 0x7FFFFFFF
    return acc
}

/**
 * Horizontal progress bar for a percentage, with an optional caption underneath.
 *
 * Used for profile completion and job match. [percent] is coerced into 0..100, so a malformed
 * backend value can never paint outside the track.
 */
@Composable
fun TarmoqdaProgressBar(
    percent: Int,
    modifier: Modifier = Modifier,
    caption: String? = null,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    barColor: Color = MaterialTheme.colorScheme.primary,
    captionColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    height: androidx.compose.ui.unit.Dp = 5.dp,
) {
    val safe = percent.coerceIn(0, 100)
    Column(modifier = modifier.semantics { contentDescription = "$safe%" }) {
        Box(
            Modifier.fillMaxWidth().height(height).clip(CircleShape).background(trackColor),
        ) {
            if (safe > 0) {
                Box(
                    Modifier
                        .fillMaxWidth(safe / 100f)
                        .height(height)
                        .clip(CircleShape)
                        .background(barColor),
                )
            }
        }
        if (caption != null) {
            Spacer(Modifier.height(TarmoqdaSpacing.xxs + 1.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = captionColor,
            )
        }
    }
}

/** Tonal intent for [TarmoqdaPill]. Semantic, not decorative — see the palette doc in the theme. */
enum class PillTone { Neutral, Accent, Positive, Attention, Interview, Critical }

@Composable
private fun PillTone.container(): Color = when (this) {
    PillTone.Neutral -> MaterialTheme.colorScheme.surfaceContainerHigh
    PillTone.Accent -> MaterialTheme.colorScheme.secondaryContainer
    PillTone.Positive -> TarmoqdaColors.SuccessContainer
    PillTone.Attention -> TarmoqdaColors.WarningContainer
    PillTone.Interview -> TarmoqdaColors.VioletContainer
    PillTone.Critical -> MaterialTheme.colorScheme.errorContainer
}

@Composable
private fun PillTone.content(): Color = when (this) {
    PillTone.Neutral -> MaterialTheme.colorScheme.onSurfaceVariant
    PillTone.Accent -> MaterialTheme.colorScheme.onSecondaryContainer
    PillTone.Positive -> TarmoqdaColors.Success
    PillTone.Attention -> TarmoqdaColors.Warning
    PillTone.Interview -> TarmoqdaColors.Violet
    PillTone.Critical -> MaterialTheme.colorScheme.onErrorContainer
}

/**
 * Compact tonal label — job type, work mode, application stage, unread count.
 *
 * Tone always pairs with the text itself so status never depends on colour alone (product
 * invariant in `app.md`).
 */
@Composable
fun TarmoqdaPill(
    text: String,
    modifier: Modifier = Modifier,
    tone: PillTone = PillTone.Neutral,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = tone.container(),
        contentColor = tone.content(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/**
 * Segmented control for mutually exclusive list scopes (Active/All, Upcoming/Past/Cancelled).
 *
 * Replaces the ad-hoc filter chip rows several list screens grew independently. Rows are tall
 * enough to satisfy the 48dp touch-target minimum even though the visible pill is shorter.
 */
@Composable
fun TarmoqdaSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            Modifier.padding(3.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .selectable(
                            selected = selected,
                            enabled = enabled,
                            role = Role.Tab,
                            onClick = { onSelect(index) },
                        ),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    contentColor = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                ) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Calendar-style day/month block for scheduled items.
 *
 * [muted] renders past or cancelled entries without colour, so the schedule reads chronologically
 * at a glance rather than every row competing for attention.
 */
@Composable
fun TarmoqdaDateBlock(
    day: String,
    month: String,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
) {
    Surface(
        modifier = modifier.width(50.dp),
        shape = MaterialTheme.shapes.small,
        color = if (muted) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
    ) {
        Column(
            Modifier.padding(vertical = TarmoqdaSpacing.xs - 1.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = day,
                style = MaterialTheme.typography.titleLarge,
                color = if (muted) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
            )
            Text(
                text = month,
                style = MaterialTheme.typography.labelSmall,
                color = if (muted) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
            )
        }
    }
}

/** State of one step in a [TarmoqdaStageTimeline]. */
enum class StageState { Done, Current, Upcoming, Terminal }

/** One row of a [TarmoqdaStageTimeline]. */
data class StageStep(
    val label: String,
    val state: StageState,
    val detail: String? = null,
)

/**
 * Vertical progression for an application's stage history.
 *
 * Replaces the horizontal dot row, which had no room for the per-stage dates the backend does
 * supply. [StageState.Terminal] renders rejected/withdrawn without implying more steps follow.
 */
@Composable
fun TarmoqdaStageTimeline(
    steps: List<StageStep>,
    modifier: Modifier = Modifier,
    trailingContent: @Composable (StageStep) -> Unit = {},
) {
    Column(modifier) {
        steps.forEachIndexed { index, step ->
            val last = index == steps.lastIndex
            Row(Modifier.fillMaxWidth()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    StageMarker(step.state, index + 1)
                    if (!last) {
                        Box(
                            Modifier
                                .width(1.5.dp)
                                .height(if (step.detail != null) 44.dp else 30.dp)
                                .background(
                                    if (step.state == StageState.Done) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                ),
                        )
                    }
                }
                Spacer(Modifier.width(TarmoqdaSpacing.sm))
                Column(Modifier.weight(1f).padding(bottom = if (last) 0.dp else TarmoqdaSpacing.xs)) {
                    Text(
                        text = step.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = when (step.state) {
                            StageState.Current -> MaterialTheme.colorScheme.primary
                            StageState.Upcoming -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                    )
                    if (step.detail != null) {
                        Text(
                            text = step.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    trailingContent(step)
                }
            }
        }
    }
}

@Composable
private fun StageMarker(state: StageState, number: Int) {
    val container = when (state) {
        StageState.Done, StageState.Current -> MaterialTheme.colorScheme.primary
        StageState.Terminal -> MaterialTheme.colorScheme.errorContainer
        StageState.Upcoming -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val content = when (state) {
        StageState.Done, StageState.Current -> MaterialTheme.colorScheme.onPrimary
        StageState.Terminal -> MaterialTheme.colorScheme.onErrorContainer
        StageState.Upcoming -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        Modifier.size(26.dp).clip(CircleShape).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (state == StageState.Done) "✓" else number.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = content,
        )
    }
}

/**
 * Single headline figure with a caption — active applications, upcoming interviews.
 *
 * [onClick] is optional so the same card can be a static figure or a navigation entry point.
 */
@Composable
fun TarmoqdaStatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null,
) {
    TarmoqdaCard(modifier = modifier, onClick = onClick) {
        Column(Modifier.padding(TarmoqdaSpacing.md)) {
            Text(text = value, style = MaterialTheme.typography.headlineMedium, color = valueColor)
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
