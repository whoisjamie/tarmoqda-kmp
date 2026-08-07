package uz.tarmoqda.core.designsystem

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A shimmering placeholder block.
 *
 * Used for the **initial** load of a screen that has nothing to show yet. A refresh over content
 * that is already on screen deliberately does not shimmer: replacing readable content with moving
 * grey bars loses information the user already had, and the pull indicator already says work is in
 * flight.
 *
 * Skeletons are hidden from screen readers — they describe nothing, and the surrounding screen
 * already announces its loading state.
 */
@Composable
fun TarmoqdaSkeleton(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
) {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest

    val transition = rememberInfiniteTransition(label = "skeleton")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sweep",
    )
    // Sweep is expressed in pixels so the highlight travels at the same visual speed regardless of
    // how wide the block is.
    val sweepWidth = with(LocalDensity.current) { 220.dp.toPx() }
    val start = progress * sweepWidth * 2 - sweepWidth

    Box(
        modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(start, 0f),
                    end = Offset(start + sweepWidth, 0f),
                ),
            )
            .clearAndSetSemantics {},
    )
}

/** A line of placeholder text. [widthFraction] varies so a stack reads as prose, not as a grid. */
@Composable
fun TarmoqdaSkeletonLine(
    modifier: Modifier = Modifier,
    height: Dp = 12.dp,
    widthFraction: Float = 1f,
) {
    TarmoqdaSkeleton(
        modifier
            .fillMaxWidth(widthFraction)
            .height(height),
        shape = RoundedCornerShape(height / 2),
    )
}

/**
 * Placeholder shaped like a populated list row: crest, two text lines, a short meta line.
 *
 * Mirroring the real row's geometry is the point — a skeleton that does not match what replaces it
 * produces a visible jump when content arrives.
 */
@Composable
fun TarmoqdaListItemSkeleton(modifier: Modifier = Modifier) {
    TarmoqdaCard(modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(TarmoqdaSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm),
        ) {
            TarmoqdaSkeleton(
                Modifier.size(TarmoqdaSizes.crest),
                shape = RoundedCornerShape(TarmoqdaSizes.crest / 3.4f),
            )
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs),
            ) {
                TarmoqdaSkeletonLine(height = 14.dp, widthFraction = 0.72f)
                TarmoqdaSkeletonLine(height = 11.dp, widthFraction = 0.45f)
                Row(horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xxs + 1.dp)) {
                    TarmoqdaSkeleton(Modifier.width(58.dp).height(18.dp), shape = CircleShape)
                    TarmoqdaSkeleton(Modifier.width(48.dp).height(18.dp), shape = CircleShape)
                }
            }
        }
    }
}

/** [count] stacked list skeletons, for a screen whose first load has produced nothing yet. */
@Composable
fun TarmoqdaListSkeleton(count: Int = 4, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm),
    ) {
        repeat(count) { TarmoqdaListItemSkeleton() }
    }
}
