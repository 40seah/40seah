package app.fortyseah.data.sync

import app.fortyseah.data.KeyPair
import app.fortyseah.data.NewerDataException
import kotlinx.coroutines.CancellationException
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
    beginTry()
    var result = ShareResult.WAITING
    return when (failureOf { result = shareWith(code) }) {
        null -> result
        Failure.NO_ANSWER -> ShareResult.NO_CONNECTION
        Failure.REFUSED -> ShareResult.SERVER_BUSY
        Failure.PHONE -> ShareResult.PHONE_FAILED
    }.also {
        // A code that came to nothing says nothing of the sharing there was.
        if (it != ShareResult.SHARED && it != ShareResult.WAITING) asked = false
    }
}

private suspend fun SharingWork.shareWith(code: ShareCode): ShareResult {
    val box = inBackground { pairingBox(crypto, code.publicKey) }
    // The same code once more: her answer to it may have got through, and only a new one would be refused.
    val same = (state.pairing as? Sending)?.takeIf { it.pairingBox == box }
    if (same != null) return if (same.answer == null && !same.stoppedThere) ShareResult.SHARED else answered()
    return wiping { secrets ->
        val mine = inBackground { crypto.newKeyPair().also { secrets.keep(it.privateKey) } }
        val agreed = agree(mine, code.publicKey, secrets) ?: return@wiping ShareResult.NOT_A_CODE
        val (link, keys) = newLink(code.relay, agreed, code.publicKey, mine.publicKey, Note.ENDED, secrets)
        begin(link, keys, box, base64Url.encode(mine.publicKey))
    }
}

private suspend fun SharingWork.begin(
    link: Link,
    keys: ShareKeys,
    pairingBox: String,
    answer: String,
): ShareResult {
    // On a phone where she ticked none, "none" is a setting of the phone, which the other would read as every one.
    store.settings.saveBedikahPlan(store.settings.bedikahPlan())
    val file = sealCalendar(number = 1, keys.calendar)
    if (file.tooBig) return ShareResult.TOO_BIG
    beginning = link
    try {
        ask(link.relay) { put(link.calendarBox, file.bytes) }
        // Before the answer, so that his phone never shows her calendar while hers says that nothing is shared.
        update {
            val earlier = (pairing as? Sending)?.takeUnless { it.stoppedThere }
            val sending =
                Sending(
                    link,
                    pairingBox,
                    answer,
                    earlier,
                    number = 1,
                    file.checksum,
                    file.sentAt,
                    sentLog = file.log,
                    silentSince = file.sentAt,
                )
            copy(pairing = sending, endedThere = false, notReceived = false)
        }
    } finally {
        beginning = null
    }
    return answered()
}

private suspend fun SharingWork.answered(): ShareResult {
    var taken = false
    val sent = attempt { taken = answerTaken(scanned = true) }
    return when {
        !sent -> ShareResult.WAITING
        taken -> ShareResult.SHARED
        else -> ShareResult.SOMEONE_ANSWERED
    }
}

/**
 * A code for her phone to scan. Throws [RelayUnreachable] with no connection, as his phone could not go on. It does not
 * wait its turn, so it leaves alone what a running call keeps, all but the last failure.
 */
internal suspend fun SharingWork.newCode(): ShownCode {
    check(!on) { "This phone shares already" }
    val relay = state.server
    try {
        request(relay) { has(randomName()) }
    } catch (e: RelayUnreachable) {
        keep(e)
        throw e
    }
    var code: ShownCode? = null
    try {
        inBackground {
            val keys = crypto.newKeyPair()
            code = ShownCode(ShareCode(keys.publicKey, relay).encode(), clock.now() + CODE_SHOWN, relay, keys)
        }
        return checkNotNull(code)
    } catch (e: CancellationException) {
        code?.forget()
        throw e
    }
}

/** One look for the answer to [code], and then for the calendar, which takes the place of this phone's own. */
internal suspend fun SharingWork.lookForCalendar(code: ShownCode): ShowResult {
    code.outcome?.let { return it }
    check(!on) { "This phone shares already" }
    beginTry()
    var result = ShowResult.NOTHING_YET
    val failure = failureOf { result = look(code) }.also(::ended)
    // He may have left the page meanwhile.
    return code.outcome ?: if (failure == Failure.PHONE) ShowResult.PHONE_FAILED else result
}

private suspend fun SharingWork.look(code: ShownCode): ShowResult =
    wiping { secrets ->
        val mine = code.keys.publicKey
        val hers = ask(code.relay) { pairing(pairingBox(crypto, mine)) } ?: return@wiping ShowResult.NOTHING_YET
        // Its key is gone. After this he may still leave, so what goes on uses a copy.
        if (code.outcome != null) return@wiping ShowResult.NOTHING_YET
        val keyPair = KeyPair(mine, secrets.keep(code.keys.privateKey.copyOf()))
        val agreed = agree(keyPair, hers, secrets) ?: return@wiping code.settled(ShowResult.SOMEONE_ANSWERED)
        val (link, keys) = newLink(code.relay, agreed, mine, hers, Note.STOPPED, secrets)
        val file = ask(link.relay) { get(link.calendarBox, tag = null) }
        val nothingYet = Showing(link, number = 0, tag = "", sentAt = 0, theirRules = 0)
        val taken =
            if (file is Fetched.File) {
                take(file, keys.calendar, nothingYet) { code.outcome == null }
            } else {
                Taken.NOT_HERS
            }
        when (taken) {
            Taken.SHOWN -> {
                // Before anything that can be cancelled: the next look says that it came.
                code.settled(ShowResult.SHOWN)
                failureOf { sendReceipt(keys.receipt) }
                ShowResult.SHOWN
            }

            // She stopped before he looked, and his code runs out by itself; or he left the page.
            Taken.OVER, Taken.UNWANTED -> {
                ShowResult.NOTHING_YET
            }

            Taken.NEWER -> {
                update { copy(waitingNotes = waitingNotes + link.waitingNote(link.receiptBox, Note.STOPPED)) }
                code.settled(ShowResult.UPDATE_THIS).also { sendNotes() }
            }

            Taken.NOT_HERS, Taken.SAME, Taken.OLDER -> {
                code.settled(ShowResult.SOMEONE_ANSWERED)
            }
        }
    }

/**
 * The link to keep and the keys, from what the two public keys give. Throws [KeyLockBusy] when the key store cannot lock
 * the root.
 */
private suspend fun SharingWork.newLink(
    relay: String,
    agreed: ByteArray,
    hisPublicKey: ByteArray,
    herPublicKey: ByteArray,
    mine: Note,
    secrets: Secrets,
): Pair<Link, ShareKeys> {
    // The iPhone keeps the key of an app that was deleted.
    val leftOver = (state.pairing as? Sending)?.stoppedThere ?: true
    return inBackground {
        val root = secrets.keep(shareRoot(crypto, agreed, hisPublicKey, herPublicKey))
        val keys = secrets.keep(shareKeys(crypto, root))
        if (leftOver) phone.lock.forget()
        val note = SealedFile.seal(mine, if (mine == Note.ENDED) keys.calendar else keys.receipt, crypto)
        val locked = base64Url.encode(phone.lock.lock(root))
        Link(relay, locked, keys.calendar.name, keys.receipt.name, base64Url.encode(note)) to keys
    }
}

private suspend fun SharingWork.agree(
    mine: KeyPair,
    theirs: ByteArray,
    secrets: Secrets,
): ByteArray? = inBackground { crypto.agree(mine.privateKey, theirs)?.let(secrets::keep) }

internal val CODE_SHOWN = 5.minutes
