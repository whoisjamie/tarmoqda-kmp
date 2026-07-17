package uz.tarmoqda.core.security

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SecureStorageAuditTest {

    @Test
    fun testStoredSessionToStringMasksSensitiveTokens() {
        val accessToken = "secret_access_token_12345"
        val refreshToken = "secret_refresh_token_67890"
        val userId = "candidate_user_abc"
        
        val session = StoredSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            userId = userId
        )
        
        val output = session.toString()
        
        // Assert that the sensitive credentials are NOT printed
        assertFalse(output.contains(accessToken), "StoredSession.toString() must not dump accessToken value")
        assertFalse(output.contains(refreshToken), "StoredSession.toString() must not dump refreshToken value")
        
        // Assert that the masked markers and non-sensitive fields are present
        assertTrue(output.contains("[MASKED]"), "StoredSession.toString() should print masked token markers")
        assertTrue(output.contains(userId), "StoredSession.toString() should print the userId for debugging context")
    }
}
