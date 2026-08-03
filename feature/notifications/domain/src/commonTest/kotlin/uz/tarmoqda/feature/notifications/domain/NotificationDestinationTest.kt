package uz.tarmoqda.feature.notifications.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NotificationDestinationTest {
    @Test fun `only allowlisted stable identifiers become destinations`() {
        assertEquals(NotificationDestination.Conversation("c-1"), notice(conversation = "c-1").destination)
        assertNull(notice(conversation = "../../private").destination)
        assertEquals(NotificationDestination.Application(null), notice(type = "application_update").destination)
    }
    private fun notice(type: String? = null, conversation: String? = null) = AppNotification("n", type, null, null, false, null, conversation, null, null, null)
}
