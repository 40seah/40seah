package app.fortyseah.data.sync

import app.fortyseah.testing.AppStopped
import app.fortyseah.testing.Couple
import app.fortyseah.testing.MemoryRelay.Call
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
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.coroutines.CoroutineContext
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * Synthetic histories in which anything goes wrong, at a request or between two. Once the relay and the phones work,
 * the phones agree, or say why not. A failure names its seed and what happened, and each seed is always the same.
 */
class SharingHistoriesTest {
    @Test
    fun whateverHappenedThePhonesAgreeOrSayWhyNot() =
        runTest(timeout = Duration.INFINITE) {
            // Another dispatcher of the test's own thread: it hands over at every step, without real time.
            val background = StandardTestDispatcher(testScheduler)
            var matched = 0
            val histories = (System.getProperty("fortyseah.histories") ?: "300").toInt()
            for (seed in 0..<histories) {
                val told = mutableListOf<String>()
                try {
                    if (coroutineScope { History(Random(seed), told, this, background).play() }) matched++
                } catch (e: Throwable) {
                    throw AssertionError("History $seed: ${told.joinToString()}", e)
                }
            }
            assertTrue(matched >= histories / 3, "only $matched of $histories matched without pairing anew")
        }
}

private class History(
    private val random: Random,
    /** What happened, for a failure. */
    private val told: MutableList<String>,
    private val scope: CoroutineScope,
    background: CoroutineContext,
) {
    private val hisClock = TestClock()
    private val couple = Couple(hisClock = hisClock, background = background)
    private val relay = couple.relay
    private val her = couple.herPhone
    private val start = couple.clock.time.also { hisClock.time = it }

    /** The time that really went by, whatever the clocks say. */
    private var passed = Duration.ZERO

    private inner class Viewer(
        val phone: SharingTestPhone,
    ) {
        var code: ShownCode? = null

        val newest = mutableMapOf<String, Long>()
        val stopped = mutableSetOf<String>()

        /** He left the page of his code, so nothing may come until he asks for another. */
        var left = false

        val showing get() = phone.store.shareState.pairing as? Showing
        val shown get() = showing?.run { link.calendarBox to number }
    }

    /** His phone, and another that she may share with in its place. */
    private val viewers =
        listOf(
            couple.hisPhone,
            SharingTestPhone(hisClock, background = background) {
                relay
            },
        ).map { Viewer(it) }
    private val phones = listOf(her) + viewers.map { it.phone }
    private val calls = phones.associateWith { mutableListOf<Job>() }

    /** Every file that each box had, and when it was written. */
    private val written = mutableMapOf<String, MutableList<Pair<ByteArray, Duration>>>()

    /** Nobody stops in half of them, so that more is left to go wrong with what is shared. */
    private val stops = oneIn(2)

    /** The relay lost what it had last, or his note, which only her weekly file puts right. */
    private var restored = false
    private var noteForgotten = false

    /** Something a phone gave up got through late, maybe over a note, which that phone sees a day later. */
    private var landed = false

    /** She stopped, so nothing may be shared until she scans another code. */
    private var stopped = false

    /** Her sharings that she ended. */
    private val ended = mutableSetOf<String>()

    private val sending get() = her.store.shareState.pairing as? Sending

    private fun Sending?.boxes() = generateSequence(this) { it.earlier }.map { it.link.calendarBox }

    private fun oneIn(n: Int) = random.nextInt(n) == 0

    private fun tell(what: String) {
        told += what
    }

    private fun name(phone: SharingTestPhone) = listOf("her", "his", "third")[phones.indexOf(phone)]

    /** Plays it, and says whether it ended with two phones that match, before they were paired anew. */
    suspend fun play(): Boolean {
        if (!oneIn(4)) couple.pair()
        repeat(random.nextInt(5, 60)) {
            step()
            calls.values.flatten().joinAll()
            check()
        }
        settle()
        val matched = agree()
        startOver()
        phones.forEach { it.discard() }
        return matched
    }

    /** Whatever was left, a lost key too: once everyone stopped, a new code works at once. */
    private suspend fun startOver() {
        tell("they start over")
        phones.forEach { stop(it).join() }
        val viewer = viewers.random(random)
        for (step in listOf(::showCode, { scan(it) }, ::look)) step(viewer).join()
        settle()
        assertTrue(agree(), "a new code does not work")
    }

    private suspend fun step() {
        val viewer = viewers[if (oneIn(4)) 1 else 0]
        val phone = if (oneIn(2)) her else viewer.phone
        when (random.nextInt(20)) {
            in 0..3 -> disturbed(phone) { sync(phone) }
            4, 5 -> offlineSpell(phone)
            6 -> disturbed(viewer.phone) { showCode(viewer) }
            7 -> disturbed(her) { scan(viewer) }
            8 -> disturbed(viewer.phone) { look(viewer) }
            9, 10 -> pairAnew(viewer)
            11, 12 -> if (stops) disturbed(phone) { stop(phone) } else sheAdds()
            13 -> sheAdds()
            14, 15 -> pass(if (oneIn(8)) 35.days else random.nextInt(1, 72).hours)
            16 -> giveUpAWrite(phone)
            else -> trouble(phone)
        }
    }

    /** A phone that stopped, or has a change to send, tries for a while without a connection and with a wrong clock. */
    private suspend fun offlineSpell(phone: SharingTestPhone) {
        relay.down = true
        tell("down true")
        if (stops) stop(phone).join() else sheAdds()
        repeat(random.nextInt(1, 5)) {
            if (oneIn(2)) turnClock(clockOf(phone)) else pass(random.nextInt(1, 48).hours)
            sync(phone).join()
        }
        relay.down = false
        tell("down false")
    }

    /** What a phone was sending when it lost its connection lands only once that phone has stopped, or tried again. */
    private suspend fun giveUpAWrite(phone: SharingTestPhone) {
        sheAdds()
        if (phone != her) sync(her).join()
        relay.loseRequest(Call.PUT)
        sync(phone, look = true).join()
        relay.loseRequest(null)
        (if (stops) stop(phone) else sync(phone)).join()
        landLate()
    }

    private fun clockOf(phone: SharingTestPhone) = if (phone == her) couple.clock else hisClock

    private suspend fun pairAnew(viewer: Viewer) {
        disturbed(viewer.phone) { showCode(viewer) }
        disturbed(her) { scan(viewer) }
        disturbed(viewer.phone) { look(viewer) }
    }

    /** Something other than the app's own steps, which can also happen in the middle of a request. */
    private fun trouble(phone: SharingTestPhone) {
        when (random.nextInt(11)) {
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
                turnClock(clockOf(phone))
            }

            8 -> {
                putBackAnOlderFile()
            }

            9 -> {
                viewers.first().phone.run { if (room == null) sharing.every = random.nextInt(15, 1440).minutes }
            }

            10 -> {
                landLate()
            }
        }
    }

    private fun landLate() {
        if (!relay.landLate()) return
        tell("what was given up lands")
        landed = true
        restored = true
    }

    /** What was given up lands within the hour or never. A clock that jumps in that hour is not told from time. */
    private fun turnClock(clock: TestClock) {
        relay.loseGivenUp()
        val by = if (oneIn(3)) start + passed - clock.time else random.nextInt(-40 * 24, 40 * 24).hours
        clock.advance(by)
        tell("${if (clock == hisClock) "his" else "her"} clock $by")
    }

    private fun forgetABox() {
        val box = relay.files.keys.randomOrNull(random) ?: return
        forget(box)
        tell("a box forgotten")
    }

    private fun forget(box: String) {
        val shared = sending?.link
        if (box == shared?.receiptBox && viewers.none { it.shown?.first == shared.calendarBox }) noteForgotten = true
        relay.forget(box)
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
        relay.loseGivenUp()
        noteFiles()
        passed += time
        couple.clock.advance(time)
        hisClock.advance(time)
        relay.files.keys
            .filter { passed - written.getValue(it).last().second >= 30.days }
            .forEach(::forget)
        tell("$time later")
    }

    /** Runs [step] of [phone], and may break in at one of its requests, before it or once it was done, or in between. */
    private suspend fun disturbed(
        phone: SharingTestPhone,
        step: () -> Job,
    ) {
        val how = random.nextInt(4)
        var wait = random.nextInt(8)
        val atRequest: suspend (Any) -> Unit = {
            check()
            if (how < 2 && wait-- == 0) {
                tell("[at $it${if (how == 1) ", once done" else ""}:")
                if (oneIn(5)) throw RelayUnreachable(refused = oneIn(2)).also { tell("failed") }
                if (oneIn(8)) throw AppStopped().also { tell("closed") }
                breakIn(phone, calls.getValue(phone).last())
                tell("]")
            }
        }
        if (how == 1) relay.after = atRequest else relay.before = atRequest
        val job = step()
        if (how == 2) {
            repeat(random.nextInt(40)) { yield() }
            if (job.isActive) {
                tell("[between:")
                if (oneIn(5)) close(phone).also { tell("closed") } else breakIn(phone, job)
                tell("]")
            }
        }
        job.join()
        relay.before = {}
        relay.after = {}
    }

    private fun breakIn(
        phone: SharingTestPhone,
        running: Job,
    ) {
        val viewer = viewers[if (oneIn(4)) 1 else 0]
        when (random.nextInt(10)) {
            0, 1 -> running.cancel().also { tell("cancelled") }
            2, 3 -> if (stops) stopAndMaybeMore(if (oneIn(2)) her else viewer.phone)
            4 -> sheAdds()
            5 -> sync(phones.random(random))
            6 -> scan(viewer)
            7 -> leavePage(viewers.find { it.phone == phone } ?: viewer)
            else -> trouble(phone)
        }
    }

    /** A stop, after which the app is closed or the stop cancelled at once, or neither. */
    private fun stopAndMaybeMore(phone: SharingTestPhone) {
        val job = stop(phone)
        when (random.nextInt(4)) {
            0 -> job.cancel().also { tell("cancelled") }
            1 -> close(phone).also { tell("closed") }
        }
    }

    private fun leavePage(viewer: Viewer) {
        val code = viewer.code ?: return
        tell("${name(viewer.phone)} leaves the page")
        code.forget()
        viewer.code = null
        viewer.left = !viewer.phone.sharing.on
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
        viewers.find { it.phone == phone }?.run { code = null }
    }

    private fun sync(
        phone: SharingTestPhone,
        look: Boolean = oneIn(2),
    ): Job = call(phone, "syncs") { sync(look) }

    private fun showCode(viewer: Viewer): Job =
        call(viewer.phone, "shows a code") {
            if (on) return@call
            leavePage(viewer)
            try {
                viewer.code = newCode()
                viewer.left = false
            } catch (e: RelayUnreachable) {
                tell("no code")
            }
        }

    private fun scan(viewer: Viewer): Job =
        call(her, "scans ${name(viewer.phone)} code") {
            viewer.code?.let {
                stopped = false
                tell("= ${share(it.text)}")
            }
        }

    private fun look(viewer: Viewer): Job =
        call(viewer.phone, "looks") {
            val code = viewer.code ?: return@call
            val result = lookForCalendar(code)
            tell("= $result")
            if (code.outcome != null) viewer.code = null
        }

    private fun stop(phone: SharingTestPhone): Job {
        val hers = sending.boxes().toList()
        val viewer = viewers.find { it.phone == phone }
        val his = viewer?.showing?.link?.calendarBox
        val job = call(phone, "stops") { stop() }
        // It holds at once, unless the phone had no room to save it.
        val holds = if (viewer == null) !phone.sharing.on else viewer.showing?.stopping != false
        assertTrue(holds || phone.room != null, "a stop that does not hold")
        if (holds) viewer?.stopped?.addAll(listOfNotNull(his)) ?: ended.addAll(hers)
        if (holds && viewer == null) stopped = true
        return job
    }

    /** What holds after every step. */
    private fun check() {
        assertTrue(sending.boxes().none { it in ended }, "she sends again what she ended")
        assertTrue(!stopped || !her.sharing.on, "shared after a stop, by a code scanned before it")
        for (viewer in viewers) {
            val showing = viewer.showing ?: continue
            assertTrue(!viewer.left, "shown after he left the page")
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
        landLate()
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
                assertTrue(
                    waits || day == 1 || (landed && day == 2),
                    "${name(it.phone)} shows what she does not share, and counts no days",
                )
            }
            if (day >= 3 && left.isEmpty() &&
                phones.all {
                    it.store.shareState.waitingNotes
                        .isEmpty()
                }
            ) {
                // Whatever she sent last gets its receipt.
                (phones + her).forEach { sync(it, look = true).join() }
                her.sharing.sawNotReceived()
                val wrong = wrong() ?: return
                // Her weekly file puts these right, and what became of that one is known a day later.
                assertTrue((restored || noteForgotten) && day < 10, wrong)
            }
            pass(1.days)
        }
        throw AssertionError("still shown after 70 days")
    }

    /** Whether the two phones match; false if nothing is shared, or a phone says rightly that something is wrong. */
    private fun agree(): Boolean {
        for (phone in phones) assertEquals(emptyList(), phone.store.shareState.waitingNotes, name(phone))
        return her.sharing.status().line == SharingLine.MATCHED
    }

    /** What the two phones should not leave so, or null. One without its key, or that nobody shows, must say so. */
    private fun wrong(): String? {
        val hers = her.sharing.status()
        val sent = sending ?: return "nothing shared, but ${hers.line}".takeIf { hers.line != SharingLine.OFF }
        val viewer = viewers.find { it.shown?.first == sent.link.calendarBox }
        val his = viewer?.phone?.sharing?.status()
        val lines = "${hers.line} and ${his?.line}"
        return when {
            his == null || sent.keyLost || viewer.showing?.keyLost == true -> {
                "$lines, with no dot".takeUnless { hers.dot || his?.dot == true }
            }

            // To his clock her last file is over a month old, so he is told so, rightly as far as his phone can know.
            his.line == SharingLine.MAY_BE_OLD && hisClock.time - his.at!! > 31.days -> {
                "$lines, that matched".takeIf { hers.line != SharingLine.MATCHED }
            }

            hers.line != SharingLine.MATCHED || his.line !in ALL_IS_WELL || hers.dot || his.dot -> {
                lines
            }

            else -> {
                "the calendars differ".takeIf {
                    her.store.changeLog.current() !=
                        viewer.phone.store.changeLog
                            .current()
                }
            }
        }
    }
}
