package app.fortyseah.testing

import app.fortyseah.data.LocalStore
import app.fortyseah.data.PhoneCrypto
import app.fortyseah.data.sync.KeyLock
import app.fortyseah.data.sync.KeyLockBusy
import app.fortyseah.engine.rules.EntryType
import kotlin.random.Random
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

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
        if (busy) throw KeyLockBusy(null)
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
