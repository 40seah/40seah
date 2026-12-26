package app.fortyseah.data.sync

import app.fortyseah.data.PhoneCrypto

/** A place on the relay: its [name] there, and the [key] that seals what is put in it. */
class Box(
    val name: String,
    val key: ByteArray,
)

/** Her [calendar] to him and his [receipt] to her: a key each, so neither passes for the other. */
class ShareKeys(
    val calendar: Box,
    val receipt: Box,
)

/** Secrets to be overwritten in memory; [wiping] does it. */
internal class Secrets {
    private val all = mutableListOf<ByteArray>()

    fun keep(secret: ByteArray): ByteArray = secret.also { all += it }

    fun keep(keys: ShareKeys): ShareKeys = keys.also { all += listOf(it.calendar.key, it.receipt.key) }

    fun wipe() = all.forEach { it.fill(0) }
}

/**
 * Runs [use], and wipes what it kept, also when it fails or is cancelled. Keep a secret where it is made: one that is on
 * its way back from the background when the call is cancelled never arrives.
 */
internal suspend fun <T> wiping(use: suspend (Secrets) -> T): T {
    val secrets = Secrets()
    try {
        return use(secrets)
    } finally {
        secrets.wipe()
    }
}

/** The one secret everything else comes from. Bound to both public keys, so without his, off his screen, none has it. */
fun shareRoot(
    crypto: PhoneCrypto,
    agreed: ByteArray,
    hisPublicKey: ByteArray,
    herPublicKey: ByteArray,
): ByteArray = hkdfExtract(crypto, salt = hisPublicKey + herPublicKey, input = agreed)

// The labels are part of the format: another word gives other keys, and the phones no longer meet.
fun shareKeys(
    crypto: PhoneCrypto,
    root: ByteArray,
): ShareKeys {
    fun derived(label: String) = hkdfExpand(crypto, root, label.encodeToByteArray())
    return ShareKeys(
        calendar = Box(base64Url.encode(derived("40seah calendar box 1")), derived("40seah calendar key 1")),
        receipt = Box(base64Url.encode(derived("40seah receipt box 1")), derived("40seah receipt key 1")),
    )
}

/** The name of the box where her phone leaves her public key for the phone that shows [hisPublicKey]. */
fun pairingBox(
    crypto: PhoneCrypto,
    hisPublicKey: ByteArray,
): String = base64Url.encode(crypto.hmacSha256("40seah pairing 1".encodeToByteArray(), hisPublicKey))

// HKDF (RFC 5869) over the phone's own HMAC, since Android has none of its own.
internal fun hkdfExtract(
    crypto: PhoneCrypto,
    salt: ByteArray,
    input: ByteArray,
): ByteArray = crypto.hmacSha256(salt, input)

/** 32 bytes, all that is ever asked for: the first block of HKDF's output, so one HMAC. */
internal fun hkdfExpand(
    crypto: PhoneCrypto,
    root: ByteArray,
    info: ByteArray,
): ByteArray = crypto.hmacSha256(root, info + 1)
