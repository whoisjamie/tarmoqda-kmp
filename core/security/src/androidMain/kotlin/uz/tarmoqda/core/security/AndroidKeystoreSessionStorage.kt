package uz.tarmoqda.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Android implementation of [SessionStorage] using the Android Keystore System.
 *
 * This implementation encrypts session data (accessToken, refreshToken, and userId) using
 * AES-GCM-NoPadding algorithm before saving it to a private [android.content.SharedPreferences] file.
 * The encryption key is generated and stored securely inside the hardware-backed "AndroidKeyStore".
 */
class AndroidKeystoreSessionStorage(context: Context) : SessionStorage {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    /**
     * Reads and decrypts the session data from SharedPreferences.
     * If the session is missing or decryption fails (e.g. key invalidated), returns null.
     */
    override suspend fun read(): StoredSession? {
        val access = decrypt(preferences.getString(ACCESS, null)) ?: return null
        val refresh = decrypt(preferences.getString(REFRESH, null)) ?: return null
        val userId = decrypt(preferences.getString(USER_ID, null))
        return StoredSession(access, refresh, userId)
    }

    /**
     * Encrypts and writes the session data to SharedPreferences.
     */
    override suspend fun write(session: StoredSession) {
        preferences.edit()
            .putString(ACCESS, encrypt(session.accessToken))
            .putString(REFRESH, encrypt(session.refreshToken))
            .apply {
                if (session.userId == null) remove(USER_ID) else putString(USER_ID, encrypt(session.userId))
            }
            .apply()
    }

    /**
     * Clears all session keys from SharedPreferences.
     */
    override suspend fun clear() {
        preferences.edit().clear().apply()
    }

    /**
     * Encrypts the raw string value using AES/GCM.
     * Prepends the randomly generated IV (Initialization Vector) to the ciphertext.
     */
    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(value.encodeToByteArray())
        // Prepend IV to the encrypted bytes so it can be extracted during decryption
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    /**
     * Decrypts an AES/GCM encrypted Base64 string payload.
     * Extracts the IV from the first [IV_SIZE] bytes to initialize the decryption cipher.
     */
    private fun decrypt(encoded: String?): String? {
        if (encoded == null) return null
        return runCatching {
            val payload = Base64.decode(encoded, Base64.NO_WRAP)
            require(payload.size > IV_SIZE)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, payload.copyOfRange(0, IV_SIZE)))
            cipher.doFinal(payload.copyOfRange(IV_SIZE, payload.size)).decodeToString()
        }.getOrNull()
    }

    /**
     * Retrieves or generates a secure symmetric SecretKey inside the Android KeyStore.
     */
    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        
        // Key does not exist, generate a new AES key with hardware-backed protection
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(
                KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true)
                    .build(),
            )
            generateKey()
        }
    }

    private companion object {
        const val PREFERENCES = "tarmoqda_secure_session_v1"
        const val ACCESS = "access"
        const val REFRESH = "refresh"
        const val USER_ID = "user_id"
        const val KEY_ALIAS = "tarmoqda.session.aes.v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_SIZE = 12
    }
}

