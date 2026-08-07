package uz.tarmoqda.feature.notifications.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.CachedStatusChip
import uz.tarmoqda.core.designsystem.ListStatus
import uz.tarmoqda.core.designsystem.TarmoqdaEmptyState
import uz.tarmoqda.core.designsystem.TarmoqdaListSkeleton
import uz.tarmoqda.core.designsystem.TarmoqdaRefreshBox
import uz.tarmoqda.core.designsystem.ScreenHeader
import uz.tarmoqda.core.designsystem.StatePanel
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.TarmoqdaCard
import uz.tarmoqda.core.designsystem.TarmoqdaColors
import uz.tarmoqda.core.designsystem.TarmoqdaIcons
import uz.tarmoqda.core.designsystem.TarmoqdaSegmentedControl
import uz.tarmoqda.core.designsystem.TarmoqdaSpacing
import uz.tarmoqda.core.designsystem.TarmoqdaStatusBadge
import uz.tarmoqda.feature.notifications.domain.AppNotification
import uz.tarmoqda.feature.notifications.resources.Res
import uz.tarmoqda.feature.notifications.resources.*

import uz.tarmoqda.core.designsystem.premiumBackground

@Composable
fun NotificationCenterScreen(
    state: NotificationCenterState, 
    onBack: () -> Unit, 
    onRetry: () -> Unit, 
    onLoadMore: () -> Unit, 
    onUnreadOnly: (Boolean) -> Unit,
    onMarkAllRead: () -> Unit,
    onClearRead: () -> Unit,
    onOpen: (AppNotification) -> Unit,
    onDelete: (String) -> Unit,
    onDismissMutationError: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .premiumBackground()
            .padding(horizontal = TarmoqdaSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.md)
    ) {
        ScreenHeader(
            title = stringResource(Res.string.notifications_title),
            onBack = onBack,
            titleModifier = Modifier.semantics { heading() },
            trailing = {
                if (state.unreadCount > 0) {
                    TextButton(onClick = onMarkAllRead) {
                        Text(stringResource(Res.string.notifications_mark_all), style = MaterialTheme.typography.bodyMedium)
                    }
                } else if (state.items.any(AppNotification::read)) {
                    TextButton(onClick = onClearRead) {
                        Text(stringResource(Res.string.notifications_clear_read), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
        )
        
        TarmoqdaSegmentedControl(
            options = listOf(
                stringResource(Res.string.notifications_all),
                stringResource(Res.string.notifications_unread),
            ),
            selectedIndex = if (state.unreadOnly) 1 else 0,
            onSelect = { index -> onUnreadOnly(index == 1) },
        )
        
        CachedStatusChip(state.offline, stringResource(if (state.stale) Res.string.notifications_stale else Res.string.notifications_cached))
        
        if (state.mutationError != null) {
            StatePanel {
                Text(stringResource(Res.string.notifications_mutation_failed), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                TarmoqdaButton(text = stringResource(Res.string.notifications_dismiss), onClick = onDismissMutationError, secondary = true)
            }
        }
        
        if (state.error != null && state.items.isEmpty()) {
            ListStatus(
                loading = false,
                errorMessage = stringResource(Res.string.notifications_error),
                retryLabel = stringResource(Res.string.notifications_retry),
                onRetry = onRetry
            )
        }

        TarmoqdaRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = onRetry,
            modifier = Modifier.weight(1f),
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = TarmoqdaSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm),
            ) {
                // First load only. Refresh already keeps the previous items visible under the indicator.
                if (state.loading && state.items.isEmpty()) {
                    item("skeleton") { TarmoqdaListSkeleton(count = 4) }
                }
                if (!state.loading && state.error == null && state.items.isEmpty()) {
                    item("empty") {
                        TarmoqdaEmptyState(
                            icon = TarmoqdaIcons.Bell,
                            title = stringResource(Res.string.notifications_empty_title),
                            description = stringResource(
                                if (state.unreadOnly) Res.string.notifications_no_unread else Res.string.notifications_empty
                            ),
                        )
                    }
                }
                items(state.items, key = AppNotification::id) { item -> 
                    NotificationCard(item, { onOpen(item) }, { onDelete(item.id) }) 
                }
                if (state.loadingMore) {
                    item("loading") { 
                        Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                            CircularProgressIndicator() 
                        }
                    }
                }
                if (state.paginationError != null) {
                    item("pagination-error") { 
                        TarmoqdaButton(text = stringResource(Res.string.notifications_load_more_failed), onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) 
                    }
                } else if (state.hasMore && state.items.isNotEmpty()) {
                    item("load-more") { 
                        TextButton(onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) { 
                            Text(stringResource(Res.string.notifications_load_more)) 
                        } 
                    }
                }
            }
        }
    }
}

/**
 * Colour-coded marker for the notification's kind.
 *
 * Types come from the backend's documented set (`application_update`, `interview*`, `message`,
 * `new_applicant`, `job_expiring`); anything unrecognised falls back to a neutral bell rather than
 * being force-fitted into a category, since the type string also drives routing.
 */
@Composable
private fun NotificationTypeTile(type: String?) {
    val (icon, container, content) = when {
        type == null -> Triple(TarmoqdaIcons.Bell, MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant)
        type.startsWith("interview") -> Triple(TarmoqdaIcons.Calendar, TarmoqdaColors.VioletContainer, TarmoqdaColors.Violet)
        type == "application_update" -> Triple(TarmoqdaIcons.Checklist, TarmoqdaColors.SuccessContainer, TarmoqdaColors.Success)
        type == "message" -> Triple(TarmoqdaIcons.Chat, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
        type == "job_expiring" -> Triple(TarmoqdaIcons.Briefcase, TarmoqdaColors.WarningContainer, TarmoqdaColors.Warning)
        else -> Triple(TarmoqdaIcons.Bell, MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Surface(shape = MaterialTheme.shapes.small, color = container, contentColor = content) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.padding(TarmoqdaSpacing.xs).size(18.dp),
        )
    }
}

@Composable private fun NotificationCard(item: AppNotification, onOpen: () -> Unit, onDelete: () -> Unit) {
    val isNew = !item.read
    val statusLabel = if (isNew) stringResource(Res.string.notifications_new) else ""
    val titleText = item.title?.takeIf(String::isNotBlank) ?: stringResource(Res.string.notifications_default_title)
    val bodyText = item.body ?: ""
    val timeText = item.createdAtEpochMillis?.displayTime() ?: ""
    val cardContentDescription = "${if (isNew) "$statusLabel. " else ""}$titleText. $bodyText. $timeText"

    TarmoqdaCard(
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                role = androidx.compose.ui.semantics.Role.Button
                contentDescription = cardContentDescription
            }, 
        onClick = onOpen
    ) {
        Column(Modifier.padding(TarmoqdaSpacing.md), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs)) {
            Row(
                Modifier.fillMaxWidth(), 
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clearAndSetSemantics { },
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    // Decorative type marker: the card's own semantics already read the full
                    // notification, so the tile is not announced separately.
                    NotificationTypeTile(item.type)
                    Spacer(Modifier.width(TarmoqdaSpacing.sm))
                    Text(
                        titleText,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (!item.read) {
                        Spacer(Modifier.width(TarmoqdaSpacing.xs))
                        TarmoqdaStatusBadge(label = stringResource(Res.string.notifications_new))
                    }
                }
                val deleteLabel = stringResource(Res.string.notifications_delete)
                TextButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .semantics {
                            contentDescription = "$deleteLabel: $titleText"
                        }
                ) { 
                    Text(deleteLabel) 
                }
            }
            if (bodyText.isNotBlank()) {
                Text(
                    bodyText, 
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.clearAndSetSemantics { }
                )
            }
            if (timeText.isNotBlank()) {
                Text(
                    timeText, 
                    style = MaterialTheme.typography.bodySmall, 
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clearAndSetSemantics { }
                )
            }
        }
    }
}
private fun Long.displayTime(): String { val value = kotlin.time.Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.currentSystemDefault()); return "${value.date} ${value.hour.toString().padStart(2, '0')}:${value.minute.toString().padStart(2, '0')}" }

