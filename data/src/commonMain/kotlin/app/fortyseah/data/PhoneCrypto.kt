package app.fortyseah.data

/**
 * The phone's own crypto, all of it standard (NIST SP 800-38D and 800-56A, FIPS 180-4, RFC 2104 and 8018) and built
 * into Android and iOS, so the app ships no crypto library of its own.
 */
interface PhoneCrypto {
    fun random(size: Int): ByteArray

    /**
     * PBKDF2-HMAC-SHA256 of the UTF-8 bytes of [passphrase] in Unicode NFC, [size] bytes long. The passphrase is
     * never empty: the screens ask for one, and Android's own PBKDF2 refuses an empty one.
     */
    fun deriveKey(
        passphrase: String,
        salt: ByteArray,
        iterations: Int,
        size: Int,
    ): ByteArray

    /** AES-GCM: the ciphertext with its 16-byte tag at the end. */
    fun seal(
        key: ByteArray,
        nonce: ByteArray,
        plaintext: ByteArray,
        associatedData: ByteArray,
    ): ByteArray

    /** AES-GCM; null when the tag does not match (a wrong passphrase or a changed file). */
    fun open(
        key: ByteArray,
        nonce: ByteArray,
        ciphertext: ByteArray,
        associatedData: ByteArray,
    ): ByteArray?

    fun sha256(data: ByteArray): ByteArray

    /** [key] is never empty: Java's own HMAC refuses an empty one. */
    fun hmacSha256(
        key: ByteArray,
        data: ByteArray,
    ): ByteArray

    /** A new P-256 key pair, which the phone keeps nowhere. */
    fun newKeyPair(): KeyPair

    /** P-256 key agreement: the 32 bytes both phones reach, or null when [theirPublicKey] is not on the curve. */
    fun agree(
        privateKey: ByteArray,
        theirPublicKey: ByteArray,
    ): ByteArray?

    companion object {
        /** The sizes in bytes of an AES-256 key, and of AES-GCM's nonce and tag. */
        const val KEY = 32
        const val NONCE = 12
        const val TAG = 16

        const val PUBLIC_KEY = 65
    }
}

/** In X9.63's form: 65 bytes, 04 and the point's two numbers; and 97, the public key and then the secret number. */
class KeyPair(
    val publicKey: ByteArray,
    val privateKey: ByteArray,
)

/** The phone's crypto, or null where it is not built yet. */
expect fun phoneCrypto(): PhoneCrypto?

/** Whether [key] has a public key's form; only [PhoneCrypto.agree] tells whether it is on the curve. */
internal fun isPublicKeyForm(key: ByteArray): Boolean = key.size == PhoneCrypto.PUBLIC_KEY && key[0] == 4.toByte()

/** [PhoneCrypto.seal] under a new random nonce, which goes first. */
internal fun PhoneCrypto.sealWithNonce(
    key: ByteArray,
    plaintext: ByteArray,
    associatedData: ByteArray = ByteArray(0),
): ByteArray {
    val nonce = random(PhoneCrypto.NONCE)
    return nonce + seal(key, nonce, plaintext, associatedData)
}

/** Opens what [sealWithNonce] made; null for anything else. */
internal fun PhoneCrypto.openWithNonce(
    key: ByteArray,
    sealed: ByteArray,
    associatedData: ByteArray = ByteArray(0),
): ByteArray? {
    if (sealed.size < PhoneCrypto.NONCE + PhoneCrypto.TAG) return null
    val ciphertext = sealed.copyOfRange(PhoneCrypto.NONCE, sealed.size)
    return open(key, sealed.copyOf(PhoneCrypto.NONCE), ciphertext, associatedData)
}

/** Four bytes, the highest first, as every number is written in what is sealed or hashed. */
internal fun Int.bigEndian(): ByteArray =
    byteArrayOf((this ushr 24).toByte(), (this ushr 16).toByte(), (this ushr 8).toByte(), toByte())
