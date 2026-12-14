package app.fortyseah.data

import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.text.Normalizer
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

actual fun exportCipher(): ExportCipher? = JcaExportCipher

/**
 * The provider's PBKDF2WithHmacSHA256 reads the passphrase as UTF-8 everywhere the app runs (ADR 0025); NFC makes a
 * file open on any phone.
 */
internal object JcaExportCipher : ExportCipher {
    private val random = SecureRandom()

    override fun random(size: Int): ByteArray = ByteArray(size).also { random.nextBytes(it) }

    override fun deriveKey(
        passphrase: String,
        salt: ByteArray,
        iterations: Int,
        size: Int,
    ): ByteArray {
        require(passphrase.isNotEmpty()) { "Android's PBKDF2 refuses an empty passphrase" }
        // Half of a surrogate pair is where providers differ (Android's throws). Encoding and decoding first turns
        // one into the '?' this app has always derived the key from.
        val bytes = Normalizer.normalize(passphrase, Normalizer.Form.NFC).encodeToByteArray()
        val chars = bytes.decodeToString().toCharArray()
        bytes.fill(0)
        // The spec keeps its own copy, which clearPassword wipes.
        val spec = PBEKeySpec(chars, salt, iterations, size * Byte.SIZE_BITS)
        chars.fill(Char(0))
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    override fun seal(
        key: ByteArray,
        nonce: ByteArray,
        plaintext: ByteArray,
        associatedData: ByteArray,
    ): ByteArray = gcm(Cipher.ENCRYPT_MODE, key, nonce, associatedData).doFinal(plaintext)

    override fun open(
        key: ByteArray,
        nonce: ByteArray,
        ciphertext: ByteArray,
        associatedData: ByteArray,
    ): ByteArray? =
        try {
            gcm(Cipher.DECRYPT_MODE, key, nonce, associatedData).doFinal(ciphertext)
        } catch (e: AEADBadTagException) {
            null
        } catch (e: GeneralSecurityException) {
            null
        }

    private fun gcm(
        mode: Int,
        key: ByteArray,
        nonce: ByteArray,
        associatedData: ByteArray,
    ): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
            updateAAD(associatedData)
        }
}
