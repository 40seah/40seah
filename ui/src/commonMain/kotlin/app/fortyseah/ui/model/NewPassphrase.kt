package app.fortyseah.ui.model

import app.fortyseah.data.ExportFile

/**
 * The Export card's passphrase, typed twice; not a data class, so its text never holds it. A repeat still being
 * typed toward it is no mismatch, and a short passphrase is a problem only once its repeat has begun.
 */
class NewPassphrase(
    val passphrase: String,
    val repeat: String,
) {
    private val longEnough: Boolean get() = passphrase.length >= ExportFile.MIN_PASSPHRASE

    val tooShort: Boolean get() = !longEnough && repeat.isNotEmpty()

    val mismatch: Boolean get() = !passphrase.startsWith(repeat)

    val ready: Boolean get() = longEnough && repeat == passphrase
}
