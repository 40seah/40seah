package app.fortyseah.data.sync

import app.fortyseah.testing.AppStopped
import app.fortyseah.testing.Couple
import app.fortyseah.testing.PhoneFull
import app.fortyseah.testing.SharingTestPhone
import app.fortyseah.testing.TestClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * Synthetic histories in which anything goes wrong at any request. Whatever happened, once the relay and the phones work
 * again the phones agree, or say why not. A failure names its seed and what happened, and each seed is always the same.
 */
class SharingHistoriesTest {
    @Test
    fun whateverHappenedThePhonesAgreeOrSayWhyNot() =
        runTest(timeout = Duration.INFINITE) {
            var matched = 0
            for (seed in 0..<(System.getProperty("fortyseah.histories") ?: "300").toInt()) {
                val told = mutableListOf<String>()
                try {
                    if (coroutineScope { History(Random(seed), told, this).play() }) matched++
                } catch (e: Throwable) {
                    throw AssertionError("History $seed: ${told.joinToString()}", e)
                }
            }
            assertTrue(matched > 0, "none ended with two phones that match")
        }
}

private class History(
    private val random: Random,
    /** What happened, for a failure. */
    private val told: MutableList<String>,
    private val scope: CoroutineScope,
) {
    private val hisClock = TestClock()
    private val couple = Couple(hisClock = hisClock)
    private val relay = couple.relay
    private val her = couple.herPhone
    private val start = couple.clock.time.also { hisClock.time = it }

    /** The time that really went by, whatever the clocks say. */
    private var passed = Duration.ZERO

    private inner class Viewer(
        val phone: SharingTestPhone,
    ) {
        var code: ShownCode? = null

        /** The calendar that its reminders were last set by. */
        var reminded: Pair<String, Long>? = null
        val newest = mutableMapOf<String, Long>()
        val stopped = mutableSetOf<String>()

        val showing get() = phone.store.shareState.pairing as? Showing
        val shown get() = showing?.run { link.calendarBox to number }
    }

    /** His phone, and another that she may share with in its place. */
    private val viewers = listOf(couple.hisPhone, SharingTestPhone(hisClock) { relay }).map { Viewer(it) }
    private val phones = listOf(her) + viewers.map { it.phone }
    private val calls = phones.associateWith { mutableListOf<Job>() }

    /** Every file that each box had, and when it was written. */
    private val written = mutableMapOf<String, MutableList<Pair<ByteArray, Duration>>>()

    /** The relay lost what it had last, so a phone may have to say that its calendar did not get through. */
    private var restored = false

    /** Her sharings that she ended. */
    private val ended = mutableSetOf<String>()

    private val sending get() = her.store.shareState.pairing as? Sending

    private fun Sending?.boxes() = generateSequence(this) { it.earlier }.map { it.link.calendarBox }

    private fun oneIn(n: Int) = random.nextInt(n) == 0

    private fun tell(what: String) {
        told += what
    }

    private fun name(phone: SharingTestPhone) = listOf("her", "his", "third")[phones.indexOf(phone)]

    /** Plays it, and says whether it ended with two phones that match. */
    suspend fun play(): Boolean {
        if (!oneIn(4)) {
            couple.pair()
            viewers[0].run { reminded = shown }
        }
        repeat(random.nextInt(5, 60)) {
            step()
            calls.values.flatten().joinAll()
            check()
        }
        settle()
        return agree().also { phones.forEach { it.discard() } }
    }

    private suspend fun step() {
        val viewer = viewers[if (oneIn(4)) 1 else 0]
        val phone = if (oneIn(2)) her else viewer.phone
        when (random.nextInt(20)) {
            in 0..5 -> disturbed(phone) { sync(phone) }
            6 -> disturbed(viewer.phone) { showCode(viewer) }
            7 -> disturbed(her) { scan(viewer) }
            8 -> disturbed(viewer.phone) { look(viewer) }
            9, 10 -> pairAnew(viewer)
            11, 12 -> disturbed(phone) { stop(phone) }
            13 -> sheAdds()
            14, 15 -> pass(if (oneIn(8)) 35.days else random.nextInt(1, 72).hours)
            else -> trouble(phone)
        }
    }

    private suspend fun pairAnew(viewer: Viewer) {
        disturbed(viewer.phone) { showCode(viewer) }
        disturbed(her) { scan(viewer) }
        disturbed(viewer.phone) { look(viewer) }
    }

    /** Something other than the app's own steps, which can also happen in the middle of a request. */
    private fun trouble(phone: SharingTestPhone) {
        when (random.nextInt(10)) {
            0 -> {
                relay.down = !relay.down.also { tell("down ${!it}") }
            }

            1 -> {
                relay.refuses = !relay.refuses.also { tell("refuses ${!it}") }
            }

            2 -> {
                forgetABox()
            }

            3 -> {
                phone.lock.busy = !phone.lock.busy.also { tell("${name(phone)} busy ${!it}") }
            }

            4 -> {
                if (oneIn(4)) phone.lock.lost = true.also { tell("${name(phone)} key lost") }
            }

            5 -> {
                phone.room =
                    (if (phone.room == null) random.nextInt(30) else null).also { tell("${name(phone)} room $it") }
            }

            6, 7 -> {
                turnClock(if (phone == her) couple.clock else hisClock)
            }

            8 -> {
                putBackAnOlderFile()
            }

            9 -> {
                viewers.first().phone.run { if (room == null) sharing.every = random.nextInt(15, 1440).minutes }
            }
        }
    }

    private fun turnClock(clock: TestClock) {
        val by = if (oneIn(3)) start + passed - clock.time else random.nextInt(-40 * 24, 40 * 24).hours
        clock.advance(by)
        tell("${if (clock == hisClock) "his" else "her"} clock $by")
    }

    private fun forgetABox() {
        val box = relay.files.keys.randomOrNull(random) ?: return
        relay.forget(box)
        tell("a box forgotten")
    }

    /** As a server that was restored from a copy. */
    private fun putBackAnOlderFile() {
        noteFiles()
        val box = sending?.link?.calendarBox?.takeIf { it in relay.files } ?: return
        relay.files[box] =
            written
                .getValue(box)
                .random(random)
                .first
                .copyOf()
        restored = true
        tell("an older file put back")
    }

    private fun noteFiles() =
        relay.files.forEach { (box, file) ->
            val all = written.getOrPut(box) { mutableListOf() }
            if (all.lastOrNull()?.first !== file) all += file to passed
        }

    private fun sheAdds() {
        tell("she adds")
        try {
            couple.sheAdds("synthetic ${told.size}")
        } catch (e: PhoneFull) {
            tell("no room")
        }
    }

    /** The relay drops a file 30 days after it was last written. */
    private fun pass(time: Duration) {
        noteFiles()
        passed += time
        couple.clock.advance(time)
        hisClock.advance(time)
        relay.files.keys
            .filter { passed - written.getValue(it).last().second >= 30.days }
            .forEach(relay::forget)
        tell("$time later")
    }

    /** Runs [step] of [phone], and may break in at one of its requests, before it or once it was done. */
    private suspend fun disturbed(
        phone: SharingTestPhone,
        step: () -> Job,
    ) {
        var wait = if (oneIn(3)) -1 else random.nextInt(8)
        val onceDone = oneIn(2)
        val breakIn: suspend (Any) -> Unit = {
            check()
            if (wait-- == 0) {
                tell("[at $it${if (onceDone) ", once done" else ""}:")
                breakIn(phone) { calls.getValue(phone).last() }
                tell("]")
            }
        }
        if (onceDone) relay.after = breakIn else relay.before = breakIn
        step().join()
        relay.before = {}
        relay.after = {}
    }

    private suspend fun breakIn(
        phone: SharingTestPhone,
        running: () -> Job,
    ) {
        val viewer = viewers[if (oneIn(4)) 1 else 0]
        when (random.nextInt(10)) {
            0 -> throw AppStopped().also { tell("closed") }
            1 -> running().cancel().also { tell("cancelled") }
            2 -> throw RelayUnreachable(refused = oneIn(2)).also { tell("failed") }
            3, 4 -> stop(if (oneIn(2)) her else viewer.phone)
            5 -> sheAdds()
            6 -> sync(phones.random(random))
            7 -> scan(viewer)
            else -> trouble(phone)
        }
    }

    /** Runs [work] as the app does, at once as far as it goes; it may have to wait for the one before. */
    private fun call(
        phone: SharingTestPhone,
        what: String,
        work: suspend Sharing.() -> Unit,
    ): Job {
        tell("${name(phone)} $what")
        return scope.launch(start = CoroutineStart.UNDISPATCHED) {
            calls.getValue(phone) += coroutineContext.job
            try {
                phone.sharing.work()
            } catch (e: AppStopped) {
                close(phone)
            }
        }
    }

    private fun close(phone: SharingTestPhone) {
        calls.getValue(phone).run {
            forEach { it.cancel() }
            clear()
        }
        val room = phone.room
        phone.room = null
        phone.open()
        phone.room = room
        viewers.find { it.phone == phone }?.run {
            code = null
            // An app that opens sets them anew.
            reminded = shown
        }
    }

    private fun sync(
        phone: SharingTestPhone,
        look: Boolean = oneIn(2),
    ): Job {
        val viewer = viewers.find { it.phone == phone }
        return call(phone, "syncs") { if (sync(look)) viewer?.run { reminded = shown } }
    }

    private fun showCode(viewer: Viewer): Job =
        call(viewer.phone, "shows a code") {
            if (on) return@call
            try {
                viewer.code = newCode()
            } catch (e: RelayUnreachable) {
                tell("no code")
            }
        }

    private fun scan(viewer: Viewer): Job =
        call(her, "scans ${name(viewer.phone)} code") { viewer.code?.let { tell("= ${share(it.text)}") } }

    private fun look(viewer: Viewer): Job =
        call(viewer.phone, "looks") {
            val code = viewer.code ?: return@call
            val result = lookForCalendar(code)
            tell("= $result")
            if (result == ShowResult.SHOWN) viewer.reminded = viewer.shown
            if (code.outcome != null) viewer.code = null
        }

    private fun stop(phone: SharingTestPhone): Job {
        val hers = sending.boxes().toList()
        val viewer = viewers.find { it.phone == phone }
        val his = viewer?.showing?.link?.calendarBox
        val job =
            call(phone, "stops") {
                stop()
                viewer?.run { reminded = shown }
            }
        // It holds at once, unless the phone had no room to save it.
        val stopped = if (viewer == null) !phone.sharing.on else viewer.showing?.stopping != false
        assertTrue(stopped || phone.room != null, "a stop that does not hold")
        if (stopped) viewer?.stopped?.addAll(listOfNotNull(his)) ?: ended.addAll(hers)
        return job
    }

    /** What holds after every step. */
    private fun check() {
        assertTrue(sending.boxes().none { it in ended }, "she sends again what she ended")
        for (viewer in viewers) {
            val showing = viewer.showing ?: continue
            val box = showing.link.calendarBox
            assertTrue(showing.stopping || box !in viewer.stopped, "shown again after a stop")
            assertTrue(showing.number >= (viewer.newest[box] ?: 0), "an older file")
            viewer.newest[box] = showing.number
        }
    }

    /** Everything works again but a lost key; the clocks may stay wrong. A stop is told at once, a lost file in 30 days. */
    private suspend fun settle() {
        tell("all works")
        relay.down = false
        relay.refuses = false
        for (phone in phones) {
            phone.lock.busy = false
            phone.room = null
        }
        if (oneIn(2)) listOf(couple.clock, hisClock).forEach { it.time = start + passed }
        for (day in 1..70) {
            for (phone in phones.shuffled(random)) {
                // Each opens the app, which looks for his receipt too, and tries again while something waits.
                sync(phone, look = true).join()
                if (phone.sharing.plan().soon) sync(phone).join()
            }
            check()
            val left = viewers.filter { it.showing != null && it.shown?.first !in sending.boxes() }
            left.forEach {
                val waits = it.showing?.run { noFile != null || keyLost || failed != null } == true
                assertTrue(waits || day == 1, "${name(it.phone)} shows what she does not share, and counts no days")
            }
            // When the relay forgot his note, she learns of it from her weekly file, which gets no receipt in a day.
            val box = sending?.link?.calendarBox
            val unaware = box != null && viewers.none { it.shown?.first == box } && !her.sharing.status().dot
            assertTrue(!unaware || day < 10, "she still does not know that nobody has it")
            // Whatever she sent last gets its receipt.
            if (day >= 3 && left.isEmpty() && !unaware) return (phones + her).forEach { sync(it, look = true).join() }
            pass(1.days)
        }
        throw AssertionError("still shown after 70 days")
    }

    private fun agree(): Boolean {
        for (phone in phones) assertEquals(emptyList(), phone.store.shareState.waitingNotes, name(phone))
        for (viewer in viewers) assertEquals(viewer.shown, viewer.reminded, "the reminders of ${name(viewer.phone)}")
        val hers = her.sharing.status()
        val sent = sending ?: return false.also { assertEquals(SharingLine.OFF, hers.line) }
        val viewer = viewers.find { it.shown?.first == sent.link.calendarBox }
        val his = viewer?.phone?.sharing?.status()
        val excused = his == null || sent.keyLost || viewer.showing?.keyLost == true
        if (excused || (restored && (hers.dot || his.dot))) {
            assertTrue(hers.dot || his?.dot == true, "${hers.line} and ${his?.line}, with no dot")
            return false
        }
        assertTrue(her.store.currentCalendar() == viewer.phone.store.currentCalendar(), "the calendars differ")
        assertEquals(SharingLine.MATCHED to SharingLine.UPDATED, hers.line to his.line)
        assertTrue(!hers.dot && !his.dot)
        return true
    }
}
