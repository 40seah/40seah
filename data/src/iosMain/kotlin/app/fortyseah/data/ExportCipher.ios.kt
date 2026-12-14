package app.fortyseah.data

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CCKeyDerivationPBKDF
import platform.CoreCrypto.kCCPBKDF2
import platform.CoreCrypto.kCCPRFHmacAlgSHA256
import platform.CoreCrypto.kCCSuccess
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Foundation.precomposedStringWithCanonicalMapping
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault
import kotlin.experimental.ExperimentalObjCName
import kotlin.native.ObjCName

/** AES-GCM, which iOS has only in CryptoKit: the app's Swift code supplies it through [useAesGcm] at start. */
@OptIn(ExperimentalObjCName::class)
@ObjCName("AesGcm", exact = true)
interface AesGcm {
    /** The ciphertext with its 16-byte tag at the end; null if CryptoKit refuses the key or nonce. */
    fun seal(
        key: NSData,
        nonce: NSData,
        plaintext: NSData,
        associatedData: NSData,
    ): NSData?

    /** Null when the tag does not match. */
    fun open(
        key: NSData,
        nonce: NSData,
        ciphertext: NSData,
        associatedData: NSData,
    ): NSData?
}

private var cipher: ExportCipher? = null

/** Turns export on: called once by the iPhone app when it starts. */
fun useAesGcm(gcm: AesGcm) {
    cipher = AppleExportCipher(gcm)
}

actual fun exportCipher(): ExportCipher? = cipher

/**
 * CommonCrypto's PBKDF2-HMAC-SHA256, from the same bytes as Android: the passphrase in NFC, UTF-8, with half of a
 * surrogate pair as '?' (the lossy conversion's stand-in, as Java's).
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun pbkdf2Sha256(
    passphrase: String,
    salt: ByteArray,
    iterations: Int,
    size: Int,
): ByteArray {
    ExportFile.requirePassphrase(passphrase)
    val nfc = NSString.create(string = passphrase).precomposedStringWithCanonicalMapping()
    val bytes = checkNotNull(NSString.create(string = nfc).dataUsingEncoding(NSUTF8StringEncoding, true))
    val key = ByteArray(size)
    val status =
        salt.usePinned { s ->
            key.usePinned { out ->
                CCKeyDerivationPBKDF(
                    kCCPBKDF2,
                    bytes.bytes?.reinterpret(),
                    bytes.length,
                    s.addressOf(0).reinterpret(),
                    salt.size.convert(),
                    kCCPRFHmacAlgSHA256,
                    iterations.convert(),
                    out.addressOf(0).reinterpret(),
                    size.convert(),
                )
            }
        }
    check(status == kCCSuccess) { "PBKDF2 failed: $status" }
    return key
}

/** The phone's own crypto: CommonCrypto's PBKDF2, the Security framework's random bytes and CryptoKit's AES-GCM. */
@OptIn(ExperimentalForeignApi::class)
private class AppleExportCipher(
    private val gcm: AesGcm,
) : ExportCipher {
    override fun random(size: Int): ByteArray =
        ByteArray(size).also { bytes ->
            val status = bytes.usePinned { SecRandomCopyBytes(kSecRandomDefault, size.convert(), it.addressOf(0)) }
            check(status == errSecSuccess) { "No random bytes: $status" }
        }

    override fun deriveKey(
        passphrase: String,
        salt: ByteArray,
        iterations: Int,
        size: Int,
    ): ByteArray = pbkdf2Sha256(passphrase, salt, iterations, size)

    override fun seal(
        key: ByteArray,
        nonce: ByteArray,
        plaintext: ByteArray,
        associatedData: ByteArray,
    ): ByteArray {
        val sealed = gcm.seal(key.toNSData(), nonce.toNSData(), plaintext.toNSData(), associatedData.toNSData())
        return checkNotNull(sealed) { "AES-GCM refused the key or nonce" }.toByteArray()
    }

    override fun open(
        key: ByteArray,
        nonce: ByteArray,
        ciphertext: ByteArray,
        associatedData: ByteArray,
    ): ByteArray? =
        gcm.open(key.toNSData(), nonce.toNSData(), ciphertext.toNSData(), associatedData.toNSData())?.toByteArray()
}
