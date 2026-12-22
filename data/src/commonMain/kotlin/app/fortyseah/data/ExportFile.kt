package app.fortyseah.data

/** Why an export file could not be opened. */
class ExportFileException(
    val reason: Reason,
) : Exception(reason.name) {
    enum class Reason { NOT_AN_EXPORT, TOO_NEW, WRONG_PASSPHRASE }
}

/** The encrypted export; its layout is in docs/FILE-FORMATS.md. */
object ExportFile {
    const val FORMAT_VERSION: Int = 1

    /** OWASP's 2023 figure for PBKDF2-HMAC-SHA256. About a second on a mid-range phone. */
    const val ITERATIONS: Int = 600_000

    /** A file asking for more than this is refused, so a crafted file cannot hang the phone. */
    const val MAX_ITERATIONS: Int = 10_000_000

    const val MIN_PASSPHRASE: Int = 8

    /** An export is far smaller than this; a bigger file is not one, so it is not read. */
    const val MAX_BYTES: Long = 50L * 1024 * 1024

    /**
     * The passphrase each phone's [PhoneCrypto.deriveKey] starts from. Empty is refused, as Android's PBKDF2 does;
     * half of a surrogate pair, where providers differ, becomes the "?" the app has always derived the key from.
     */
    internal fun passphraseText(passphrase: String): String {
        require(passphrase.isNotEmpty()) { "Empty passphrase" }
        return passphrase.replace(LONE_SURROGATE, "?")
    }

    // A surrogate in a pair is part of one code point, so only a lone one is of the category Cs.
    private val LONE_SURROGATE = Regex("\\p{Cs}")

    private val MAGIC = "40seahX\n".encodeToByteArray()
    private const val KDF_PBKDF2_SHA256: Byte = 1
    private const val SALT = 16
    private val HEADER = MAGIC.size + 2 + 4 + SALT + PhoneCrypto.NONCE

    fun seal(
        text: String,
        passphrase: String,
        crypto: PhoneCrypto,
        iterations: Int = ITERATIONS,
    ): ByteArray {
        require(iterations in 1..MAX_ITERATIONS)
        val salt = crypto.random(SALT)
        val nonce = crypto.random(PhoneCrypto.NONCE)
        val header = MAGIC + byteArrayOf(FORMAT_VERSION.toByte(), KDF_PBKDF2_SHA256) + int(iterations) + salt + nonce
        val key = crypto.deriveKey(passphrase, salt, iterations, PhoneCrypto.KEY)
        try {
            return header + crypto.seal(key, nonce, text.encodeToByteArray(), header)
        } finally {
            key.fill(0)
        }
    }

    /** The JSON inside [file]; throws [ExportFileException]. */
    fun open(
        file: ByteArray,
        passphrase: String,
        crypto: PhoneCrypto,
    ): String {
        if (file.size < HEADER + PhoneCrypto.TAG || !file.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) {
            throw ExportFileException(ExportFileException.Reason.NOT_AN_EXPORT)
        }
        var at = MAGIC.size
        val version = file[at++].toUByte().toInt()
        val kdf = file[at++]
        if (version > FORMAT_VERSION || kdf != KDF_PBKDF2_SHA256) {
            throw ExportFileException(ExportFileException.Reason.TOO_NEW)
        }
        if (version < 1) throw ExportFileException(ExportFileException.Reason.NOT_AN_EXPORT)
        val iterations =
            (0 until 4).fold(0) { n, i -> (n shl 8) or file[at + i].toUByte().toInt() }
        at += 4
        if (iterations !in 1..MAX_ITERATIONS) throw ExportFileException(ExportFileException.Reason.NOT_AN_EXPORT)
        val salt = file.copyOfRange(at, at + SALT)
        at += SALT
        val nonce = file.copyOfRange(at, at + PhoneCrypto.NONCE)
        at += PhoneCrypto.NONCE
        val header = file.copyOfRange(0, at)
        val key = crypto.deriveKey(passphrase, salt, iterations, PhoneCrypto.KEY)
        val plain =
            try {
                crypto.open(key, nonce, file.copyOfRange(at, file.size), header)
            } finally {
                key.fill(0)
            } ?: throw ExportFileException(ExportFileException.Reason.WRONG_PASSPHRASE)
        return plain.decodeToString()
    }

    private fun int(value: Int): ByteArray =
        byteArrayOf((value ushr 24).toByte(), (value ushr 16).toByte(), (value ushr 8).toByte(), value.toByte())
}
