package app.fortyseah.data

import java.math.BigInteger
import java.security.AlgorithmParameters
import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.interfaces.ECPrivateKey
import java.security.interfaces.ECPublicKey
import java.security.spec.ECFieldFp
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECParameterSpec
import java.security.spec.ECPoint
import java.security.spec.ECPrivateKeySpec
import java.security.spec.ECPublicKeySpec
import java.text.Normalizer
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

actual fun phoneCrypto(): PhoneCrypto? = JcaPhoneCrypto

/**
 * The provider's PBKDF2WithHmacSHA256 reads the passphrase as UTF-8 everywhere the app runs (ADR 0025); NFC makes a
 * file open on any phone.
 */
internal object JcaPhoneCrypto : PhoneCrypto {
    private val random = SecureRandom()

    override fun random(size: Int): ByteArray = ByteArray(size).also { random.nextBytes(it) }

    override fun deriveKey(
        passphrase: String,
        salt: ByteArray,
        iterations: Int,
        size: Int,
    ): ByteArray {
        val chars = Normalizer.normalize(ExportFile.passphraseText(passphrase), Normalizer.Form.NFC).toCharArray()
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

    override fun sha256(data: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(data)

    override fun hmacSha256(
        key: ByteArray,
        data: ByteArray,
    ): ByteArray =
        Mac.getInstance("HmacSHA256").run {
            init(SecretKeySpec(key, "HmacSHA256"))
            doFinal(data)
        }

    private val p256 = ECGenParameterSpec("secp256r1")
    private val curve: ECParameterSpec by lazy {
        AlgorithmParameters.getInstance("EC").run {
            init(p256)
            getParameterSpec(ECParameterSpec::class.java)
        }
    }

    override fun newKeyPair(): KeyPair {
        val pair = KeyPairGenerator.getInstance("EC").apply { initialize(p256) }.generateKeyPair()
        val point = (pair.public as ECPublicKey).w
        val publicKey = byteArrayOf(4) + point.affineX.bytes() + point.affineY.bytes()
        return KeyPair(publicKey, publicKey + (pair.private as ECPrivateKey).s.bytes())
    }

    override fun agree(
        privateKey: ByteArray,
        theirPublicKey: ByteArray,
    ): ByteArray? {
        val point = point(theirPublicKey) ?: return null
        val secret = privateKey.number(PhoneCrypto.PUBLIC_KEY)
        val keys = KeyFactory.getInstance("EC")
        return KeyAgreement.getInstance("ECDH").run {
            init(keys.generatePrivate(ECPrivateKeySpec(secret, curve)))
            doPhase(keys.generatePublic(ECPublicKeySpec(point, curve)), true)
            generateSecret()
        }
    }

    /** The point of [publicKey], or null when it is not on the curve, which not every provider checks. */
    private fun point(publicKey: ByteArray): ECPoint? {
        if (!isPublicKeyForm(publicKey)) return null
        val x = publicKey.number(1)
        val y = publicKey.number(1 + NUMBER)
        val prime = (curve.curve.field as ECFieldFp).p
        val onCurve = (y * y - (x * x + curve.curve.a) * x - curve.curve.b).mod(prime) == BigInteger.ZERO
        return ECPoint(x, y).takeIf { onCurve && x < prime && y < prime }
    }

    /** The bytes of one of P-256's numbers. */
    private const val NUMBER = 32

    private fun ByteArray.number(at: Int) = BigInteger(1, copyOfRange(at, at + NUMBER))

    /** Always [NUMBER] bytes: BigInteger's own may have a sign byte more, or lack the zeros in front. */
    private fun BigInteger.bytes(): ByteArray {
        val bytes = toByteArray().takeLast(NUMBER)
        return ByteArray(NUMBER - bytes.size) + bytes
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
