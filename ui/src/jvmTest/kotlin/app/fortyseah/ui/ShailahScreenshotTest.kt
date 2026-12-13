package app.fortyseah.ui

import androidx.compose.runtime.Composable
import app.fortyseah.data.ShailahKind
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.ui.entry.AnswerActions
import app.fortyseah.ui.entry.EntryActions
import app.fortyseah.ui.entry.EntryScreen
import app.fortyseah.ui.entry.ShailahCard
import app.fortyseah.ui.entry.ShailahListScreen
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.theme.FortySeahTheme
import app.fortyseah.ui.today.TodayScreen
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Duration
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
    private val store = testStore(clock)
    private val model =
        AppModel(store, NoPlatform, clock).also {
            it.currentPlace = brooklyn
            store.entries.add(EntryType.SIGHTING, Instant.parse("2026-11-29T15:00:00Z"), brooklyn)
            store.entries.add(EntryType.HEFSEK, Instant.parse("2026-12-03T20:00:00Z"), brooklyn)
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
        for (dark in listOf(false, true)) {
            val theme = if (dark) "dark" else "light"
            render("shailah-today-$suffix-$theme", rtl = rtl) {
                FortySeahTheme(dark) { TodayScreen(state, {}, false, {}, null, {}, openShailahs = open.size) }
            }
            render("shailah-list-$suffix-$theme", rtl = rtl) {
                FortySeahTheme(dark) {
                    ShailahListScreen(open, model::previewAnswer, {}, { _, _ -> }, {}, null, {})
                }
            }
        }
        model.openAnswer(open.first().id, fromList = true)
        model.pickAnswer(ShailahOutcome.NIDDAH)
        model.tickAnswer(3.seconds)
        val card = assertNotNull(model.answering)
        render("shailah-card-$suffix", rtl = rtl) {
            FortySeahTheme(false) {
                ShailahCard(card, false, true, { model.previewAnswer(card.shailah.id, it) }, NoAnswerActions)
            }
        }
        model.cancel()
        render("shailah-entry-$suffix", rtl = rtl) { FortySeahTheme(false) { Entry() } }
        render("shailah-list-empty-$suffix", rtl = rtl) {
            FortySeahTheme(true) { ShailahListScreen(emptyList(), { _, _ -> null }, {}, { _, _ -> }, {}, null, {}) }
        }
    }

    @Composable
    private fun Entry() {
        val draft =
            EntryDraft(
                EntryType.SHAILAH,
                now,
                brooklyn,
                AutoSave(10.seconds).pause(),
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
            actions = NoEntryActions,
            preview = model::previewDraft,
        )
    }

    @Test
    fun englishShailahScreens() {
        Locale.setDefault(Locale.ENGLISH)
        shots("en", rtl = false)
    }

    @Test
    fun hebrewShailahScreens() {
        Locale.setDefault(Locale.forLanguageTag("he"))
        shots("he", rtl = true)
    }

    private object NoEntryActions : EntryActions {
        override fun pause() {}

        override fun tick(step: Duration) {}

        override fun submit() {}

        override fun cancel() {}

        override fun pickType(type: EntryType) {}

        override fun showMore() {}

        override fun pickDate(date: LocalDate) {}

        override fun pickClock(time: LocalTime) {}

        override fun pickPlace(place: Place) {}

        override fun delete() {}
    }

    private object NoAnswerActions : AnswerActions {
        override fun pick(outcome: ShailahOutcome) {}

        override fun note(text: String) {}

        override fun pause() {}

        override fun tick(step: Duration) {}

        override fun submit() {}

        override fun notYet() {}

        override fun move(step: Int) {}
    }
}
