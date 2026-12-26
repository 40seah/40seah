package app.fortyseah.data.sync

import android.os.Build
import android.security.KeyStoreException
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import app.fortyseah.data.PhoneCrypto
import java.security.KeyStore
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** An AES-256-GCM key in the Android Keystore that asks for no unlocking, so sharing works with the phone locked. */
class AndroidKeyLock : KeyLock {
    override fun lock(root: ByteArray): ByteArray =
        orBusy {
            // The Keystore picks the nonce itself, and refuses one of ours.
            val cipher = cipher().apply { init(Cipher.ENCRYPT_MODE, key() ?: newKey()) }
            cipher.iv + cipher.doFinal(root)
        }

    override fun unlock(locked: ByteArray): ByteArray? =
        orBusy {
            val key = key()
            if (key == null || locked.size < PhoneCrypto.NONCE + PhoneCrypto.TAG) return null
            val nonce = GCMParameterSpec(PhoneCrypto.TAG * Byte.SIZE_BITS, locked, 0, PhoneCrypto.NONCE)
            try {
                cipher()
                    .apply { init(Cipher.DECRYPT_MODE, key, nonce) }
                    .doFinal(locked, PhoneCrypto.NONCE, locked.size - PhoneCrypto.NONCE)
            } catch (e: KeyPermanentlyInvalidatedException) {
                null
            } catch (e: AEADBadTagException) {
                null
            }
        }

    override fun forget() = orBusy { keyStore().deleteEntry(ALIAS) }

    private fun cipher() = Cipher.getInstance("AES/GCM/NoPadding")

    private fun keyStore() = KeyStore.getInstance(STORE).apply { load(null) }

    /** Asked twice: up to Android 11, a Keystore that dies while it is asked answers that there is no such key. */
    private fun key(): SecretKey? = storedKey() ?: storedKey()

    private fun storedKey() = keyStore().getKey(ALIAS, null) as SecretKey?

    private fun newKey(): SecretKey {
        val purposes = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        val spec =
            KeyGenParameterSpec
                .Builder(ALIAS, purposes)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(PhoneCrypto.KEY * Byte.SIZE_BITS)
                .build()
        return KeyGenerator
            .getInstance(KeyProperties.KEY_ALGORITHM_AES, STORE)
            .apply { init(spec) }
            .generateKey()
    }

    /** Every kind of exception, as the Keystore's own faults also come as unchecked ones. */
    private inline fun <T> orBusy(ask: () -> T): T =
        try {
            ask()
        } catch (e: Exception) {
            throw KeyLockBusy(e, codeOf(e))
        }

    /** Only Android 13 and later have one. */
    private fun codeOf(e: Exception): Int? =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            null
        } else {
            generateSequence<Throwable>(e) { it.cause }
                .firstNotNullOfOrNull { (it as? KeyStoreException)?.numericErrorCode }
        }

    private companion object {
        const val STORE = "AndroidKeyStore"
        const val ALIAS = "sharing"
    }
}
