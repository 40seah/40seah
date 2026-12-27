package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import app.fortyseah.data.ShailahKind
import app.fortyseah.design.parts.markedTerms
import app.fortyseah.design.parts.plainTerms
import app.fortyseah.design.res.back
import app.fortyseah.design.res.cancel
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.Ring
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.facts.TodayView
import app.fortyseah.engine.facts.Tone
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.screenkit.LARGEST_FONT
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
import app.fortyseah.testing.History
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
import app.fortyseah.ui.res.answer_effect_ok
import app.fortyseah.ui.res.answer_niddah
import app.fortyseah.ui.res.entry_mikvah_shailah_open
import app.fortyseah.ui.res.status_permitted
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
                kind = ShailahKind.STAIN,
            )
        }

    private fun shots(
        suffix: String,
        rtl: Boolean,
    ) {
        val open = model.shailahs.openShailahs()
        assertEquals(2, open.size)
        val state = assertNotNull(model.calendar.today(now))
        assertEquals(StatusLine.ShailahPending, state.view.lines.last())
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

    /** The list previews at the phone's place, so its lines name that city, not the shailah's. */
    @Test
    fun theListsPreviewNamesTheCityItsTimesWereWorkedOutFor() {
        val preview =
            TodayView(
                Action.HEFSEK,
                Ring.Segments(Tone.NIDDAH, 5, 5),
                listOf(StatusLine.HefsekBy(now, LocalDate(2026, 12, 6))),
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

    @Test
    fun okSaysSheIsPermittedOnceOnlyTheAnswerIsWaitedFor() {
        val (answered, open) = model.shailahs.openShailahs()
        store.entries.edit(answered.id, outcome = ShailahOutcome.CONTINUE)
        val unchanged = string(Res.string.answer_effect_ok)
        val permitted = string(Res.string.status_permitted)

        fun words(name: String): List<String> {
            model.entry.openEntry(open.id)
            model.entry.pickOutcome(ShailahOutcome.CONTINUE)
            val editing = assertNotNull(model.entry.draft)
            themed(name) { EntryShot(model, editing) }
            return textsDrawn { EntryShot(model, editing) }.flatMap(String::lines).also { model.entry.cancel() }
        }
        val before = words("shailah-ok-seven-days")
        assertTrue(unchanged in before && permitted !in before, "$before")
        store.add(History().apply { mikvah("2026-12-10T20:00") })
        clock.time = Instant.parse("2026-12-11T16:00:00Z")
        val after = words("shailah-ok-after-mikvah")
        assertTrue(permitted in after && unchanged !in after, "$after")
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
            kind = ShailahKind.STAIN,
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
