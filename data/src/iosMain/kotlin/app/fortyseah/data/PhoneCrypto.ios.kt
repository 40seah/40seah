package app.fortyseah.data

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.MemScope
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.cValuesOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.refTo
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CCHmac
import platform.CoreCrypto.CCKeyDerivationPBKDF
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.CoreCrypto.kCCHmacAlgSHA256
import platform.CoreCrypto.kCCPBKDF2
import platform.CoreCrypto.kCCPRFHmacAlgSHA256
import platform.CoreCrypto.kCCSuccess
import platform.CoreFoundation.CFNumberCreate
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.kCFNumberIntType
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Foundation.precomposedStringWithCanonicalMapping
import platform.Security.SecKeyCopyExternalRepresentation
import platform.Security.SecKeyCopyKeyExchangeResult
import platform.Security.SecKeyCreateRandomKey
import platform.Security.SecKeyCreateWithData
import platform.Security.SecKeyRef
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecAttrKeyClass
import platform.Security.kSecAttrKeyClassPrivate
import platform.Security.kSecAttrKeyClassPublic
import platform.Security.kSecAttrKeySizeInBits
import platform.Security.kSecAttrKeyType
import platform.Security.kSecAttrKeyTypeECSECPrimeRandom
import platform.Security.kSecKeyAlgorithmECDHKeyExchangeStandard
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

private var crypto: PhoneCrypto? = null

/** Turns export and sharing on: called once by the iPhone app when it starts. */
fun useAesGcm(gcm: AesGcm) {
    crypto = ApplePhoneCrypto(gcm)
}

actual fun phoneCrypto(): PhoneCrypto? = crypto

/** CommonCrypto's PBKDF2-HMAC-SHA256, from the same bytes as Android: [ExportFile.passphraseText] in NFC, UTF-8. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun pbkdf2Sha256(
    passphrase: String,
    salt: ByteArray,
    iterations: Int,
    size: Int,
): ByteArray {
    val text = NSString.create(string = ExportFile.passphraseText(passphrase)).precomposedStringWithCanonicalMapping()
    val bytes = text.encodeToByteArray().toNSData()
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

/** CommonCrypto's PBKDF2 and hashes, the Security framework's random bytes and P-256, and CryptoKit's AES-GCM. */
@OptIn(ExperimentalForeignApi::class)
internal class ApplePhoneCrypto(
    private val gcm: AesGcm,
) : PhoneCrypto {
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

    override fun sha256(data: ByteArray): ByteArray =
        ByteArray(CC_SHA256_DIGEST_LENGTH).also { hash ->
            hash.usePinned { CC_SHA256(data.orNull(), data.size.convert(), it.addressOf(0).reinterpret()) }
        }

    override fun hmacSha256(
        key: ByteArray,
        data: ByteArray,
    ): ByteArray =
        ByteArray(CC_SHA256_DIGEST_LENGTH).also {
            CCHmac(kCCHmacAlgSHA256, key.orNull(), key.size.convert(), data.orNull(), data.size.convert(), it.refTo(0))
        }

    /** An empty array has no first byte to point at. */
    private fun ByteArray.orNull() = if (isEmpty()) null else refTo(0)

    override fun newKeyPair(): KeyPair =
        memScoped {
            val size = owned(CFNumberCreate(null, kCFNumberIntType, cValuesOf(KEY_BITS)))
            val parameters =
                cfDictionary(kSecAttrKeyType to kSecAttrKeyTypeECSECPrimeRandom, kSecAttrKeySizeInBits to size)
            val key = checkNotNull(owned(SecKeyCreateRandomKey(parameters, null))) { "No new key" }
            val bytes = checkNotNull(owned(SecKeyCopyExternalRepresentation(key, null))) { "No bytes of a new key" }
            bytes.toByteArray().let { KeyPair(it.copyOf(PhoneCrypto.PUBLIC_KEY), it) }
        }

    override fun agree(
        privateKey: ByteArray,
        theirPublicKey: ByteArray,
    ): ByteArray? =
        memScoped {
            if (!isPublicKeyForm(theirPublicKey)) return null
            val mine = checkNotNull(key(privateKey, kSecAttrKeyClassPrivate)) { "Not a private key" }
            val theirs = key(theirPublicKey, kSecAttrKeyClassPublic) ?: return null
            val agreed =
                SecKeyCopyKeyExchangeResult(
                    mine,
                    kSecKeyAlgorithmECDHKeyExchangeStandard,
                    theirs,
                    cfDictionary(),
                    null,
                )
            owned(agreed)?.toByteArray()
        }

    private fun MemScope.key(
        bytes: ByteArray,
        keyClass: CFStringRef?,
    ): SecKeyRef? {
        val attributes = cfDictionary(kSecAttrKeyType to kSecAttrKeyTypeECSECPrimeRandom, kSecAttrKeyClass to keyClass)
        return owned(SecKeyCreateWithData(cfData(bytes), attributes, null))
    }

    private companion object {
        const val KEY_BITS = 256
    }
}
