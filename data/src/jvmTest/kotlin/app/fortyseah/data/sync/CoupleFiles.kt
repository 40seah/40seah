package app.fortyseah.data.sync

import app.fortyseah.data.ChangeRecord
import app.fortyseah.data.JcaPhoneCrypto
import app.fortyseah.data.LocalStore
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.recordJson
import app.fortyseah.engine.Engine
import app.fortyseah.testing.Couple
import app.fortyseah.testing.MemoryRelay.Call
import app.fortyseah.testing.SharingTestPhone
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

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

/** The relay took each note of [phone], which once it saw them there an hour later keeps nothing but [rest]. */
internal suspend fun Couple.assertNotesAreOut(
    phone: SharingTestPhone,
    rest: ShareState = ShareState(),
    message: String? = null,
) {
    val state = phone.store.shareState
    assertTrue(state.waitingNotes.all { it.left != null }, listOfNotNull(message, state.waitingNotes).joinToString())
    assertEquals(rest, state.copy(waitingNotes = emptyList(), lastFailure = null), message)
    clock.advance(1.hours)
    phone.sharing.sync()
    assertEquals(rest, phone.store.shareState, message)
}

/** What the relay holds in [box]. */
internal fun Couple.opened(box: Box): Opened =
    SealedFile.open(assertNotNull(relay.files[box.name]), box, JcaPhoneCrypto)

/** [test] on a couple that has paired, with no request counted yet. */
internal fun Couple.paired(test: suspend TestScope.() -> Unit) =
    runTest {
        pair()
        relay.calls.clear()
        test()
    }

/** Her phone sends, his takes it, and hers reads his receipt. */
internal suspend fun Couple.bothSync() {
    herSharing.sync()
    hisSharing.sync()
    herSharing.sync()
}

/** Someone else answers [code] on this relay, with [key]; whether they were the first. */
internal suspend fun Relay.someoneAnswers(
    code: ShownCode,
    key: ByteArray = Random.nextBytes(65),
) = putPairing(pairingBox(JcaPhoneCrypto, code.keys.publicKey), key)

/** What his page says while all is well: her calendar just came, or was here already. */
internal val ALL_IS_WELL = setOf(SharingLine.UPDATED, SharingLine.NO_CHANGES)

/** Both phones say, with no dot, that they hold the same calendar, and they do. */
internal fun Couple.assertBothMatch(
    his: SharingTestPhone = hisPhone,
    message: String? = null,
) {
    assertEquals(SharingLine.MATCHED to false, herSharing.status().run { line to dot }, message)
    assertEquals(true to false, his.sharing.status().run { (line in ALL_IS_WELL) to dot }, message)
    assertEquals(hers.currentCalendar(), his.store.currentCalendar(), message)
}

/** She shares by the code of [other], and does not hear that her answer to it arrived. Gives the code. */
internal suspend fun Couple.shareUnheard(other: SharingTestPhone = hisPhone): ShownCode {
    val code = other.sharing.newCode()
    relay.loseAnswerTo(Call.PUT_PAIRING)
    assertEquals(ShareResult.WAITING, herSharing.share(code.text))
    return code
}

/** The relay holds the [note] in [box]. */
internal fun Couple.assertNote(
    note: Note,
    box: Box,
) = assertEquals(note, assertIs<Opened.Over>(opened(box)).note)
