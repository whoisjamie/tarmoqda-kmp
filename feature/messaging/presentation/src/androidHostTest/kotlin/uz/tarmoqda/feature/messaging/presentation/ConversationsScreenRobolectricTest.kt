package uz.tarmoqda.feature.messaging.presentation

import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import org.jetbrains.compose.resources.stringResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import uz.tarmoqda.feature.messaging.domain.Conversation
import uz.tarmoqda.feature.messaging.resources.Res
import uz.tarmoqda.feature.messaging.resources.messages_archive
import uz.tarmoqda.feature.messaging.resources.messages_archived
import uz.tarmoqda.feature.messaging.resources.messages_cancel
import uz.tarmoqda.feature.messaging.resources.messages_confirm
import uz.tarmoqda.feature.messaging.resources.messages_mute
import uz.tarmoqda.feature.messaging.resources.messages_no_messages
import uz.tarmoqda.feature.messaging.resources.messages_unmute
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalTestApi::class)
class ConversationsScreenRobolectricTest {
    @Test
    fun `opening a conversation dispatches its id`() = runComposeUiTest {
        var opened: String? = null
        lateinit var noMessagesLabel: String
        setContent {
            noMessagesLabel = stringResource(Res.string.messages_no_messages)
            ConversationsScreen(
                state = ConversationsState(items = listOf(conversation("c1", title = "Acme HR"))),
                onBack = {},
                onRetry = {},
                onArchived = {},
                onOpen = { opened = it },
                onRequestArchive = {},
                onCancelArchive = {},
                onConfirmArchive = {},
                onToggleMute = {},
                onDismissError = {},
            )
        }
        onNodeWithContentDescription("Acme HR. $noMessagesLabel", substring = true).performClick()
        assertEquals("c1", opened)
    }

    @Test
    fun `mute button label reflects state and dispatches the conversation id`() = runComposeUiTest {
        var muted: String? = null
        lateinit var muteLabel: String
        lateinit var unmuteLabel: String
        setContent {
            muteLabel = stringResource(Res.string.messages_mute)
            unmuteLabel = stringResource(Res.string.messages_unmute)
            ConversationsScreen(
                state = ConversationsState(items = listOf(conversation("c1", title = "Acme HR", muted = false))),
                onBack = {},
                onRetry = {},
                onArchived = {},
                onOpen = {},
                onRequestArchive = {},
                onCancelArchive = {},
                onConfirmArchive = {},
                onToggleMute = { muted = it },
                onDismissError = {},
            )
        }
        onNodeWithContentDescription("$muteLabel: Acme HR").assertExists()
        onNodeWithContentDescription("$unmuteLabel: Acme HR").assertDoesNotExist()
        onNodeWithContentDescription("$muteLabel: Acme HR").performClick()
        assertEquals("c1", muted)
    }

    @Test
    fun `tapping archive on a card dispatches its id`() = runComposeUiTest {
        var requested: String? = null
        lateinit var archiveLabel: String
        setContent {
            archiveLabel = stringResource(Res.string.messages_archive)
            ConversationsScreen(
                state = ConversationsState(items = listOf(conversation("c1", title = "Acme HR"))),
                onBack = {},
                onRetry = {},
                onArchived = {},
                onOpen = {},
                onRequestArchive = { requested = it },
                onCancelArchive = {},
                onConfirmArchive = {},
                onToggleMute = {},
                onDismissError = {},
            )
        }
        onNodeWithContentDescription("$archiveLabel: Acme HR").performClick()
        assertEquals("c1", requested)
    }

    @Test
    fun `archive request opens a confirmation dialog that wires confirm and cancel`() = runComposeUiTest {
        var confirmed = false
        var cancelled = false
        lateinit var confirmLabel: String
        lateinit var cancelLabel: String
        setContent {
            confirmLabel = stringResource(Res.string.messages_confirm)
            cancelLabel = stringResource(Res.string.messages_cancel)
            ConversationsScreen(
                state = ConversationsState(
                    items = listOf(conversation("c1", title = "Acme HR")),
                    confirmArchiveId = "c1",
                ),
                onBack = {},
                onRetry = {},
                onArchived = {},
                onOpen = {},
                onRequestArchive = {},
                onCancelArchive = { cancelled = true },
                onConfirmArchive = { confirmed = true },
                onToggleMute = {},
                onDismissError = {},
            )
        }
        onNodeWithText(confirmLabel).performClick()
        assertEquals(true, confirmed)
        assertEquals(false, cancelled)
    }

    @Test
    fun `switching the archived filter dispatches the tab`() = runComposeUiTest {
        var archived: Boolean? = null
        lateinit var archivedLabel: String
        setContent {
            archivedLabel = stringResource(Res.string.messages_archived)
            ConversationsScreen(
                state = ConversationsState(items = emptyList()),
                onBack = {},
                onRetry = {},
                onArchived = { archived = it },
                onOpen = {},
                onRequestArchive = {},
                onCancelArchive = {},
                onConfirmArchive = {},
                onToggleMute = {},
                onDismissError = {},
            )
        }
        onNodeWithText(archivedLabel).performClick()
        assertEquals(true, archived)
    }

    @Test
    fun `no dialog renders when nothing is pending confirmation`() = runComposeUiTest {
        lateinit var confirmLabel: String
        setContent {
            confirmLabel = stringResource(Res.string.messages_confirm)
            ConversationsScreen(
                state = ConversationsState(items = emptyList(), confirmArchiveId = null),
                onBack = {},
                onRetry = {},
                onArchived = {},
                onOpen = {},
                onRequestArchive = {},
                onCancelArchive = {},
                onConfirmArchive = {},
                onToggleMute = {},
                onDismissError = {},
            )
        }
        onAllNodesWithText(confirmLabel).assertCountEquals(0)
    }

    private fun conversation(id: String, title: String, muted: Boolean = false, archived: Boolean = false) =
        Conversation(
            id = id,
            type = "direct",
            title = title,
            lastMessage = null,
            unreadCount = 0,
            muted = muted,
            archived = archived,
            participants = emptyList(),
        )
}
