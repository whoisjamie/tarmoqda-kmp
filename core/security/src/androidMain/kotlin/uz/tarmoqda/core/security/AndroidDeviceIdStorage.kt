package uz.tarmoqda.core.security

import android.content.Context
import java.util.UUID

/**
 * Android implementation of [DeviceIdStorage] backed by a private [android.content.SharedPreferences]
 * file. Values are plain (unencrypted) — the device id is not sensitive.
 */
class AndroidDeviceIdStorage(context: Context) : DeviceIdStorage {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    override suspend fun deviceId(): String = synchronized(this) {
        preferences.getString(DEVICE_ID, null) ?: UUID.randomUUID().toString().also { generated ->
            preferences.edit().putString(DEVICE_ID, generated).apply()
        }
    }

    private companion object {
        const val PREFERENCES = "tarmoqda_device_id"
        const val DEVICE_ID = "device_id"
    }
}
