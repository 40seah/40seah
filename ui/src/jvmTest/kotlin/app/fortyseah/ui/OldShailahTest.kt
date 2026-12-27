package app.fortyseah.ui

import androidx.compose.runtime.Composable
import app.fortyseah.data.StoredEntry
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.facts.Tone
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.string
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.add
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleCycle
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.answer_confirm
import app.fortyseah.ui.res.answer_niddah
import app.fortyseah.ui.res.answer_ok
import app.fortyseah.ui.res.old_shailah_title
import app.fortyseah.ui.res.old_shailah_waiting
import app.fortyseah.ui.today.OldShailahCard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** An open shailah on Today: named, a tap away, and asked about once where an update made it matter; synthetic. */
class OldShailahTest : ScreenshotTests() {
    private val clock = TestClock(Instant.parse("2026-12-27T17:00:00Z"))
    private val store = freshStore(clock)

    /** The app as it starts, on a phone in use whose entries were all saved a while ago. */
    private fun updated(): AppModel {
        clock.advance(1.minutes)
        return AppModel(store, NoPlatform, clock).pastFirstRun()
    }

    private fun ask(at: String): StoredEntry = store.entries.add(EntryType.SHAILAH, Instant.parse(at), brooklyn)

    private val AppModel.view get() = assertNotNull(calendar.today()).view

    private val AppModel.old get() = shailahs.old(view.standing)

    private fun outcome(shailah: StoredEntry) = store.entries.get(shailah.id)?.shailahOutcome

    private val title get() = string(Res.string.old_shailah_title)

    @Test
    fun anOldShailahThatKeepsHerApartIsAskedAboutAndOkEndsIt() {
        store.add(sampleCycle())
        val shailah = ask("2026-12-06T15:00:00Z")
        val model = updated()
        assertEquals(Tone.SHAILAH_HELD, model.view.tone)
        drawingApp(model) {
            render()
            assertTrue(title in texts())
            assertTrue(texts().any { "Dec 6" in it && it.startsWith("Your shailah") }, "${texts()}")
            tap(string(Res.string.answer_ok))
            assertFalse(title in texts())
        }
        assertEquals(ShailahOutcome.CONTINUE, outcome(shailah))
        assertEquals(Tone.PERMITTED, model.view.tone)
    }

    @Test
    fun niddahOnTheCardAsksFirst() {
        store.add(sampleCycle())
        val shailah = ask("2026-12-06T15:00:00Z")
        drawingApp(updated()) {
            render()
            tap(string(Res.string.answer_niddah))
            assertEquals(ShailahOutcome.PENDING, outcome(shailah))
            tap(string(Res.string.answer_confirm))
        }
        assertEquals(ShailahOutcome.NIDDAH, outcome(shailah))
    }

    @Test
    fun stillWaitingEndsTheQuestionForGoodAndTheLineStays() {
        store.add(sampleCycle())
        val shailah = ask("2026-12-06T15:00:00Z")
        val model = updated()
        drawingApp(model) {
            render()
            tap(string(Res.string.old_shailah_waiting))
            assertFalse(title in texts())
            assertTrue(texts().any { it.startsWith("Shailah from Dec 6") }, "${texts()}")
        }
        assertEquals(ShailahOutcome.PENDING, outcome(shailah))
        assertNull(updated().old)
    }

    @Test
    fun aTapOnTheLineOpensThatShailah() {
        store.add(sampleCycle())
        ask("2026-12-05T15:00:00Z")
        val latest = ask("2026-12-06T15:00:00Z")
        val model = updated()
        model.shailahs.stillWaiting()
        drawingApp(model) {
            render()
            tap(texts().first { it.startsWith("Shailah from Dec 6") })
        }
        assertEquals(
            latest.id,
            model.entry.draft
                ?.editing
                ?.id,
        )
    }

    @Test
    fun oneAskedSinceTheUpdateIsNotAskedAbout() {
        store.add(sampleCycle())
        updated()
        clock.advance(1.minutes)
        ask("2026-12-26T15:00:00Z")
        val model = updated()
        assertEquals(Tone.SHAILAH_HELD, model.view.tone)
        assertNull(model.old)
    }

    @Test
    fun anOldShailahIsNotAskedAboutWhileTheSevenDaysKeepHerApart() {
        clock.time = Instant.parse("2026-12-06T16:00:00Z")
        store.add(sampleSeparation())
        ask("2026-12-06T15:00:00Z")
        val model = updated()
        assertTrue(model.view.lines.any { it is StatusLine.ShailahPending })
        assertNull(model.old)
    }

    @Test
    fun ofTwoOldShailahsTheOtherIsAskedAboutAfterAnAnswer() {
        store.add(sampleCycle())
        val first = ask("2026-12-05T15:00:00Z")
        val second = ask("2026-12-06T15:00:00Z")
        val model = updated()
        assertEquals(second.id, model.old?.id)
        model.shailahs.answerNow(second.id, ShailahOutcome.CONTINUE)
        assertEquals(first.id, model.old?.id)
    }

    @Test
    fun theCardIsDrawnInEveryLanguageAndWindow() {
        store.add(sampleCycle())
        ask("2026-12-06T15:00:00Z")
        val model = updated()
        val state = assertNotNull(model.calendar.today())
        val old = assertNotNull(model.old)
        val shailahs = model.shailahs
        val today =
            @Composable {
                TodayShot(
                    state,
                    openShailahs = 1,
                    card = { OldShailahCard(old, shailahs::previewAnswer, { _, _ -> }, {}, brooklyn) },
                )
            }
        inEveryLanguage { tag, rtl -> lightAndDark("today-old-shailah-$tag", rtl, content = today) }
        wholeInEveryWindow("today-old-shailah", mapOf("card" to today))
    }
}
