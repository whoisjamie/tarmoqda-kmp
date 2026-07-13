package uz.tarmoqda.core.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DeepLinkDispatcherTest {
    @Test
    fun latestLinkIsRetainedAndConsumedExactlyOnce() {
        val dispatcher = DeepLinkDispatcher()
        dispatcher.submit("  tarmoqda://jobs/one  ")
        dispatcher.submit("tarmoqda://jobs/two")

        assertEquals("tarmoqda://jobs/two", dispatcher.pendingUri.value)
        dispatcher.consume("tarmoqda://jobs/one")
        assertEquals("tarmoqda://jobs/two", dispatcher.pendingUri.value)
        dispatcher.consume("tarmoqda://jobs/two")
        assertNull(dispatcher.pendingUri.value)
    }
}
