package uz.tarmoqda.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * One destination in [TarmoqdaBottomBar].
 *
 * [badgeCount] drives an unread dot rather than a number — the exact count is available on the
 * destination itself, and a numeral at this size is unreadable. Zero means no dot.
 */
data class BottomNavItem(
    val label: String,
    val icon: ImageVector,
    val selected: Boolean,
    val badgeCount: Int = 0,
    val onSelect: () -> Unit,
)

/**
 * Bottom navigation for the five tab roots.
 *
 * Selection is expressed by a tonal pill behind the icon plus a colour change on both icon and
 * label, so the active tab is never signalled by colour alone. Each item exposes `Role.Tab` and a
 * spoken selected state, and stays at least 48dp tall regardless of the shorter visible pill.
 *
 * The bar renders its own top hairline and consumes the system navigation-bar inset itself, so
 * hosts can place it in a `Scaffold` without adding padding.
 */
@Composable
fun TarmoqdaBottomBar(
    items: List<BottomNavItem>,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = TarmoqdaSpacing.xs, vertical = TarmoqdaSpacing.xs)
                    .selectableGroup(),
            ) {
                items.forEach { item -> BottomNavCell(item, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun BottomNavCell(item: BottomNavItem, modifier: Modifier = Modifier) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
    val tint = if (item.selected) activeColor else inactiveColor

    Column(
        modifier = modifier
            .selectable(
                selected = item.selected,
                role = Role.Tab,
                onClick = item.onSelect,
            )
            .heightIn(min = TarmoqdaSizes.minimumTouchTarget)
            .padding(vertical = TarmoqdaSpacing.xxs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(width = 40.dp, height = 26.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(
                    if (item.selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        androidx.compose.ui.graphics.Color.Transparent
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(21.dp),
            )
            if (item.badgeCount > 0) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-4).dp, y = 3.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error)
                        .semantics {
                            contentDescription = if (item.badgeCount == 1) {
                                "1 unread"
                            } else {
                                "${item.badgeCount} unread"
                            }
                        },
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
