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
import androidx.compose.ui.unit.dp
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.CachedStatusChip
import uz.tarmoqda.core.designsystem.ListStatus
import uz.tarmoqda.core.designsystem.ScreenHeader
import uz.tarmoqda.feature.notifications.domain.AppNotification
import uz.tarmoqda.feature.notifications.resources.Res
import uz.tarmoqda.feature.notifications.resources.*

@Composable
fun NotificationCenterScreen(state: NotificationCenterState, onBack: () -> Unit, onRetry: () -> Unit, onLoadMore: () -> Unit, onUnreadOnly: (Boolean) -> Unit, onMarkAllRead: () -> Unit, onOpen: (AppNotification) -> Unit, onDelete: (String) -> Unit, onDismissMutationError: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ScreenHeader(
            stringResource(Res.string.notifications_title),
            onBack,
            titleModifier = Modifier.semantics { heading() },
            trailing = { if (state.unreadCount > 0) TextButton(onMarkAllRead) { Text(stringResource(Res.string.notifications_mark_all)) } },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { FilterChip(!state.unreadOnly, { onUnreadOnly(false) }, { Text(stringResource(Res.string.notifications_all)) }); FilterChip(state.unreadOnly, { onUnreadOnly(true) }, { Text(stringResource(Res.string.notifications_unread)) }) }
        CachedStatusChip(state.offline, stringResource(if (state.stale) Res.string.notifications_stale else Res.string.notifications_cached))
        if (state.mutationError != null) Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) { Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(stringResource(Res.string.notifications_mutation_failed)); TextButton(onDismissMutationError) { Text(stringResource(Res.string.notifications_dismiss)) } } }
        ListStatus(loading = state.loading, errorMessage = if (state.error != null && state.items.isEmpty()) stringResource(Res.string.notifications_error) else null, retryLabel = stringResource(Res.string.notifications_retry), onRetry = onRetry, emptyMessage = if (state.items.isEmpty()) stringResource(if (state.unreadOnly) Res.string.notifications_no_unread else Res.string.notifications_empty) else null)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.items, key = AppNotification::id) { item -> NotificationCard(item, { onOpen(item) }, { onDelete(item.id) }) }
            if (state.loadingMore) item("loading") { CircularProgressIndicator() }
            if (state.paginationError != null) item("pagination-error") { OutlinedButton(onLoadMore) { Text(stringResource(Res.string.notifications_load_more_failed)) } }
            else if (state.hasMore && state.items.isNotEmpty()) item("load-more") { TextButton(onLoadMore) { Text(stringResource(Res.string.notifications_load_more)) } }
        }
    }
}

@Composable private fun NotificationCard(item: AppNotification, onOpen: () -> Unit, onDelete: () -> Unit) { Card(Modifier.fillMaxWidth().clickable(onClick = onOpen), colors = CardDefaults.cardColors(containerColor = if (item.read) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.primaryContainer)) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(item.title?.takeIf(String::isNotBlank) ?: stringResource(Res.string.notifications_default_title), style = MaterialTheme.typography.titleMedium); TextButton(onDelete) { Text(stringResource(Res.string.notifications_delete)) } }; item.body?.takeIf(String::isNotBlank)?.let { Text(it) }; item.createdAtEpochMillis?.let { Text(it.displayTime(), style = MaterialTheme.typography.bodySmall) }; if (!item.read) Text(stringResource(Res.string.notifications_new), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium) } } }
private fun Long.displayTime(): String { val value = kotlin.time.Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.currentSystemDefault()); return "${value.date} ${value.hour.toString().padStart(2, '0')}:${value.minute.toString().padStart(2, '0')}" }
