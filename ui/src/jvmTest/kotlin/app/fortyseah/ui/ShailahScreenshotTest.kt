package app.fortyseah.ui

import androidx.compose.runtime.Composable
import app.fortyseah.data.ShailahKind
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.ui.calendar.DayCardContent
import app.fortyseah.ui.entry.EntryScreen
import app.fortyseah.ui.entry.ShailahCard
import app.fortyseah.ui.entry.ShailahListScreen
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.AutoSave
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Renders the shailah screens (spec, "Shailah"): Today with the open-shailos chip, the list, the card and the
 * entry screen with a kind and an answer, in English and Hebrew, light and dark, to ui/build/screenshots. Drawing
 * them also checks that every text they use exists and every layout measures. The history is synthetic.
 */
class ShailahScreenshotTest : ScreenshotTests() {
    private val now = Instant.parse("2026-12-06T16:00:00Z")
    private val clock = TestClock(now)
    private val store = freshStore(clock)
    private val model =
        AppModel(store, NoPlatform, clock).also {
            it.currentPlace = brooklyn
            store.add(sampleSeparation())
            store.entries.add(
                EntryType.SHAILAH,
                Instant.parse("2026-12-05T14:05:00Z"),
                brooklyn,
                kind = ShailahKind.BEDIKAH,
            )
            store.entries.add(
                EntryType.SHAILAH,
                Instant.parse("2026-12-06T15:20:00Z"),
                brooklyn,
                kind = ShailahKind.STAIN,
            )
        }

    private fun shots(
        suffix: String,
        rtl: Boolean,
    ) {
        val open = model.openShailahs()
        assertEquals(2, open.size)
        val state = assertNotNull(model.today(now))
        assertEquals(Action.SHAILAH, state.view.action)
        lightAndDark("shailah-today-$suffix", rtl) { TodayShot(state, openShailahs = open.size) }
        lightAndDark("shailah-list-$suffix", rtl) {
            ShailahListScreen(open, model::previewAnswer, {}, { _, _ -> }, {}, null, {})
        }
        model.openAnswer(open.first().id, fromList = true)
        model.pickAnswer(ShailahOutcome.NIDDAH)
        model.answer.tick(3.seconds)
        val card = assertNotNull(model.answer.draft)
        themed("shailah-card-$suffix", rtl) {
            ShailahCard(
                card,
                false,
                true,
                { model.previewAnswer(card.shailah.id, it) },
                NoAnswerActions,
                NoCountdownActions,
            )
        }
        model.cancel()
        val day = assertNotNull(model.day(LocalDate(2026, 12, 6), now))
        themed("shailah-day-card-$suffix", rtl) { DayCardContent(day, {}, {}, {}, {}) }
        themed("shailah-entry-$suffix", rtl) { Entry() }
        themed("shailah-list-empty-$suffix", rtl, dark = true) {
            ShailahListScreen(emptyList(), { _, _ -> null }, {}, { _, _ -> }, {}, null, {})
        }
        // Last, because it changes the history: one shailah answered from the list, with Undo offered.
        model.answerNow(open.last().id, ShailahOutcome.CONTINUE)
        val undo =
            @Composable {
                ShailahListScreen(model.openShailahs(), model::previewAnswer, {}, { _, _ -> }, {}, model.justSaved, {})
            }
        lightAndDark("shailah-list-undo-$suffix", rtl, content = undo)
        themed("shailah-list-undo-large-text-$suffix", rtl, fontScale = 2f, content = undo)
    }

    @Composable
    private fun Entry() {
        val draft =
            EntryDraft(
                EntryType.SHAILAH,
                now,
                brooklyn,
                AutoSave(10.seconds).pause(),
                ownTime = now,
                kind = ShailahKind.STAIN,
                outcome = ShailahOutcome.NIDDAH,
                note = "After the second bedikah",
            )
        EntryScreen(
            draft = draft,
            now = now,
            currentPlace = brooklyn,
            recentPlaces = emptyList(),
            sunset = { _, _ -> Instant.parse("2026-12-06T21:29:00Z") },
            entryDay = model::entryDay,
            actions = NoEntryActions,
            countdown = NoCountdownActions,
            preview = model::previewDraft,
        )
    }

    @Test
    fun englishShailahScreens() = inLanguage("en", ::shots)

    @Test
    fun hebrewShailahScreens() = inLanguage("he", ::shots)
}
