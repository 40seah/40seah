package app.fortyseah.testing

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.fortyseah.data.LocalStore
import app.fortyseah.data.PhoneCrypto
import app.fortyseah.data.RecordsFile
import app.fortyseah.data.SettingsRepository
import app.fortyseah.data.phoneCrypto
import app.fortyseah.data.sync.Fetched
import app.fortyseah.data.sync.KeyLock
import app.fortyseah.data.sync.KeyLockBusy
import app.fortyseah.data.sync.Relay
import app.fortyseah.data.sync.RelayUnreachable
import app.fortyseah.data.sync.SealedFile
import app.fortyseah.data.sync.ShareResult
import app.fortyseah.data.sync.Sharing
import app.fortyseah.data.sync.SharingPhone
import app.fortyseah.data.sync.ShowResult
import app.fortyseah.data.sync.ShownCode
import app.fortyseah.engine.Engine
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.KavuaActivation
import app.fortyseah.engine.rules.KavuaChoice
import app.fortyseah.engine.rules.KavuaDecision
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.store.ChangeRecord
import app.fortyseah.store.SettingScope
import app.fortyseah.store.db.FortyseahDatabase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.JsonElement
import kotlin.coroutines.CoroutineContext
import kotlin.random.Random
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * A phone's key store, in memory. The iPhone simulator has no AES-GCM, so instead of sealing a root it keeps it and
 * hands out random bytes that stand for it.
 */
class TestKeyLock : KeyLock {
    private val roots = mutableMapOf<String, ByteArray>()

    /** Set when the phone loses its key: nothing opens, and the next [lock] makes a new one. */
    var lost: Boolean = false

    /** Set while the key store cannot answer. */
    var busy: Boolean = false

    /** How many roots its key still opens; none once the key was forgotten. */
    val opens: Int get() = roots.size

    override fun lock(root: ByteArray): ByteArray {
        if (lost) forget() else answer()
        lost = false
        return Random.nextBytes(LOCKED).also { roots[it.toHexString()] = root.copyOf() }
    }

    override fun unlock(locked: ByteArray): ByteArray? {
        answer()
        return if (lost) null else roots[locked.toHexString()]?.copyOf()
    }

    override fun forget() {
        answer()
        roots.clear()
    }

    private fun answer() {
        if (busy) throw KeyLockBusy(IllegalStateException("Synthetic words of the key store"), code = 7)
    }

    private companion object {
        /** As long as a phone's: a nonce, the root and a tag. */
        const val LOCKED = PhoneCrypto.NONCE + PhoneCrypto.KEY + PhoneCrypto.TAG
    }
}

/** Five synthetic years in Brooklyn, about as many entries as a full calendar has: 65 cycles of 28 days, 19 in each. */
fun fiveYears(): LocalStore {
    val clock = TestClock()
    val store = freshStore(clock)

    fun add(
        type: EntryType,
        hoursLater: Int,
    ) {
        clock.advance(hoursLater.hours)
        store.entries.add(type, clock.now(), TestPlaces.brooklyn)
    }
    repeat(65) {
        val start = clock.now()
        add(EntryType.SIGHTING, hoursLater = 0)
        add(EntryType.HEFSEK, hoursLater = 100)
        repeat(16) { add(EntryType.BEDIKAH, hoursLater = 11) }
        add(EntryType.MIKVAH, hoursLater = 12)
        clock.time = start + 28.days
    }
    return store
}

/**
 * Saves the sample cycle with a note, a changed rule, a rav's answer, a kavua and [days147], and with what is never
 * shared: an earlier wording of the note, [DELETED_ENTRY], and two settings of the phone, one of them a place.
 */
fun LocalStore.addEveryKind(clock: TestClock) {
    add(sampleCycle())
    val noted = entries.active().first()
    entries.edit(noted.id, note = "first wording")
    clock.advance(1.minutes)
    entries.edit(noted.id, note = "second wording")
    entries.delete(entries.add(EntryType.BEDIKAH, clock.now(), TestPlaces.brooklyn, id = DELETED_ENTRY).id)
    settings.saveHalachic(customVestos { it.copy(kavuaActivation = KavuaActivation.CONFIRM_ALL) })
    settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, "never")
    settings.decideKavua(SAMPLE_KAVUA, KavuaDecision(SAMPLE_KAVUA, KavuaChoice.IGNORED))
    settings.saveBedikahPlan(days147())
    settings.putPlace(TestSetting("synthetic-place"), TestPlaces.melbourne)
}

const val DELETED_ENTRY = "a-deleted-entry"
const val SAMPLE_KAVUA = "haflagah:28:0:day:a"

/** An entry's record as a later version might write it, of a type this one does not know. */
fun ChangeRecord.withUnknownType(): ChangeRecord =
    copy(contents = contents.replace(Regex("\"type\":\"\\w+\""), "\"type\":\"future\""))

/** A record as a later version might write it, with a field that this one does not know. */
fun ChangeRecord.withUnknownField(): ChangeRecord =
    copy(contents = contents.replaceFirst("{", """{ "added-later": [1, "א"], """))

/** A records file that no honest phone writes: it gives [value] for [key], a setting of the phone, as the calendar's. */
fun fileThatSets(
    key: String,
    value: JsonElement,
): String {
    val years = TestClock(Instant.parse("2100-01-01T00:00:00Z"))
    val store =
        freshStore(years).also {
            it.settings.put(TestSetting(SettingsRepository.RAV_PREFIX + key, SettingScope.SHARED), value)
        }
    return RecordsFile.write(store).replace(SettingsRepository.RAV_PREFIX + key, key)
}

/** This sealed file as a newer app would send it: in a format that this version does not know. */
fun ByteArray.inANewerFormat(): ByteArray = byteArrayOf(2) + drop(1)

/** All that the engine works out from this store at [now] in Brooklyn, as text. */
fun LocalStore.workings(now: Instant): String =
    Engine.workings(entries.forEngine(), settings.halachic(), TestPlaces.brooklyn, now)

/** The app was closed here: nothing it was about to do is done. An [Error], so that no code takes it for a failure. */
class AppStopped : Error("Synthetic")

/** A [Relay] in memory, which a test can make fail, forget or lose an answer. */
class MemoryRelay : Relay {
    enum class Call { HAS, PUT_PAIRING, PAIRING, PUT, GET, DELETE }

    val files = mutableMapOf<String, ByteArray>()
    private val pairings = mutableMapOf<String, ByteArray>()

    /** Every request that was made, the ones that failed too. */
    val calls = mutableListOf<Call>()

    /** Nothing gets through. */
    var down = false

    /** Every request is answered with 503. */
    var refuses = false

    /** Runs before each request, and may hold it. */
    var before: suspend (Call) -> Unit = {}

    /** Runs after each request that was done, before the phone hears of it. */
    var after: suspend (Call) -> Unit = {}

    /** Every request, or every [call], waits until what this gives is completed. */
    fun holdRequests(call: Call? = null): CompletableDeferred<Unit> =
        CompletableDeferred<Unit>().also { held -> before = { if (call == null || it == call) held.await() } }

    /** What a phone wrote or deleted and gave up before it was done; [landLate] does it after all. */
    private val givenUp = mutableListOf<() -> Unit>()

    /** What was given up gets through now, over whatever was written since; false when nothing was. */
    fun landLate(): Boolean =
        givenUp.isNotEmpty().also {
            givenUp.forEach { it() }
            givenUp.clear()
        }

    /** What was given up is lost for good. */
    fun loseGivenUp() = givenUp.clear()

    private var losesRequest: Call? = null
    private var losesAnswerTo: Call? = null
    private var stopAt: Int? = null
    private var stopsOnceDone = false

    /** The next [call] does not get through, as the connection drops; null takes that back. */
    fun loseRequest(call: Call?) {
        losesRequest = call
    }

    /** The next [call] is done, but the phone does not hear of it. */
    fun loseAnswerTo(call: Call) {
        losesAnswerTo = call
    }

    /** The app is closed before the request [call], counted from 1 and over every phone, or [onceDone] right after it. */
    fun stopBefore(
        call: Int,
        onceDone: Boolean = false,
    ) {
        stopAt = calls.size + call
        stopsOnceDone = onceDone
    }

    /** Drops the box [name], as a full relay does. */
    fun forget(name: String) {
        files -= name
        pairings -= name
    }

    private suspend fun <T> answer(
        call: Call,
        work: () -> T,
    ): T {
        calls += call
        val stops: Boolean
        try {
            before(call)
            stops = calls.size == stopAt
            if (stops && !stopsOnceDone) throw AppStopped()
            val lost = losesRequest == call
            if (lost) losesRequest = null
            if (down || lost) throw RelayUnreachable(refused = false)
        } catch (e: Throwable) {
            if (call == Call.PUT || call == Call.DELETE) givenUp += { val _ = work() }
            throw e
        }
        if (refuses) throw RelayUnreachable(refused = true, IllegalStateException("status 503"))
        val answer = work()
        after(call)
        if (stops) throw AppStopped()
        if (losesAnswerTo == call) {
            losesAnswerTo = null
            throw RelayUnreachable(refused = false)
        }
        return answer
    }

    override suspend fun has(name: String) = answer(Call.HAS) { name in files }

    override suspend fun putPairing(
        name: String,
        body: ByteArray,
    ) = answer(Call.PUT_PAIRING) { (name !in pairings).also { if (it) pairings[name] = body } }

    override suspend fun pairing(name: String) = answer(Call.PAIRING) { pairings[name] }

    override suspend fun put(
        name: String,
        body: ByteArray,
    ) = answer(Call.PUT) {
        require(body.size <= SealedFile.MAX_BYTES) { "Too big for the relay" }
        files[name] = body
    }

    override suspend fun get(
        name: String,
        tag: String?,
    ) = answer(Call.GET) {
        val file = files[name]
        val current = "\"${file.contentHashCode()}\""
        when {
            file == null -> Fetched.Missing
            tag == current -> Fetched.Same
            else -> Fetched.File(file, current)
        }
    }

    override suspend fun delete(name: String) = answer(Call.DELETE) { files -= name }
}

/** The database's own error, on a phone with no room left. */
class PhoneFull : Exception("Synthetic words of the database")

/** A [driver] that runs [beforeWrite] with the SQL of each write first, which may throw in its place. */
class WatchedDriver(
    private val driver: SqlDriver,
    private val beforeWrite: (sql: String) -> Unit,
) : SqlDriver by driver {
    override fun execute(
        identifier: Int?,
        sql: String,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<Long> {
        beforeWrite(sql)
        return driver.execute(identifier, sql, parameters, binders)
    }
}

/**
 * A synthetic phone that can share, over [relay], and that can be closed and opened again. Its [background] is another
 * dispatcher, as on a phone, so that a call that is cancelled there never hears the result; this one never waits.
 */
class SharingTestPhone(
    private val clock: TestClock,
    crypto: PhoneCrypto = checkNotNull(phoneCrypto()),
    background: CoroutineContext = Dispatchers.Unconfined,
    relay: (String) -> Relay,
) {
    /** How many more writes the phone has room for; null for no limit. */
    var room: Int? = null

    private val driver =
        WatchedDriver(emptyDriver()) { room?.let { room = if (it > 0) it - 1 else throw PhoneFull() } }
            .also { FortyseahDatabase.Schema.create(it) }
    val lock = TestKeyLock()

    /** What an app opened on it shares with; [sharing] is for a test that opens none. */
    val phone = SharingPhone(crypto, lock, relay, background)

    /** How often another phone's calendar came for the first time, and went. */
    var arrived = 0
        private set
    var removed = 0
        private set

    /** What else its app does when another phone's calendar first comes. */
    var onArrival: () -> Unit = {}

    lateinit var store: LocalStore
        private set
    lateinit var sharing: Sharing
        private set

    init {
        open()
    }

    /** For a test that makes thousands: its database stays in memory otherwise. */
    fun discard() = driver.close()

    /** Opens the app, again if it was open: only what the database holds is still there. */
    fun open() {
        store = LocalStore(driver, clock)
        sharing = Sharing(store, phone, clock, { onArrival().also { arrived++ } }, { removed++ })
    }
}

/** Two synthetic phones and the relay between them: hers with a calendar of every kind of change, his with none. */
class Couple(
    val clock: TestClock = TestClock(Instant.parse("2026-12-14T12:00:00Z")),
    val relay: MemoryRelay = MemoryRelay(),
    crypto: PhoneCrypto = checkNotNull(phoneCrypto()),
    val hisClock: TestClock = clock,
    background: CoroutineContext = Dispatchers.Unconfined,
    private val server: (String) -> Relay = { relay },
) {
    val herPhone = SharingTestPhone(clock, crypto, background, server)
    val hisPhone = SharingTestPhone(hisClock, crypto, background, server)
    val hers get() = herPhone.store
    val his get() = hisPhone.store
    val herSharing get() = herPhone.sharing
    val hisSharing get() = hisPhone.sharing

    init {
        hers.addEveryKind(clock)
    }

    /** Pairs them as they would in person, until both say that they match; [his] is his app's own, if one is open. */
    suspend fun pair(his: Sharing = hisSharing) {
        val code = his.newCode()
        check(herSharing.share(code.text) == ShareResult.SHARED)
        check(his.lookForCalendar(code) == ShowResult.SHOWN)
        herSharing.sync()
    }

    /** She shares by the code of [phone], but her answer does not go, as the connection drops. Gives the code. */
    suspend fun shareUnsent(phone: SharingTestPhone = hisPhone): ShownCode {
        relay.loseRequest(MemoryRelay.Call.PUT_PAIRING)
        return shareWaiting(phone)
    }

    /** She shares by the code of [phone], and does not hear that her answer to it arrived. Gives the code. */
    suspend fun shareUnheard(phone: SharingTestPhone = hisPhone): ShownCode {
        relay.loseAnswerTo(MemoryRelay.Call.PUT_PAIRING)
        return shareWaiting(phone)
    }

    private suspend fun shareWaiting(phone: SharingTestPhone): ShownCode {
        val code = phone.sharing.newCode()
        check(herSharing.share(code.text) == ShareResult.WAITING)
        return code
    }

    /** As [shareUnsent], and the connection is back only once the code is over. */
    suspend fun shareTooLate(phone: SharingTestPhone = hisPhone) {
        clock.time = shareUnsent(phone).until
        herSharing.sync()
    }

    /** She enters something, a minute after the last. */
    fun sheAdds(note: String = "synthetic") {
        clock.advance(1.minutes)
        hers.entries.add(EntryType.BEDIKAH, clock.now(), TestPlaces.brooklyn, note = note)
    }

    /** She enters a synthetic note that no compression makes small enough for the relay. */
    fun sheAddsTooMuch() = sheAdds(note = Random.nextBytes(2 * SealedFile.MAX_BYTES).toHexString())

    /** Another phone, new and with no calendar, on the same relay. */
    fun anotherPhone() = SharingTestPhone(clock, relay = server)

    /** Saves an entry of his phone's own, which only her calendar may replace, and gives its id. */
    fun heHasHisOwn(): String =
        his.entries.add(EntryType.SIGHTING, clock.now(), TestPlaces.brooklyn, note = "his own").id

    /** The ids of the entries on his phone. */
    fun hisEntries(): List<String> = his.entries.active().map { it.id }
}
