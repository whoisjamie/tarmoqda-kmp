package uz.tarmoqda.feature.messaging.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.CachedStatusChip
import uz.tarmoqda.core.designsystem.ListStatus
import uz.tarmoqda.core.designsystem.rememberTarmoqdaHaptics
import uz.tarmoqda.core.designsystem.TarmoqdaEmptyState
import uz.tarmoqda.core.designsystem.TarmoqdaIcons
import uz.tarmoqda.core.designsystem.TarmoqdaListSkeleton
import uz.tarmoqda.core.designsystem.TarmoqdaRefreshBox
import uz.tarmoqda.core.designsystem.ScreenHeader
import uz.tarmoqda.core.designsystem.StatePanel
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.TarmoqdaCard
import uz.tarmoqda.core.designsystem.TarmoqdaCrest
import uz.tarmoqda.core.designsystem.TarmoqdaSegmentedControl
import uz.tarmoqda.core.designsystem.TarmoqdaSpacing
import uz.tarmoqda.core.designsystem.TarmoqdaTextField
import uz.tarmoqda.feature.messaging.domain.*
import uz.tarmoqda.feature.messaging.resources.Res
import uz.tarmoqda.feature.messaging.resources.*

import uz.tarmoqda.core.designsystem.premiumBackground

@Composable fun ConversationsScreen(
    state: ConversationsState,
    onBack: (() -> Unit)?,
    onRetry: () -> Unit,
    onArchived: (Boolean) -> Unit,
    onOpen: (String) -> Unit,
    onRequestArchive: (String) -> Unit,
    onCancelArchive: () -> Unit,
    onConfirmArchive: () -> Unit,
    onToggleMute: (String) -> Unit,
    onDismissError: () -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    if (state.confirmArchiveId != null) {
        AlertDialog(
            onDismissRequest = onCancelArchive, 
            title = { Text(stringResource(Res.string.messages_archive_title)) }, 
            text = { Text(stringResource(Res.string.messages_archive_body)) }, 
            confirmButton = { TextButton(onConfirmArchive) { Text(stringResource(Res.string.messages_confirm)) } }, 
            dismissButton = { TextButton(onCancelArchive) { Text(stringResource(Res.string.messages_cancel)) } }
        )
    }
    
    Column(
        Modifier
            .fillMaxSize()
            .premiumBackground()
            .padding(horizontal = TarmoqdaSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.md)
    ) { 
        ScreenHeader(stringResource(Res.string.messages_title), onBack)
        
        // Active and archived are mutually exclusive scopes, so a segmented control states that
        // better than two independent-looking chips.
        TarmoqdaSegmentedControl(
            options = listOf(
                stringResource(Res.string.messages_active),
                stringResource(Res.string.messages_archived),
            ),
            selectedIndex = if (state.showArchived) 1 else 0,
            onSelect = { index -> onArchived(index == 1) },
        )
        
        CachedStatusChip(state.offline, stringResource(if (state.stale) Res.string.messages_stale else Res.string.messages_cached))
        
        if (state.mutationError != null) {
            StatePanel {
                Text(stringResource(Res.string.messages_archive_failed), color = MaterialTheme.colorScheme.error)
                TarmoqdaButton(text = stringResource(Res.string.messages_cancel), onClick = onDismissError, secondary = true)
            }
        }
        
        if (state.error != null && state.visible.isEmpty()) {
            ListStatus(
                loading = false,
                errorMessage = stringResource(Res.string.messages_error),
                retryLabel = stringResource(Res.string.messages_retry),
                onRetry = onRetry
            )
        }

        TarmoqdaRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = onRetry,
            modifier = Modifier.weight(1f),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = TarmoqdaSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm),
            ) {
                // First load only. A refresh leaves the conversation rows in place.
                if (state.loading && state.visible.isEmpty()) {
                    item("skeleton") { TarmoqdaListSkeleton(count = 4) }
                }
                if (!state.loading && state.error == null && state.visible.isEmpty()) {
                    item("empty") {
                        TarmoqdaEmptyState(
                            icon = TarmoqdaIcons.Chat,
                            title = stringResource(Res.string.messages_empty_title),
                            description = stringResource(
                                if (state.showArchived) Res.string.messages_archived_empty else Res.string.messages_empty
                            ),
                        )
                    }
                }
                items(state.visible, key = Conversation::id) { item -> 
                    val lastMsgText = item.lastMessage?.text ?: stringResource(Res.string.messages_no_messages)
                    val unreadText = if (item.unreadCount > 0) ", ${stringResource(Res.string.messages_unread_count, item.unreadCount)}" else ""
                    val cardContentDesc = "${item.title}. $lastMsgText$unreadText"

                    TarmoqdaCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                role = Role.Button
                                contentDescription = cardContentDesc
                            }, 
                        onClick = { onOpen(item.id) }
                    ) { 
                        Row(
                            Modifier.fillMaxWidth().padding(TarmoqdaSpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm)
                        ) {
                            // Decorative: the row's own semantics already announce title, last message
                            // and unread count together.
                            TarmoqdaCrest(
                                name = item.title,
                                key = item.id,
                                shape = androidx.compose.foundation.shape.CircleShape,
                            )
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clearAndSetSemantics { },
                                verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xxs)
                            ) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = lastMsgText, 
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                if (item.unreadCount > 0) {
                                    Spacer(Modifier.height(2.dp))
                                    uz.tarmoqda.core.designsystem.TarmoqdaStatusBadge(
                                        label = stringResource(Res.string.messages_unread_count, item.unreadCount),
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            val muteActionText = stringResource(if (item.muted) Res.string.messages_unmute else Res.string.messages_mute)
                            val archiveActionText = stringResource(if (item.archived) Res.string.messages_unarchive else Res.string.messages_archive)
                            Column(horizontalAlignment = Alignment.End) {
                                TextButton(
                                    onClick = { onRequestArchive(item.id) },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .semantics {
                                            contentDescription = "$archiveActionText: ${item.title}"
                                        }
                                ) {
                                    Text(archiveActionText)
                                }
                                TextButton(
                                    onClick = { onToggleMute(item.id) },
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .semantics {
                                            contentDescription = "$muteActionText: ${item.title}"
                                        }
                                ) {
                                    Text(muteActionText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable fun ChatScreen(
    state: ChatState, 
    onBack: () -> Unit, 
    onRetryLoad: () -> Unit, 
    onDraft: (String) -> Unit, 
    onSend: () -> Unit, 
    onRetry: (String) -> Unit, 
    onCancel: (String) -> Unit,
    onLoadOlder: () -> Unit = {},
) { 
    Column(Modifier.fillMaxSize().premiumBackground().imePadding()) {
        ScreenHeader(
            title = state.conversation?.title ?: stringResource(Res.string.chat_title), 
            onBack = onBack, 
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = TarmoqdaSpacing.sm),
        )
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs),
        ) {
            if (state.offline) item("offline") {
                StatePanel {
                    Text(stringResource(Res.string.chat_offline), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    TarmoqdaButton(text = stringResource(Res.string.messages_retry), onClick = onRetryLoad, secondary = true)
                }
            }
            if (state.readError != null) item("read-error") {
                StatePanel { Text(stringResource(Res.string.chat_read_failed), color = MaterialTheme.colorScheme.error) }
            }
            if (state.loading || state.error != null) item("status") {
                ListStatus(
                    loading = state.loading,
                    errorMessage = state.error?.let { stringResource(if (it == uz.tarmoqda.core.common.DataError.Network.NOT_FOUND) Res.string.chat_unavailable else Res.string.messages_error) },
                    retryLabel = stringResource(Res.string.messages_retry),
                    onRetry = onRetryLoad,
                )
            }
            if (!state.loading && state.error == null && state.messages.isEmpty()) {
                item("empty") { 
                    StatePanel { Text(stringResource(Res.string.chat_empty), style = MaterialTheme.typography.bodyMedium) }
                }
            }
            if (state.hasOlder) {
                item("load-older") {
                    Box(Modifier.fillMaxWidth().padding(vertical = TarmoqdaSpacing.sm), contentAlignment = Alignment.Center) {
                        if (state.loadingOlder) {
                            CircularProgressIndicator(Modifier.size(20.dp))
                        } else {
                            TextButton(onClick = onLoadOlder) { Text(stringResource(Res.string.chat_load_older)) }
                        }
                    }
                }
            }
            items(state.messages, key = ChatMessage::stableKey) { message -> 
                ChatBubble(message, state.offline, onRetry, onCancel) 
            } 
        }
        
        Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs),
        ) {
            TarmoqdaTextField(
                value = state.draft, 
                onValueChange = onDraft, 
                label = stringResource(Res.string.chat_placeholder), 
                singleLine = false, 
                supportingText = "${state.draft.length}/4000", 
                modifier = Modifier.fillMaxWidth()
            )
            val haptics = rememberTarmoqdaHaptics()
            TarmoqdaButton(
                text = stringResource(Res.string.chat_send), 
                onClick = { haptics.success(); onSend() }, 
                enabled = !state.offline && state.error == null && state.draft.isNotBlank() && state.draft.length <= 4_000, 
                modifier = Modifier.fillMaxWidth()
            ) 
        }
        }
    } 
}

@Composable private fun ChatBubble(message: ChatMessage, offline: Boolean, onRetry: (String) -> Unit, onCancel: (String) -> Unit) {
    val bubbleColor = if (message.mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val textColor = if (message.mine) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    val alignment = if (message.mine) Arrangement.End else Arrangement.Start
    
    val statusText = when (message.delivery) {
        DeliveryState.PENDING -> stringResource(Res.string.chat_sending)
        DeliveryState.FAILED -> stringResource(Res.string.messages_error)
        DeliveryState.SENT -> stringResource(Res.string.chat_sent)
    }
    val bubbleContentDesc = "${message.text}${if (message.mine) ". $statusText" else ""}"

    Row(
        Modifier.fillMaxWidth(), 
        horizontalArrangement = alignment
    ) { 
        Card(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .semantics {
                    contentDescription = bubbleContentDesc
                },
            colors = CardDefaults.cardColors(containerColor = bubbleColor),
            shape = MaterialTheme.shapes.large,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) { 
            Column(Modifier.padding(TarmoqdaSpacing.sm), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xxs)) {
                Text(
                    message.text, 
                    style = MaterialTheme.typography.bodyMedium, 
                    color = textColor,
                    modifier = Modifier.clearAndSetSemantics { }
                )
                when (message.delivery) { 
                    DeliveryState.PENDING -> { 
                        val cancelLabel = stringResource(Res.string.chat_cancel)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(Res.string.chat_sending), 
                                style = MaterialTheme.typography.bodySmall, 
                                color = textColor.copy(alpha = 0.7f),
                                modifier = Modifier.clearAndSetSemantics { }
                            )
                            TextButton(
                                onClick = { onCancel(message.stableKey) },
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .semantics {
                                        contentDescription = "$cancelLabel: ${message.text}"
                                    }
                            ) { 
                                Text(cancelLabel, style = MaterialTheme.typography.bodySmall) 
                            } 
                        }
                    }
                    DeliveryState.FAILED -> {
                        val retryLabel = stringResource(Res.string.chat_retry)
                        val removeLabel = stringResource(Res.string.chat_remove)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) { 
                            TextButton(
                                onClick = { onRetry(message.stableKey) }, 
                                enabled = !offline,
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .semantics {
                                        contentDescription = "$retryLabel: ${message.text}"
                                    }
                            ) { 
                                Text(retryLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) 
                            }
                            TextButton(
                                onClick = { onCancel(message.stableKey) },
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .semantics {
                                        contentDescription = "$removeLabel: ${message.text}"
                                    }
                            ) { 
                                Text(removeLabel, style = MaterialTheme.typography.bodySmall) 
                            } 
                        }
                    }
                    DeliveryState.SENT -> {
                        val sentLabel = stringResource(Res.string.chat_sent)
                        Text(
                            text = sentLabel, 
                            style = MaterialTheme.typography.bodySmall, 
                            color = textColor.copy(alpha = 0.5f),
                            modifier = Modifier.clearAndSetSemantics { }
                        ) 
                    }
                } 
            } 
        } 
    } 
}
