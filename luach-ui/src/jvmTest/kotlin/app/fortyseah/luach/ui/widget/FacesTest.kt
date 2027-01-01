package app.fortyseah.luach.ui.widget

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.holidayText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.weekdayTimeText
import app.fortyseah.design.text.zmanName
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.TestApp
import app.fortyseah.luach.ui.goesByMagenAvraham
import app.fortyseah.luach.ui.named
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.card_over
import app.fortyseah.luach.ui.res.chametz
import app.fortyseah.luach.ui.res.chanukah
import app.fortyseah.luach.ui.res.chanukah_candles
import app.fortyseah.luach.ui.res.fast
import app.fortyseah.luach.ui.res.fast_begins
import app.fortyseah.luach.ui.res.fast_ends
import app.fortyseah.luach.ui.res.kiddush_levana
import app.fortyseah.luach.ui.res.shabbos_ends_name
import app.fortyseah.luach.ui.res.tile_over
import app.fortyseah.luach.ui.res.widget_no_place
import app.fortyseah.luach.ui.res.yom_tov_ends_name
import app.fortyseah.luach.ui.text.OwnZmanNames
import app.fortyseah.luach.ui.text.matterWords
import app.fortyseah.luach.ui.theme.CAUTION_CHIP
import app.fortyseah.luach.ui.theme.SKY
import app.fortyseah.luach.ui.theme.luachPalette
import app.fortyseah.luach.ui.today.TodayBanner
import app.fortyseah.luach.ui.today.TodayTab
import app.fortyseah.places.Place
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.testing.LEADING_MATTERS
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.tromso
import app.fortyseah.zmanim.AtAGlance
import app.fortyseah.zmanim.Authority
import app.fortyseah.zmanim.Candles
import app.fortyseah.zmanim.Chametz
import app.fortyseah.zmanim.ChanukahLighting
import app.fortyseah.zmanim.ComingRest
import app.fortyseah.zmanim.Fast
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.OmerCount
import app.fortyseah.zmanim.PlacedTile
import app.fortyseah.zmanim.Sky
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.res.place_current
import app.fortyseah.zmanim.ui.res.zman_none
import app.fortyseah.zmanim.ui.text.noTimeText
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** What the home screen widgets say, beside what Today says at the same moment. */
class FacesTest : ScreenshotTests(::luachPalette) {
    private fun model(
        now: String,
        place: Place = brooklyn,
    ) = TestApp(now).openAt(place)

    private fun LuachModel.glance(place: Place = brooklyn): AtAGlance = atAGlance(now(), place)

    private fun LuachModel.faces(place: Place = brooklyn): Faces =
        checkNotNull(read { faces(glance(place), place, shitos.chanukah) })

    private fun <T> read(text: @Composable () -> T): T = composed { keep -> keep(text()) }

    /** The texts of the card that leads the banner, drawn alone. */
    private fun LuachModel.leadingCard(): List<String> {
        val today = glance().today
        return textsDrawn(
            content =
                named(this) {
                    TodayBanner(
                        today.copy(cards = listOf(today.cards[today.leader])),
                        brooklyn,
                        shitos.chanukah,
                        rememberPagerState { 1 },
                        now(),
                        {},
                    ) { null }
                },
        )
    }

    private fun rest(now: String) = model(now).run { glance().rest to faces().rest }

    @Test
    fun theNextFaceSaysWhatTheBannerSays() =
        inEveryLanguage { language, _ ->
            for ((now, matter) in LEADING_MATTERS) {
                val model = model(now)
                val at = "$now in $language"
                val today = model.glance().today
                assertEquals(matter, today.cards[today.leader].matter::class, at)
                val card = model.leadingCard()
                val face = model.faces().next
                val said = listOfNotNull(face.words, face.figure, face.chip, face.line)
                assertEquals(emptyList(), said - card.toSet(), "not on the card at $at: $card")
                assertEquals(matter != OmerCount::class, face.chip != null, at)
            }
        }

    /** The short name has the matter's time beside it alone, as in the smallest widgets. */
    @Test
    fun aShortNameSaysWhatItsTimeIs() =
        inEveryLanguage { language, _ ->
            fun name(now: String) = model(now).faces().next.short
            val (before, during) = name("2027-03-21T21:15") to name("2027-03-22T11:00")
            assertEquals(string(Res.string.fast_begins) to string(Res.string.fast_ends), before to during, language)
            val lastMoon = read { OwnZmanNames { zmanName(LuachZman.LATEST_KIDDUSH_LEVANA.title) } }
            assertEquals(lastMoon, name("2027-01-21T18:40"), language)
            assertEquals(string(Res.string.chanukah_candles), name("2026-12-07T18:30"), language)
        }

    /** The names beside the banner's dots, where no time is. */
    @Test
    fun theBannerNamesEachOfThemWithoutItsTime() =
        inEveryLanguage { language, _ ->
            val names =
                mapOf(
                    "2027-03-21T21:15" to Res.string.fast,
                    "2027-03-22T11:00" to Res.string.fast,
                    "2027-01-21T18:40" to Res.string.kiddush_levana,
                    "2026-12-07T18:30" to Res.string.chanukah,
                    // Both of its deadlines at once.
                    "2027-04-21T09:20" to Res.string.chametz,
                )
            for ((now, name) in names) {
                val today = model(now).glance().today
                val matter = today.cards[today.leader].matter
                val hint = read { matterWords(matter, today, brooklyn, ChanukahLighting.NIGHTFALL).hint }
                assertEquals(string(name), hint, "$now in $language")
            }
        }

    @Test
    fun besideTheNextZmanStandTheOneBeforeItAndTheOneAfter() {
        val face = model("2026-12-29T10:00").faces().next
        val line = FaceLine(assertNotNull(face.icon), face.short, face.figure)
        val expected =
            listOf(
                FaceLine(LineIcon.SCROLL, "Shema", "9:38\u00A0AM · Passed"),
                FaceLine(LineIcon.GLOSSARY, "Tefillah", "10:25\u00A0AM"),
                FaceLine(LineIcon.NOON, "Chatzos", "11:57\u00A0AM"),
            )
        assertEquals(expected, listOf(face.passed, line, face.after))
        assertEquals("Sof zman tefillah", face.words)
    }

    @Test
    fun theCityHasTheNameThatTodayHas() =
        inEveryLanguage { language, _ ->
            val unnamed = string(ZmanimRes.string.place_current)
            for ((place, name) in listOf(brooklyn to "Brooklyn, NY", brooklyn.copy(label = null) to unnamed)) {
                val faces = model("2026-12-29T10:00", place).faces(place)
                assertEquals(listOf(name, name), listOf(faces.next.place, faces.rest.place), language)
                val lines = listOf(faces.next.lineAndPlace, faces.day.dateAndPlace)
                val before = listOf(checkNotNull(faces.next.line), faces.day.hebrewDate)
                assertEquals(before.map { read { dateLineText(it, name) } }, lines, language)
            }
        }

    @Test
    fun aFastHasNoPictureAndAnyOtherMatterHasOne() {
        for ((now, matter) in LEADING_MATTERS) {
            assertEquals(matter == Fast::class, model(now).faces().next.icon == null, now)
        }
    }

    @Test
    fun aTimeSomeDaysAwayHasItsWeekday() {
        fun candles(now: String) =
            model(now)
                .apply { todays.put(listOf(PlacedTile(Zman.CANDLE_LIGHTING))) }
                .faces()
                .day.rows
                .single()
                .line.time
        assertEquals("Fri 4:21\u00A0PM", candles("2026-12-29T12:00"))
        assertEquals("4:21\u00A0PM", candles("2027-01-01T12:00"))
    }

    @Test
    fun whereTheSunGivesNoTimeThereIsADashAndWhy() =
        inEveryLanguage { language, _ ->
            val model = TestApp("2026-12-20T07:00").openAt(tromso, by = Authority.ATERET_TORAH)
            val today = model.glance(tromso).today
            assertNull(assertIs<Fast>(today.cards[today.leader].matter).at)
            val face = model.faces(tromso).next
            assertEquals(string(ZmanimRes.string.zman_none) to null, face.figure to face.chip, language)
            assertEquals(read { noTimeText(today.sun) }, face.line, language)
        }

    @Test
    fun overByHisShitaItSaysUntilWhenAnotherIsOpen() {
        val model = model(OVER).apply { goesByMagenAvraham() }
        val row =
            model
                .faces()
                .day.rows
                .single { it.isNext }
        assertTrue(row.isOver && !row.isPassed, "$row")
        assertEquals("Until 9:36\u00A0AM · Ba’al HaTanya", model.faces().next.line)
        inEveryLanguage { language, _ ->
            val face = model.faces().next
            val card = model.leadingCard()
            assertEquals(string(Res.string.card_over), card.first(), language)
            assertTrue(face.isOver, language)
            assertTrue(face.line in card, "${face.line} in $card in $language")
            assertEquals(CAUTION_CHIP, face.ink.chip and RGB, language)
            assertEquals(string(Res.string.tile_over), model.faces().over, language)
        }
    }

    @Test
    fun onErevPesachItIsTheSoonerDeadline() {
        val names =
            listOf("09:20", "10:35", "11:00").map { time ->
                val model = model("2027-04-21T$time").apply { goesByMagenAvraham() }
                assertIs<Chametz>(model.glance().today.run { cards[leader].matter })
                model.faces().next.run { Triple(words, short, isOver) }
            }
        val (eating, burning) = "Sof zman achilas chametz" to "Sof zman biur chametz"
        val expected = listOf(eating to false, eating to true, burning to false)
        assertEquals(expected.map { (name, isOver) -> Triple(name, name, isOver) }, names)
    }

    @Test
    fun theZmanAfterTheCandlesSaysWhenItIsOverByHisShita() {
        val model = model("2027-01-01T09:20")
        assertIs<Candles>(model.glance().today.run { cards[leader].matter })
        val open = model.faces().next
        assertFalse(open.afterIsOver, "$open")
        model.goesByMagenAvraham()
        val over = model.faces().next
        assertEquals(assertNotNull(open.after).name, over.after?.name)
        assertTrue(over.afterIsOver, "$over")
    }

    @Test
    fun aPlainShabbosHasNoWeekdayAndAYomTovHas() {
        val (shabbos, plain) = rest("2026-12-29T12:00")
        assertEquals(listOf("Shemos", "4:21\u00A0PM"), listOf(plain.title, plain.candles.line.time))
        assertEquals(listOf(null, null), listOf(plain.candles, plain.ends).map { it.day })
        // The last days of Pesach 5787 are Wednesday and Thursday.
        val (yomTov, face) = rest(LAST_DAYS)
        assertEquals(listOf("Tue", "Thu"), listOf(face.candles, face.ends).map { it.day })
        inEveryLanguage { language, _ ->
            assertTimes(shabbos, rest("2026-12-29T12:00").second, Res.string.shabbos_ends_name, language) { at, tz ->
                timeText(at, tz)
            }
            assertTimes(yomTov, rest(LAST_DAYS).second, Res.string.yom_tov_ends_name, language) { at, tz ->
                weekdayTimeText(at, tz)
            }
        }
    }

    private fun assertTimes(
        rest: ComingRest,
        face: RestFace,
        ends: StringResource,
        language: String,
        timeOf: @Composable (Instant, TimeZone) -> String,
    ) {
        val times = read { listOf(rest.candles.at, rest.ends.at).map { timeOf(checkNotNull(it), brooklyn.timeZone) } }
        val parts = listOf(face.candles, face.ends)
        assertEquals(times, parts.map { it.line.time }, language)
        assertEquals(times, parts.map { listOfNotNull(it.day, it.time).joinToString(" ") }, language)
        assertEquals(string(ends), face.ends.line.name, language)
    }

    @Test
    fun aShabbosWithNoParshaHasItsHolidaysName() =
        inEveryLanguage { language, _ ->
            val (rest, face) = rest("2028-04-13T12:00")
            val day = rest.days.single()
            assertEquals(LocalDate(2028, 4, 15) to null, day.date to rest.parsha)
            assertEquals(read { assertNotNull(holidayText(day)) }, face.title, language)
        }

    @Test
    fun onceShabbosIsOnTheCandlesHavePassed() {
        val (_, friday) = rest("2027-01-01T16:20")
        val (_, shabbos) = rest("2027-01-02T12:00")
        assertEquals(listOf(false, true), listOf(friday, shabbos).map { it.candlesAreOver })
        assertEquals(friday.ends, shabbos.ends)
        assertEquals(SKY.getValue(Sky.SUNSET).inks(), shabbos.ink)
    }

    @Test
    fun onYomTovBeforeShabbosFridaysCandlesHaveTheirDayAndItsEndSaysShabbosOnce() {
        val expected =
            mapOf(
                "21T19:30" to "Wed 7:23\u00A0PM, true",
                "22T12:00" to "Fri 7:25\u00A0PM, false",
                "23T21:00" to "Fri 7:25\u00A0PM, true",
            )
        val ends = rest("2027-04-22T12:00").second.ends
        assertEquals(listOf("Shabbos ends", "8:28\u00A0PM", null), listOf(ends.line.name, ends.line.time, ends.day))
        val candles =
            expected.mapValues { (at) ->
                rest("2027-04-$at").second.run { "${candles.line.time}, $candlesAreOver" }
            }
        assertEquals(expected, candles)
    }

    @Test
    fun theDaysRowsSayWhatItsTilesSay() =
        inEveryLanguage { language, _ ->
            val model = model("2026-12-29T13:00")
            val face = model.faces().day
            val page = textsDrawn(content = named(model) { TodayTab(it, brooklyn, it.now(), Modifier) })
            assertEquals(emptyList(), listOf(face.date, face.dateAndPlace) - page.toSet(), "$page in $language")
            val said = face.rows.flatMap { listOf(it.line.name, it.line.time) }
            assertEquals(emptyList(), said - page.toSet(), "$page in $language")
        }

    @Test
    fun theRowMarkedIsTheNextOfHisListThoughTheBannerPassesItBy() {
        val afternoon = model("2026-12-29T13:00").faces()
        assertEquals("Shkiah", afternoon.next.words)
        val (next, others) = afternoon.day.rows.partition { it.isNext }
        assertEquals(listOf("Plag" to "in 2h 39m"), next.map { it.line.name to it.chip })
        assertTrue(others.all { it.chip == null }, "$others")
        // Where the two agree, so do their words.
        val morning = model("2026-12-29T08:40").faces()
        val marked = morning.day.rows.filter { it.isNext }
        assertEquals(listOf(morning.next.chip), marked.map { it.chip })
    }

    @Test
    fun atNightTheRowsAreOfTheComingDay() {
        val face = model("2026-12-29T21:00").faces().day
        assertEquals("Tuesday night", face.date)
        // Chatzos halaylah is still tonight's.
        assertEquals(face.rows.size - 1, face.rows.count { it.isOfAnotherDay })
        assertFalse(face.rows.any { it.isPassed })
    }

    @Test
    fun aZmanWithNoTimeHasADash() =
        inEveryLanguage { language, _ ->
            val model = model("2026-06-21T12:00", tromso)
            val without = model.glance(tromso).zmanim.count { it.at == null }
            val dash = string(ZmanimRes.string.zman_none)
            assertTrue(without > 0)
            val rows = model.faces(tromso).day.rows
            assertEquals(without, rows.count { it.line.time == dash }, language)
        }

    @Test
    fun beforeHeChoseACityThereIsOnlyWhatToDo() =
        inEveryLanguage { language, _ ->
            assertNull(read { faces(null, null, ChanukahLighting.NIGHTFALL) }, language)
            assertEquals(string(Res.string.widget_no_place), read { noPlaceFace() }.text, language)
        }

    private companion object {
        const val RGB = 0xFFFFFF

        const val OVER = "2026-12-29T09:20"
        const val LAST_DAYS = "2027-04-26T12:00"
    }
}
