package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import app.fortyseah.data.ShailahKind
import app.fortyseah.design.parts.markedTerms
import app.fortyseah.design.parts.plainTerms
import app.fortyseah.design.res.back
import app.fortyseah.design.res.cancel
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.AnswerPreview
import app.fortyseah.engine.facts.Ring
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.facts.TodayView
import app.fortyseah.engine.facts.Tone
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.screenkit.LARGEST_FONT
import app.fortyseah.screenkit.SETTLING_FRAMES
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.descriptionsOf
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.placedNodes
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.textsOf
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.screenkit.whileInWindow
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.add
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.sampleSeparation
import app.fortyseah.ui.calendar.DayCardContent
import app.fortyseah.ui.entry.ShailahListScreen
import app.fortyseah.ui.entry.answerEffect
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.answer_confirm
import app.fortyseah.ui.res.answer_effect_niddah_already
import app.fortyseah.ui.res.answer_effect_ok
import app.fortyseah.ui.res.answer_niddah
import app.fortyseah.ui.res.entry_answer
import app.fortyseah.ui.res.entry_mikvah_shailah_open
import app.fortyseah.ui.res.shailah_kind_bedikah
import app.fortyseah.ui.res.shailah_kind_other
import app.fortyseah.ui.res.shailah_kind_spotting
import app.fortyseah.ui.res.status_caution_hefsek_not_clean
import app.fortyseah.ui.today.BedikahWeekScreen
import app.fortyseah.zmanim.ui.res.place_current
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** Drawing the shailah screens also checks every text they use exists and every layout measures. */
class ShailahScreenshotTest : ScreenshotTests() {
    private val now = Instant.parse("2026-12-06T16:00:00Z")
    private val clock = TestClock(now)
    private val store = freshStore(clock)
    private val model =
        AppModel(store, NoPlatform, clock).also {
            it.locations.chooseDefaultPlace(brooklyn)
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
                kind = ShailahKind.SPOTTING,
            )
        }

    private fun shots(
        suffix: String,
        rtl: Boolean,
    ) {
        val open = model.shailahs.openShailahs()
        assertEquals(2, open.size)
        val state = assertNotNull(model.calendar.today(now))
        assertEquals(StatusLine.ShailahPending(open.last().id, LocalDate(2026, 12, 6)), state.view.lines.last())
        lightAndDark("shailah-today-$suffix", rtl) { TodayShot(state, openShailahs = open.size) }
        // However large the text, the bell stays at the end of the date's line; the shailah line may go under it.
        val bellName = string(CardKind.NOTIFICATIONS.title)
        val where =
            nodesDrawn(rtl, LARGEST_FONT, { TodayShot(state, openShailahs = open.size) }) { node ->
                (textsOf(node) + descriptionsOf(node)).map { it to node.boundsInRoot }
            }.toMap()
        val bell = where.getValue(bellName)
        val date = where.filterKeys { it != bellName }.values.minBy { it.top }
        assertTrue(bell.top < date.bottom, "the bell is on the date's line in $suffix")
        assertTrue(if (rtl) bell.right <= date.left else bell.left >= date.right, "the bell is at the end in $suffix")
        val list = @Composable { ShailahListScreen(open, model.shailahs::previewAnswer, {}, { _, _ -> }, {}, brooklyn) }
        lightAndDark("shailah-list-$suffix", rtl, content = list)
        val week = @Composable { BedikahWeekScreen(model.bedikos.bedikahDays(now), { _, _ -> }, {}, {}) }
        lightAndDark("bedikah-week-$suffix", rtl, content = week)
        // Places gone into, so Back as on the Settings pages, not the entry screen's Close.
        for (page in listOf(list, week)) {
            val described = nodesDrawn(rtl, content = page, read = ::descriptionsOf)
            assertTrue(string(DesignRes.string.back) in described, "Back in $suffix")
            assertFalse(string(DesignRes.string.cancel) in described, "no Close in $suffix")
        }
        // Niddah, swiped, asks first with what it would change.
        val shailah = open.first()
        val effect =
            composed { keep ->
                keep(
                    answerEffect(
                        ShailahOutcome.NIDDAH,
                        shailah.at,
                        shailah.place,
                        brooklyn,
                        shailah,
                    ) {
                        model.shailahs.previewAnswer(shailah.id, ShailahOutcome.NIDDAH)
                    },
                )
            }
        val niddah = string(Res.string.answer_niddah)
        val asked =
            whileComposed(rtl = rtl, content = list) { scene ->
                val row = scene.placedNodes().first { SemanticsActions.CustomActions in it.config }
                row.config[SemanticsActions.CustomActions].first { it.label == niddah }.action()
                scene.settle(0)
                scene.texts()
            }
        assertTrue(string(Res.string.answer_confirm) in asked, "Niddah asks first in $suffix")
        assertTrue(effect.isNotEmpty() && asked.containsAll(effect.map(::plainTerms)), "what Niddah changes in $suffix")
        assertTrue(asked.none { markedTerms(it).isNotEmpty() }, "no term marks in $suffix")
        // Opened from Today or the list, a shailah is on the entry screen, as any saved entry is.
        model.entry.openEntry(shailah.id)
        model.entry.pickOutcome(ShailahOutcome.NIDDAH)
        val editing = assertNotNull(model.entry.draft)
        themed("shailah-edit-$suffix", rtl) { EntryShot(model, editing) }
        model.entry.cancel()
        val day = assertNotNull(model.calendar.day(LocalDate(2026, 12, 6), now))
        themed("shailah-day-card-$suffix", rtl) { DayCardContent(day, {}, {}, {}) }
        themed("shailah-entry-$suffix", rtl) { EntryShot(model, newShailah) }
        themed("shailah-list-empty-$suffix", rtl, dark = true) {
            ShailahListScreen(emptyList(), { _, _ -> null }, {}, { _, _ -> }, {}, brooklyn)
        }
    }

    @Test
    fun aShailahsEntryIsWholeOrAScrollAwayInEveryWindow() {
        val saved = model.shailahs.openShailahs().first()
        model.entry.openEntry(saved.id)
        val editing = assertNotNull(model.entry.draft)
        val drafts = mapOf("entry" to newShailah, "edit" to editing)
        wholeInEveryWindow("shailah", drafts.mapValues { (_, draft) -> { EntryShot(model, draft) } })
    }

    @Test
    fun theAnswerOfOneThatWaitsIsScrolledIntoView() {
        model.entry.openEntry(
            model.shailahs
                .openShailahs()
                .first()
                .id,
        )
        val answer = string(Res.string.entry_answer)
        whileInWindow(TestWindow.TINY, asPage = true, frames = SETTLING_FRAMES, content = { EntryShot(model) }) {
            val row = it.placedNodes().single { node -> answer in textsOf(node) }
            assertTrue(row.boundsInRoot.height >= row.size.height - 1, "${row.boundsInRoot}")
        }
    }

    /** The list previews at the phone's place, so its lines name that city, not the shailah's. */
    @Test
    fun theListsPreviewNamesTheCityItsTimesWereWorkedOutFor() {
        val preview =
            AnswerPreview(
                TodayView(
                    Action.HEFSEK,
                    Ring.Segments(Tone.NIDDAH, 5, 5),
                    listOf(StatusLine.HefsekBy(now, LocalDate(2026, 12, 6))),
                ),
                isSighting = true,
            )
        val list = @Composable {
            ShailahListScreen(model.shailahs.openShailahs(), { _, _ -> preview }, {}, { _, _ -> }, {}, jerusalem)
        }
        val asked =
            whileComposed(content = list) { scene ->
                val row = scene.placedNodes().first { SemanticsActions.CustomActions in it.config }
                val niddah = string(Res.string.answer_niddah)
                row.config[SemanticsActions.CustomActions].first { it.label == niddah }.action()
                scene.settle(0)
                scene.texts()
            }
        val city = checkNotNull(jerusalem.label)
        assertTrue(asked.any { it.endsWith(" · $city") }, "$asked")
    }

    /** Asked in Jerusalem, listed at home in Brooklyn: its own time is Jerusalem's, what follows is Brooklyn's. */
    @Test
    fun aShailahNamesTheCityItWasMadeIn() {
        val at = Instant.parse("2026-12-06T08:00:00Z")
        val there = store.entries.add(EntryType.SHAILAH, at, jerusalem, kind = ShailahKind.BEDIKAH)
        val end = " · ${jerusalem.label}"
        inEveryLanguage { tag, rtl ->
            val list = @Composable {
                ShailahListScreen(
                    listOf(there),
                    model.shailahs::previewAnswer,
                    {},
                    { _, _ -> },
                    {},
                    brooklyn,
                )
            }
            assertEquals(
                1,
                textsDrawn(content = list).count {
                    it.endsWith(end)
                },
                "in the list in $tag: ${textsDrawn(content = list)}",
            )
            val day = assertNotNull(model.calendar.day(LocalDate(2026, 12, 6), now))
            val card = textsDrawn { DayCardContent(day, {}, {}, {}) }
            assertEquals(1, card.count { it.endsWith(end) }, "on the day's card in $tag: $card")
            val effect =
                composed { keep ->
                    keep(
                        answerEffect(ShailahOutcome.NIDDAH, at, jerusalem, brooklyn, there) {
                            model.shailahs.previewAnswer(there.id, ShailahOutcome.NIDDAH)
                        },
                    )
                }
            assertTrue(effect.first().endsWith(end), "what Niddah counts as in $tag: $effect")
            assertTrue(effect.drop(1).none { it.endsWith(end) }, "what follows it in $tag: $effect")
            drawnWhole("city-long-shailah-$tag", TestWindow.SPLIT, rtl, LARGEST_FONT, asPage = true, content = list)
        }
    }

    /** Before a hefsek a spot is only kept: the page has no answer, and the day's card does not say that it waits. */
    @Test
    fun aSpotBeforeAHefsekAsksNothing() {
        val at = Instant.parse("2026-12-02T15:00:00Z")
        store.entries.add(EntryType.SHAILAH, at, brooklyn, kind = ShailahKind.SPOTTING)
        inEveryLanguage { tag, rtl ->
            val spotting = string(Res.string.shailah_kind_spotting)
            val day = assertNotNull(model.calendar.day(LocalDate(2026, 12, 2), now))
            val card = @Composable { DayCardContent(day, {}, {}, {}) }
            assertTrue(spotting in textsDrawn(content = card), "on the day's card in $tag")
            lightAndDark("spotting-day-card-$tag", rtl, content = card)
            val draft = newShailah.copy(at = at, kinds = listOf(ShailahKind.SPOTTING), outcome = ShailahOutcome.PENDING)
            val page = @Composable { EntryShot(model, draft) }
            val words = textsDrawn(content = page)
            assertTrue(spotting in words, "$words")
            listOf(Res.string.shailah_kind_bedikah, Res.string.shailah_kind_other, Res.string.entry_answer).forEach {
                assertFalse(string(it) in words, "$words")
            }
            lightAndDark("spotting-entry-$tag", rtl, content = page)
            drawnWhole("spotting-entry-large-$tag", TestWindow.TINY, rtl, LARGEST_FONT, asPage = true, content = page)
        }
    }

    /** A bedikah that evening was not clean: Today and the day's card say so, and so does the answer's effect before. */
    @Test
    fun aCancelledHefsekSaysWhy() {
        val at = Instant.parse("2026-12-04T02:30:00Z")
        val before = sampleModel(at, history = sampleSeparation())
        val after = sampleModel(at, history = sampleSeparation().apply { bloodOnBedikah("2026-12-03T21:00") })
        val today = assertNotNull(after.calendar.today())
        val day = assertNotNull(after.calendar.day(LocalDate(2026, 12, 3)))
        // Before that day's sunset, with the first day of the next in place of its time.
        val afternoon =
            sampleModel(
                Instant.parse("2026-12-03T20:30:00Z"),
                history = sampleSeparation().apply { bloodOnBedikah("2026-12-03T15:15") },
            )
        val sooner = assertNotNull(afternoon.calendar.today())
        val draft = newShailah.copy(at = at, openedAt = at, kind = ShailahKind.BEDIKAH, outcome = ShailahOutcome.NIDDAH)
        inEveryLanguage { tag, rtl ->
            val why = plainTerms(string(Res.string.status_caution_hefsek_not_clean))
            val asked = @Composable { EntryShot(before, draft) }
            val effect = textsDrawn(content = asked).flatMap(String::lines)
            assertTrue(string(Res.string.answer_effect_niddah_already) in effect && why in effect, "$effect")
            // Tall enough for all that the answer brings.
            lightAndDark("hefsek-cancelled-answer-$tag", rtl, height = 1200, content = asked)
            val shown = @Composable { TodayShot(today) }
            assertTrue(why in textsDrawn(content = shown), "on Today in $tag")
            lightAndDark("hefsek-cancelled-today-$tag", rtl, content = shown)
            lightAndDark("hefsek-cancelled-afternoon-$tag", rtl) { TodayShot(sooner) }
            drawnWhole(
                "hefsek-cancelled-large-$tag",
                TestWindow.TINY,
                rtl,
                LARGEST_FONT,
                asPage = true,
                content = shown,
            )
            themed("hefsek-cancelled-day-card-$tag", rtl) { DayCardContent(day, {}, {}, {}) }
        }
    }

    @Test
    fun theCountOnTodayFollowsAnAnswerFromAnotherPhone() {
        val older = model.shailahs.openShailahs().first()
        model.pastFirstRun()
        drawingApp(model) {
            render()
            assertTrue(texts().any { it.startsWith("2 ") }, "${texts()}")
            // Today itself goes on showing the newer one.
            store.entries.edit(older.id, outcome = ShailahOutcome.CONTINUE)
            render()
            assertFalse(texts().any { it.startsWith("2 ") }, "${texts()}")
        }
    }

    @Test
    fun okIsAsIfSheHadNotAsked() {
        val words = textsDrawn { EntryShot(model, newShailah.copy(outcome = ShailahOutcome.CONTINUE)) }
        assertTrue(string(Res.string.answer_effect_ok) in words.flatMap(String::lines), "$words")
    }

    @Test
    fun aMikvahOnAnOpenShailahSaysItHoldsOnlyIfItIsOk() {
        clock.time = Instant.parse("2026-12-10T20:00:00Z")
        val warning = string(Res.string.entry_mikvah_shailah_open)

        fun words(): List<String> {
            model.entry.press(Action.MIKVAH)
            val draft = assertNotNull(model.entry.draft)
            return textsDrawn { EntryShot(model, draft) }.flatMap(String::lines).also { model.entry.cancel() }
        }
        assertTrue(warning in words())
        model.shailahs.openShailahs().forEach { store.entries.edit(it.id, outcome = ShailahOutcome.CONTINUE) }
        assertFalse(warning in words())
    }

    @Test
    fun oneEffectNamesAPlaceWithNoNameOneWay() {
        val unnamed = brooklyn.copy(label = null)
        val effect =
            composed { keep ->
                keep(
                    answerEffect(ShailahOutcome.NIDDAH, now, unnamed, unnamed, null) {
                        model.shailahs.previewDraft(newShailah.copy(place = unnamed))
                    },
                )
            }
        val here = string(ZmanimRes.string.place_current)
        assertTrue(effect.first().endsWith(" · $here"), "$effect")
        assertTrue(effect.drop(1).any { it.endsWith(" · $here") }, "$effect")
    }

    private val newShailah =
        EntryDraft(
            EntryType.SHAILAH,
            now,
            brooklyn,
            AutoSave(10.seconds).pause(),
            ownTime = now,
            kind = ShailahKind.SPOTTING,
            outcome = ShailahOutcome.NIDDAH,
            note = "After the second bedikah",
        )

    @Test
    fun englishShailahScreens() = inLanguage("en", ::shots)

    @Test
    fun hebrewShailahScreens() = inLanguage("he", ::shots)

    @Test
    fun yiddishShailahScreens() = inLanguage("yi", ::shots)
}
