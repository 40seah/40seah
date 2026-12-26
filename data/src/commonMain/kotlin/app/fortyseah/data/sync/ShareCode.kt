package app.fortyseah.data.sync

import app.fortyseah.data.NewerDataException
import app.fortyseah.data.PhoneCrypto
import app.fortyseah.engine.time.validOrNull
import kotlin.io.encoding.Base64

internal val base64Url = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)

/**
 * The QR code on his screen: his public key, and the [relay] both phones use, "" for the standard server, so that an
 * app update can move it. Its form is in docs/FILE-FORMATS.md.
 */
class ShareCode(
    val publicKey: ByteArray,
    val relay: String,
) {
    init {
        require(publicKey.size == PhoneCrypto.PUBLIC_KEY) { "Not a public key" }
        require(relay.isEmpty() || relay == serverAddress(relay)) { "Not a server's address" }
    }

    fun encode(): String =
        base64Url.encode(byteArrayOf(FORMAT.toByte()) + publicKey + relay.length.toByte() + relay.encodeToByteArray())

    companion object {
        private const val FORMAT = 1
        private const val RELAY_LENGTH = 1 + PhoneCrypto.PUBLIC_KEY
        private const val RELAY = RELAY_LENGTH + 1

        /** The code in [text], or null when it is none; throws [NewerDataException] for one of a newer format. */
        fun decode(text: String): ShareCode? {
            val bytes = validOrNull { base64Url.decode(text) } ?: return null
            val format = bytes.firstOrNull()?.toUByte()?.toInt() ?: return null
            if (format > FORMAT) throw NewerDataException("A code of format $format. Update the app.")
            if (format < FORMAT || bytes.size < RELAY) return null
            if (bytes.size != RELAY + bytes[RELAY_LENGTH].toUByte().toInt()) return null
            val relay = bytes.decodeToString(startIndex = RELAY)
            val address = if (relay.isEmpty()) relay else serverAddress(relay) ?: return null
            return ShareCode(bytes.copyOfRange(1, RELAY_LENGTH), address)
        }
    }
}

/** What a code's one length byte allows. */
private const val LONGEST_ADDRESS = 255

// No user name, query or fragment, and only plain letters. Kotlin has no URL parser that both phones share.
private val ADDRESS = Regex("""https://[A-Za-z0-9][A-Za-z0-9.-]*(?::([0-9]{1,5}))?(/[A-Za-z0-9._~/-]*)?""")

private const val LAST_PORT = 65_535

/** [text] as a server's address: https, without a trailing slash. Null when it is none. */
fun serverAddress(text: String): String? {
    val address = text.trimEnd('/').takeIf { it.length <= LONGEST_ADDRESS } ?: return null
    val port = (ADDRESS.matchEntire(address) ?: return null).groupValues[1]
    // Java throws for a port past the last, as if the app were at fault.
    return address.takeIf { port.isEmpty() || port.toInt() <= LAST_PORT }
}
