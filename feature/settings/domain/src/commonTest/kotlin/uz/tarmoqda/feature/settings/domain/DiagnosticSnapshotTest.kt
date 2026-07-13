package uz.tarmoqda.feature.settings.domain

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DiagnosticSnapshotTest {
    @Test fun reportContainsOnlyApprovedMetadata() {
        val text = DiagnosticSnapshot(AppMetadata("0.1.0", "1", "Android", "Development"), true).safeText()
        assertTrue("Version: 0.1.0 (1)" in text)
        assertTrue("Platform: Android" in text)
        listOf("token", "phone", "message", "file path", "user id").forEach { assertFalse(it in text.lowercase()) }
    }
}
