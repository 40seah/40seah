@file:OptIn(ExperimentalForeignApi::class)

package app.fortyseah.data.sync

import app.fortyseah.data.PhoneCrypto
import app.fortyseah.data.cfData
import app.fortyseah.data.cfDictionary
import app.fortyseah.data.openWithNonce
import app.fortyseah.data.owned
import app.fortyseah.data.sealWithNonce
import app.fortyseah.data.toByteArray
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.MemScope
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFStringCreateWithCString
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.CFTypeRef
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFStringEncodingUTF8
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

/** A random key in a Keychain item of this phone alone, readable from the first unlock after a restart. */
class AppleKeyLock(
    private val crypto: PhoneCrypto,
) : KeyLock {
    override fun lock(root: ByteArray): ByteArray = crypto.sealWithNonce(key() ?: newKey(), root)

    override fun unlock(locked: ByteArray): ByteArray? = key()?.let { crypto.openWithNonce(it, locked) }

    override fun forget() =
        memScoped {
            val status = SecItemDelete(item())
            if (status != errSecItemNotFound) busyUnlessDone(status)
        }

    private fun key(): ByteArray? =
        memScoped {
            val found = alloc<CFTypeRefVar>()
            val status = SecItemCopyMatching(item(kSecReturnData to kCFBooleanTrue), found.ptr)
            if (status == errSecItemNotFound) return null
            busyUnlessDone(status)
            owned(found.value)!!.reinterpret<cnames.structs.__CFData>().toByteArray()
        }

    private fun newKey(): ByteArray =
        memScoped {
            val key = crypto.random(PhoneCrypto.KEY)
            val access = kSecAttrAccessible to kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
            busyUnlessDone(SecItemAdd(item(kSecValueData to cfData(key), access), null))
            key
        }

    /** The item's class and name, with [more] of what a call asks for. */
    private fun MemScope.item(vararg more: Pair<CFStringRef?, CFTypeRef?>): CFDictionaryRef? =
        cfDictionary(
            kSecClass to kSecClassGenericPassword,
            kSecAttrAccount to owned(CFStringCreateWithCString(null, "sharing", kCFStringEncodingUTF8)),
            *more,
        )

    private fun busyUnlessDone(status: Int) {
        if (status != errSecSuccess) throw KeyLockBusy(IllegalStateException("Keychain status $status"))
    }
}
