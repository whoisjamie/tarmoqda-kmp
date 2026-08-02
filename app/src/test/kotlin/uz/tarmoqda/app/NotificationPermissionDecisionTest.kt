package uz.tarmoqda.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPermissionDecisionTest {
    @Test
    fun requestsOnlyWhenRuntimePermissionIsRequiredAndMissing() {
        assertFalse(shouldRequestNotificationPermission(sdkInt = 32, granted = false))
        assertFalse(shouldRequestNotificationPermission(sdkInt = 33, granted = true))
        assertTrue(shouldRequestNotificationPermission(sdkInt = 33, granted = false))
    }
}
