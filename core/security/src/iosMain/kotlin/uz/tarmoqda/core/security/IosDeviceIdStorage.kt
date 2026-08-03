package uz.tarmoqda.core.security

import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults

/**
 * iOS implementation of [DeviceIdStorage] backed by [NSUserDefaults]. Values are plain
 * (unencrypted) — the device id is not sensitive.
 */
class IosDeviceIdStorage(
    private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
) : DeviceIdStorage {
    override suspend fun deviceId(): String {
        defaults.stringForKey(DEVICE_ID)?.let { return it }
        val generated = NSUUID().UUIDString()
        defaults.setObject(generated, DEVICE_ID)
        return generated
    }

    private companion object {
        const val DEVICE_ID = "tarmoqda.security.device_id"
    }
}
