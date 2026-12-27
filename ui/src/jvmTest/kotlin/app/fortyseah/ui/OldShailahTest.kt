package app.fortyseah.ui

import androidx.compose.runtime.Composable
import app.fortyseah.data.StoredEntry
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.facts.Tone
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.middleOf
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.textsOf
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
import app.fortyseah.ui.res.offer_reminders_title
import app.fortyseah.ui.res.old_shailah_title
import app.fortyseah.ui.res.old_shailah_waiting
import app.fortyseah.ui.today.OldShailahCard
import org.jetbrains.compose.resources.StringResource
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

    /** The sample cycle, and a shailah of December 6 with no answer. */
    private fun askedLongAgo(): StoredEntry {
        store.add(sampleCycle())
        return ask("2026-12-06T15:00:00Z")
    }

    private fun ask(at: String): StoredEntry = store.entries.add(EntryType.SHAILAH, Instant.parse(at), brooklyn)

    private val AppModel.view get() = assertNotNull(calendar.today()).view

    private val AppModel.waiting get() = view.standing as? StatusLine.ShailahPending

    private val AppModel.old get() = waiting?.let(shailahs::old)

    private fun outcome(shailah: StoredEntry) = store.entries.get(shailah.id)?.shailahOutcome

    private val title get() = string(Res.string.old_shailah_title)

    @Test
    fun anOldShailahThatKeepsHerApartIsAskedAbout() {
        askedLongAgo()
        val model = updated()
        assertEquals(Tone.SHAILAH_HELD, model.view.tone)
        drawingApp(model) {
            render()
            assertTrue(title in texts())
            assertTrue(texts().any { "Dec 6" in it && it.startsWith("Your shailah") }, "${texts()}")
        }
    }

    /** Today's tone after a tap on [button] on the card, which asks first and names the shailah, and on Confirm. */
    private fun toneAfter(
        button: StringResource,
        answer: ShailahOutcome,
    ): Tone {
        val shailah = askedLongAgo()
        val model = updated()
        drawnStill(model) {
            tap(string(button))
            assertTrue(texts().any { it.startsWith("Sun, Dec 6, ") }, "${texts()}")
            assertEquals(ShailahOutcome.PENDING, outcome(shailah))
            tap(string(Res.string.answer_confirm))
            assertFalse(title in texts())
        }
        assertEquals(answer, outcome(shailah))
        return model.view.tone
    }

    @Test
    fun okOnTheCardAsksFirstAndThenSheIsPermitted() =
        assertEquals(Tone.PERMITTED, toneAfter(Res.string.answer_ok, ShailahOutcome.CONTINUE))

    @Test
    fun niddahOnTheCardAsksFirst() =
        assertEquals(Tone.NIDDAH, toneAfter(Res.string.answer_niddah, ShailahOutcome.NIDDAH))

    @Test
    fun stillWaitingEndsTheQuestionForGoodAndTheLineStays() {
        val shailah = askedLongAgo()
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
        ask("2026-12-05T15:00:00Z")
        val latest = askedLongAgo()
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
    fun onAPhoneWithNoEntriesYetNoneThatComesFromAFileIsOld() {
        updated()
        val now = clock.time
        clock.time = Instant.parse("2026-12-06T16:00:00Z")
        askedLongAgo()
        clock.time = now
        val model = updated()
        assertEquals(Tone.SHAILAH_HELD, model.view.tone)
        assertNull(model.old)
    }

    @Test
    fun anOldEntryMadeAShailahSinceTheUpdateIsNotAskedAbout() {
        store.add(sampleCycle())
        val bedikah = store.entries.add(EntryType.BEDIKAH, Instant.parse("2026-12-26T15:00:00Z"), brooklyn)
        updated()
        clock.advance(1.minutes)
        store.entries.edit(bedikah.id, type = EntryType.SHAILAH, outcome = ShailahOutcome.PENDING)
        val model = updated()
        assertEquals(Tone.SHAILAH_HELD, model.view.tone)
        assertNull(model.old)
    }

    @Test
    fun theShailahComesBeforeAnOfferWhichComesAfterIt() {
        askedLongAgo()
        val phone = ReminderPhone()
        clock.advance(1.minutes)
        val model = AppModel(store, phone, clock)
        model.setup.sawWhatsNew()
        model.pastFirstRun().returnToApp()
        phone.notificationsAllowed = false
        val offer = string(Res.string.offer_reminders_title)
        drawingApp(model) {
            render()
            assertTrue(title in texts() && offer !in texts(), "${texts()}")
            tap(string(Res.string.old_shailah_waiting))
            assertTrue(offer in texts() && title !in texts(), "${texts()}")
        }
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
        val first = ask("2026-12-05T15:00:00Z")
        val second = askedLongAgo()
        val model = updated()
        assertEquals(second.id, model.old?.id)
        model.shailahs.answerNow(second.id, ShailahOutcome.CONTINUE)
        assertEquals(first.id, model.old?.id)
    }

    @Test
    fun theCardIsDrawnInEveryLanguageAndWindow() {
        askedLongAgo()
        val model = updated()
        val state = assertNotNull(model.calendar.today())
        val old = assertNotNull(model.old)
        val shailahs = model.shailahs
        val today =
            @Composable {
                TodayShot(
                    state,
                    openShailahs = 1,
                    card = { OldShailahCard(old, old.date, shailahs::previewAnswer, { _, _ -> }, {}, brooklyn) },
                )
            }
        inEveryLanguage { tag, rtl ->
            lightAndDark("today-old-shailah-$tag", rtl, content = today)
            for (answer in listOf(Res.string.answer_ok, Res.string.answer_niddah)) {
                val button = middleOf(rtl, today) { textsOf(it).firstOrNull() == string(answer) }
                themed("today-old-shailah-${answer.key}-$tag", rtl, tap = button, content = today)
            }
        }
        wholeInEveryWindow("today-old-shailah", mapOf("card" to today))
    }
}
