package app.fortyseah.data

import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.text.Normalizer
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

actual fun exportCipher(): ExportCipher? = JcaExportCipher

/**
 * [ExportCipher] on the JVM's own crypto (on Android, the platform's). PBKDF2 is written out over HMAC-SHA256
 * rather than through PBEKeySpec, whose character encoding differs between providers: the passphrase is always the
 * UTF-8 bytes of its NFC form, so a file made on one phone opens on any other.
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
        val password = Normalizer.normalize(passphrase, Normalizer.Form.NFC).encodeToByteArray()
        val mac = Mac.getInstance("HmacSHA256")
        // HMAC pads its key with zeros, so one zero byte is the same key as none (which SecretKeySpec refuses).
        mac.init(SecretKeySpec(if (password.isEmpty()) ByteArray(1) else password, "HmacSHA256"))
        password.fill(0)
        val out = ByteArray(size)
        var block = 1
        var at = 0
        while (at < size) {
            mac.update(salt)
            mac.update(
                byteArrayOf(
                    (block ushr 24).toByte(),
                    (block ushr 16).toByte(),
                    (block ushr 8).toByte(),
                    block.toByte(),
                ),
            )
            var u = mac.doFinal()
            val t = u.copyOf()
            repeat(iterations - 1) {
                u = mac.doFinal(u)
                for (i in t.indices) t[i] = (t[i].toInt() xor u[i].toInt()).toByte()
            }
            t.copyInto(out, at, 0, minOf(t.size, size - at))
            at += t.size
            block++
        }
        return out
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
