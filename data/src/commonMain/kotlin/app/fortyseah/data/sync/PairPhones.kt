package app.fortyseah.data.sync

import app.fortyseah.data.KeyPair
import app.fortyseah.data.NewerDataException
import kotlin.time.Duration.Companion.minutes

// Pairing, on her phone and then on his.

/** Sends her calendar to the phone whose code was [scanned]. */
internal suspend fun SharingWork.share(scanned: String): ShareResult {
    store.checkCanEdit()
    val code =
        try {
            ShareCode.decode(scanned) ?: return ShareResult.NOT_A_CODE
        } catch (e: NewerDataException) {
            return ShareResult.UPDATE_BOTH
        }
    if (state.server.isNotEmpty() && state.server != code.relay) return ShareResult.OTHER_SERVER
    val mine = inBackground { crypto.newKeyPair() }
    val agreed =
        try {
            agree(mine, code.publicKey) ?: return ShareResult.NOT_A_CODE
        } finally {
            mine.privateKey.fill(0)
        }
    beginTry()
    return try {
        withNewLink(code.relay, agreed, code.publicKey, mine.publicKey, Note.ENDED) { link, keys ->
            val box = inBackground { pairingBox(crypto, code.publicKey) }
            begin(link, keys, Answer(box, base64Url.encode(mine.publicKey)))
        }
    } catch (e: KeyLockBusy) {
        keep(e)
        ShareResult.PHONE_FAILED
    } catch (e: RelayUnreachable) {
        keep(e)
        if (e.refused) ShareResult.SERVER_BUSY else ShareResult.NO_CONNECTION
    }
}

private suspend fun SharingWork.begin(
    link: Link,
    keys: ShareKeys,
    answer: Answer,
): ShareResult {
    // On a phone where she ticked none, "none" is a setting of the phone, which the other would read as every one.
    store.settings.saveBedikahPlan(store.settings.bedikahPlan())
    val file = sealCalendar(number = 1, keys.calendar)
    if (file.tooBig) return ShareResult.TOO_BIG
    ask(link.relay) { put(link.calendarBox, file.bytes) }
    // Before the answer, so that his phone never shows her calendar while hers says that nothing is shared.
    update {
        val earlier = (pairing as? Sending)?.takeUnless { it.stoppedThere }
        val sending = Sending(link, answer, earlier, number = 1, file.checksum, file.sentAt, sentLog = file.log)
        copy(pairing = sending, endedThere = false)
    }
    var taken = false
    val sent = attempt { taken = answerTaken() }
    return when {
        !sent -> ShareResult.WAITING
        taken -> ShareResult.SHARED
        else -> ShareResult.SOMEONE_ANSWERED
    }
}

/** A code for her phone to scan. Throws [RelayUnreachable] with no connection, as his phone could not go on. */
internal suspend fun SharingWork.newCode(): ShownCode {
    check(!on) { "This phone shares already" }
    beginTry()
    val relay = state.server
    try {
        ask(relay) { has(randomName()) }
    } catch (e: RelayUnreachable) {
        keep(e)
        throw e
    }
    val keys = inBackground { crypto.newKeyPair() }
    return ShownCode(ShareCode(keys.publicKey, relay).encode(), clock.now() + CODE_SHOWN, relay, keys)
}

/** One look for the answer to [code], and then for the calendar, which takes the place of this phone's own. */
internal suspend fun SharingWork.lookForCalendar(code: ShownCode): ShowResult {
    if (code.used) return ShowResult.NOTHING_YET
    check(!on) { "This phone shares already" }
    beginTry()
    val result =
        try {
            look(code)
        } catch (e: KeyLockBusy) {
            keep(e)
            ShowResult.PHONE_FAILED
        } catch (e: RelayUnreachable) {
            keep(e)
            ShowResult.NOTHING_YET
        }
    if (result != ShowResult.NOTHING_YET && result != ShowResult.PHONE_FAILED) code.useUp()
    if (result == ShowResult.UPDATE_THIS) sendNotes()
    return result
}

private suspend fun SharingWork.look(code: ShownCode): ShowResult {
    val mine = code.keys.publicKey
    val hers = ask(code.relay) { pairing(pairingBox(crypto, mine)) } ?: return ShowResult.NOTHING_YET
    val agreed = agree(code.keys, hers) ?: return ShowResult.SOMEONE_ANSWERED
    return withNewLink(code.relay, agreed, mine, hers, Note.STOPPED) { link, keys ->
        val file = ask(link.relay) { get(link.calendarBox, tag = null) }
        val nothingYet = Showing(link, number = 0, tag = "", sentAt = 0, theirRules = 0)
        when (if (file is Fetched.File) take(file, keys.calendar, nothingYet) else Taken.NOT_HERS) {
            Taken.SHOWN -> {
                attempt { sendReceipt(keys.receipt) }
                ShowResult.SHOWN
            }

            // She stopped before he looked. His code runs out by itself.
            Taken.OVER -> {
                ShowResult.NOTHING_YET
            }

            Taken.NEWER -> {
                update { copy(waitingNotes = waitingNotes + link.waitingNote(link.receiptBox, Note.STOPPED)) }
                ShowResult.UPDATE_THIS
            }

            Taken.NOT_HERS, Taken.SAME, Taken.OLDER -> {
                ShowResult.SOMEONE_ANSWERED
            }
        }
    }
}

/**
 * Runs [use] with what the two public keys give, wiped after it, and the link to keep. Throws [KeyLockBusy] when the
 * key store cannot lock the root, before [use] runs.
 */
private suspend fun <T> SharingWork.withNewLink(
    relay: String,
    agreed: ByteArray,
    hisPublicKey: ByteArray,
    herPublicKey: ByteArray,
    mine: Note,
    use: suspend (Link, ShareKeys) -> T,
): T {
    // The iPhone keeps the key of an app that was deleted.
    val leftOver = (state.pairing as? Sending)?.stoppedThere ?: true
    var made: ShareKeys? = null
    try {
        val link =
            inBackground {
                val root = shareRoot(crypto, agreed, hisPublicKey, herPublicKey)
                try {
                    val keys = shareKeys(crypto, root).also { made = it }
                    if (leftOver) phone.lock.forget()
                    val noteBox = if (mine == Note.ENDED) keys.calendar else keys.receipt
                    Link(
                        relay,
                        base64Url.encode(phone.lock.lock(root)),
                        keys.calendar.name,
                        keys.receipt.name,
                        base64Url.encode(SealedFile.seal(mine, noteBox, crypto)),
                    )
                } finally {
                    root.fill(0)
                    agreed.fill(0)
                }
            }
        return use(link, checkNotNull(made))
    } finally {
        made?.wipe()
    }
}

private suspend fun SharingWork.agree(
    mine: KeyPair,
    theirs: ByteArray,
): ByteArray? = inBackground { crypto.agree(mine.privateKey, theirs) }

private val CODE_SHOWN = 5.minutes
