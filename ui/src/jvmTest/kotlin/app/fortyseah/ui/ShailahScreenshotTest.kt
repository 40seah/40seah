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
import app.fortyseah.ui.entry.ShailahListScreen
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.model.StatusLine
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Drawing the shailah screens also checks every text they use exists and every layout measures. */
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
        assertEquals(StatusLine.ShailahPending, state.view.lines.last())
        lightAndDark("shailah-today-$suffix", rtl) { TodayShot(state, openShailahs = open.size) }
        // However large the text, the bell stays at the end of the date's line; the shailah line may go under it.
        val bellName = string(assertNotNull(CardKind.NOTIFICATIONS.title))
        val where =
            nodesDrawn(rtl, LARGEST_FONT, { TodayShot(state, openShailahs = open.size) }) { node ->
                (textsOf(node) + descriptionsOf(node)).map { it to node.boundsInRoot }
            }.toMap()
        val bell = where.getValue(bellName)
        val date = where.filterKeys { it != bellName }.values.minBy { it.top }
        assertTrue(bell.top < date.bottom, "the bell is on the date's line in $suffix")
        assertTrue(if (rtl) bell.right <= date.left else bell.left >= date.right, "the bell is at the end in $suffix")
        lightAndDark("shailah-list-$suffix", rtl) {
            ShailahListScreen(open, model::previewAnswer, {}, { _, _ -> }, {}, null, {})
        }
        // Opened from Today or the list, a shailah is on the entry screen, as any saved entry is.
        model.openEntry(open.first().id)
        model.pickOutcome(ShailahOutcome.NIDDAH)
        val editing = assertNotNull(model.entry.draft)
        themed("shailah-edit-$suffix", rtl) { Entry(editing) }
        model.cancel()
        val day = assertNotNull(model.day(LocalDate(2026, 12, 6), now))
        themed("shailah-day-card-$suffix", rtl) { DayCardContent(day, {}, {}, {}) }
        themed("shailah-entry-$suffix", rtl) { Entry(newShailah) }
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
        themed("shailah-list-undo-large-text-$suffix", rtl, fontScale = LARGEST_FONT, content = undo)
    }

    private val newShailah =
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

    @Composable
    private fun Entry(draft: EntryDraft) {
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
