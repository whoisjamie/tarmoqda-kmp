@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package uz.tarmoqda.core.security

import kotlinx.cinterop.COpaquePointerVar
import kotlinx.cinterop.UByteVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDataCreate
import platform.CoreFoundation.CFDataGetBytePtr
import platform.CoreFoundation.CFDataGetLength
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionarySetValue
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringCreateWithCString
import platform.CoreFoundation.kCFAllocatorDefault
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFStringEncodingUTF8
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

class IosKeychainSessionStorage(
    private val service: String = "uz.tarmoqda.tarmoqda.session",
) : SessionStorage {
    override suspend fun read(): StoredSession? {
        val access = readValue(ACCESS) ?: return null
        val refresh = readValue(REFRESH) ?: return null
        return StoredSession(access, refresh, readValue(USER_ID))
    }

    override suspend fun write(session: StoredSession) {
        writeValue(ACCESS, session.accessToken)
        writeValue(REFRESH, session.refreshToken)
        if (session.userId == null) deleteValue(USER_ID) else writeValue(USER_ID, session.userId)
    }

    override suspend fun clear() {
        deleteValue(ACCESS)
        deleteValue(REFRESH)
        deleteValue(USER_ID)
    }

    private fun readValue(account: String): String? = withQuery(account) { query ->
        CFDictionarySetValue(query, kSecReturnData, kCFBooleanTrue)
        CFDictionarySetValue(query, kSecMatchLimit, kSecMatchLimitOne)
        memScoped {
            val result = alloc<COpaquePointerVar>()
            if (SecItemCopyMatching(query, result.ptr.reinterpret()) != errSecSuccess) return@memScoped null
            val data = result.value ?: return@memScoped null
            try {
                val size = CFDataGetLength(data.reinterpret()).toInt()
                val bytes = CFDataGetBytePtr(data.reinterpret()) ?: return@memScoped null
                bytes.readBytes(size).decodeToString()
            } finally {
                CFRelease(data)
            }
        }
    }

    private fun writeValue(account: String, value: String) {
        deleteValue(account)
        withQuery(account) { query ->
            val bytes = value.encodeToByteArray()
            val data = bytes.usePinned {
                CFDataCreate(kCFAllocatorDefault, it.addressOf(0).reinterpret<UByteVar>(), bytes.size.convert())
            } ?: return@withQuery
            try {
                CFDictionarySetValue(query, kSecValueData, data)
                CFDictionarySetValue(query, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
                SecItemAdd(query, null)
            } finally {
                CFRelease(data)
            }
        }
    }

    private fun deleteValue(account: String) {
        withQuery(account) { SecItemDelete(it) }
    }

    private inline fun <T> withQuery(account: String, block: (platform.CoreFoundation.CFMutableDictionaryRef) -> T): T {
        val query = CFDictionaryCreateMutable(kCFAllocatorDefault, 0, null, null)!!
        val serviceRef = CFStringCreateWithCString(kCFAllocatorDefault, service, kCFStringEncodingUTF8)!!
        val accountRef = CFStringCreateWithCString(kCFAllocatorDefault, account, kCFStringEncodingUTF8)!!
        return try {
            CFDictionarySetValue(query, kSecClass, kSecClassGenericPassword)
            CFDictionarySetValue(query, kSecAttrService, serviceRef)
            CFDictionarySetValue(query, kSecAttrAccount, accountRef)
            block(query)
        } finally {
            CFRelease(accountRef)
            CFRelease(serviceRef)
            CFRelease(query)
        }
    }

    private companion object {
        const val ACCESS = "access"
        const val REFRESH = "refresh"
        const val USER_ID = "user_id"
    }
}
