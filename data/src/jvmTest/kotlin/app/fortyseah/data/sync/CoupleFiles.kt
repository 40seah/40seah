package app.fortyseah.data.sync

import app.fortyseah.data.ChangeRecord
import app.fortyseah.data.JcaPhoneCrypto
import app.fortyseah.data.LocalStore
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.recordJson
import app.fortyseah.engine.Engine
import app.fortyseah.testing.Couple
import kotlin.random.Random
import kotlin.test.assertIs
import kotlin.test.assertNotNull

// What the sharing tests read and forge on the relay with the couple's own keys.

internal val Couple.sending get() = assertIs<Sending>(hers.shareState.pairing)
internal val Couple.showing get() = assertIs<Showing>(his.shareState.pairing)

/** The keys both phones hold, taken from whichever still has them. */
internal fun Couple.keys(): ShareKeys {
    val (phone, link) = if (hers.shareState.pairing != null) herPhone to sending.link else hisPhone to showing.link
    return shareKeys(JcaPhoneCrypto, assertNotNull(phone.lock.unlock(base64Url.decode(link.lockedRoot))))
}

/** Puts a calendar on the relay as her phone would send it. */
internal fun Couple.sendByHand(
    number: Long,
    records: List<ChangeRecord> = hers.currentCalendar(),
    rules: Int = Engine.RULES_NUMBER,
    format: Int = LocalStore.SYNC_FORMAT_VERSION,
) {
    val file = CalendarFile(number, clock.now().toEpochMilliseconds(), rules, RecordsFile.write(records, format))
    putByHand(keys().calendar, recordJson.encodeToString(file))
}

/** Puts a receipt on the relay as his phone would send it. */
internal fun Couple.answerByHand(receipt: Receipt) = putByHand(keys().receipt, recordJson.encodeToString(receipt))

internal fun Couple.putByHand(
    box: Box,
    text: String,
) = relay.files.set(box.name, SealedFile.seal(text, box, JcaPhoneCrypto))

/** What the relay holds in [box]. */
internal fun Couple.opened(box: Box): Opened =
    SealedFile.open(assertNotNull(relay.files[box.name]), box, JcaPhoneCrypto)

/** An entry whose synthetic note no compression makes small enough for the relay. */
internal fun Couple.sheAddsTooMuch() = sheAdds(note = base64Url.encode(Random.nextBytes(2 * SealedFile.MAX_BYTES)))
