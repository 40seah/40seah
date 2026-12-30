package app.fortyseah.luach.ui

import app.fortyseah.design.model.Progress
import app.fortyseah.design.parts.TileSize
import app.fortyseah.luach.ui.model.ZmanChoice
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.at_tzeis
import app.fortyseah.luach.ui.res.chanukah_after_shabbos
import app.fortyseah.luach.ui.res.chanukah_before_shabbos
import app.fortyseah.luach.ui.res.chanukah_candles
import app.fortyseah.luach.ui.res.chanukah_sunset
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.helsinki
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.TestPlaces.london
import app.fortyseah.testing.TestPlaces.tiberias
import app.fortyseah.testing.TestPlaces.tromso
import app.fortyseah.testing.TestPlaces.tzfat
import app.fortyseah.zmanim.Alert
import app.fortyseah.zmanim.AlertOf
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.ChanukahLighting
import app.fortyseah.zmanim.Limud
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.PlacedTile
import app.fortyseah.zmanim.StartingToday
import app.fortyseah.zmanim.TZEIS_SHITOS
import app.fortyseah.zmanim.TwilightRule
import app.fortyseah.zmanim.Widget
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanFact
import app.fortyseah.zmanim.ZmanimPreset
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.eveningBefore
import app.fortyseah.zmanim.library
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.ui.model.How
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.place.LocationSource
import app.fortyseah.zmanim.ui.zmanimCardTitle
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class LuachModelTest {
    private val app = TestApp()

    /** A key that changes loses what he chose: add new ones here, and never change one. */
    @Test
    fun theReleasedKeysStayAsTheyAre() =
        assertEquals(
            listOf("setup-done", "whats-new-seen", "saved-places", "calendar-strip-hinted", "zmanim-strip-hinted") +
                listOf("today-strip-hinted", "zmanim-preset", "chanukah-lighting", "today-tiles") +
                listOf("today-tiles-pinned", "today-tile-size", "today-tile-shows", "today-tiles-fade") +
                listOf("today-tiles-lift", "today-tiles-rearrange", "today-may-lead", "today-seen-cards") +
                listOf("alerts", "alerts-asked", "alerts-never-sleeping") +
                listOf("netz-by-height", "place-of-height", "height") +
                listOf("compass-line", "compass-large", "tour-waits"),
            LuachSetting.entries.map { it.key },
        )

    @Test
    fun whateverMovesHisAlertsHasThePhoneSetThemAgain() {
        var times = 0
        val model = app.open(onSaved = { times++ })
        val alert = Alert("synthetic", AlertOf.OfZman(LuachZman.LATEST_SHEMA), 20)

        fun sets(change: LuachModel.() -> Unit) {
            val before = times
            model.change()
            assertTrue(times > before)
        }
        sets { pickPlace(brooklyn) }
        sets { setAlert(alert) }
        sets { goBy("mga-72-minutes", LuachZman.LATEST_SHEMA) }
        sets { alerts.remove(alert) }
    }

    /** The values stored under them, of which the same holds. */
    @Test
    fun theReleasedPresetsAndChoicesKeepTheirKeys() {
        assertEquals(listOf("gra", "baal-hatanya", "ateret-torah"), ZmanimPreset.ALL.map { it.authority.key })
        assertEquals(listOf("nightfall", "20-minutes", "sunset"), ChanukahLighting.entries.map { it.key })
        assertEquals(listOf("large", "small", "list"), TileSize.entries.map { it.key })
        assertEquals(listOf("word", "full-name", "icon"), TileShows.entries.map { it.key })
        assertEquals(
            listOf("daf-yomi-bavli", "daf-yomi-yerushalmi", "amud-yomi", "mishna-yomis", "rambam-1", "rambam-3"),
            Limud.entries.map { it.key },
        )
    }

    @Test
    fun wherePhonesHaveNoLanguageOfTheirOwnForAnAppItIsNotAsked() {
        val questions = SetupStep.entries.filter { it <= SetupStep.PRESET }
        assertEquals(listOf(1, 2, 2, 3).map { Progress(it, 3) }, questions.map(app.open()::progress))
        app.phone.canChooseLanguage = false
        val model = app.open()
        assertEquals(listOf(SetupStep.PLACE), model.steps.pages.toList())
        assertEquals(
            listOf(1, 1, 2).map { Progress(it, 2) },
            (questions - SetupStep.LANGUAGE).map(model::progress),
        )
        assertNull(model.stepBack(SetupStep.PLACE))
        model.endQuestions()
        assertEquals(Progress(2, 2), model.progress(SetupStep.PRESET), "the last page is still sliding away")
    }

    @Test
    fun aNewPhoneHasNothingNewAndAnUpdatedOneIsToldOnce() {
        val model = app.openAt()
        assertNull(model.whatsNew())
        app.phone.appVersion = "0.1.2"
        val updated = app.open()
        assertNotNull(updated.whatsNew())
        updated.sawWhatsNew()
        assertNull(app.open().whatsNew())
    }

    @Test
    fun theCitiesHePickedAreKeptToSwitchBetween() {
        val model = app.openAt(brooklyn)
        model.pickPlace(london)
        model.pickPlace(brooklyn)
        assertEquals(listOf(brooklyn, london), app.open().savedPlaces())
        assertEquals(brooklyn, model.locations.place)

        model.removePlace(london)
        assertEquals(listOf(brooklyn), app.open().savedPlaces())
    }

    /** Shkiah today and its alert's next ring, by the place he goes by now. */
    private fun LuachModel.shkiah(): Pair<Instant?, Instant> {
        val place = checkNotNull(locations.place)
        val row = zmanim(place.dateOf(now()), place).rows.single { it.title == Zman.SUNSET.title }
        return row.at to nextRings(Alert("synthetic", AlertOf.OfZman(Zman.SUNSET), 0), 1).single().at
    }

    @Test
    fun byHeightShkiahAndItsAlertAreLaterUntilHeGoesToTheNextPlace() =
        runBlocking {
            val model = app.openAt(tzfat)
            val level = model.shkiah()
            model.shitos.byHeight = true
            assertEquals(level, model.shkiah(), "before the height is known")
            model.learnHeight(tzfat)
            val high = model.shkiah()
            assertTrue(checkNotNull(high.first) > checkNotNull(level.first) && high.second > level.second, "$high")
            assertEquals(high, app.open().shkiah(), "the height is kept")

            model.pickPlace(jerusalem)
            assertNull(model.shitos.clock.heightOf(jerusalem), "another town's height is not this one's")
            model.learnHeight(jerusalem)
            assertNotNull(model.shitos.clock.heightOf(jerusalem))
            model.shitos.pick(ZmanimPreset.ALL.last())
            assertTrue(model.shitos.byHeight, "a preset is of shitos, and leaves the height")
        }

    @Test
    fun byHeightTheWidgetsHaveTheNetzAndShkiahOfTodaysTiles() {
        val model = app.openAt(jerusalem)

        fun glance() = model.atAGlance(model.now(), jerusalem)

        fun List<ZmanFact>.netzAndShkiah() = filter { it.zman == Zman.SUNRISE || it.zman == Zman.SUNSET }
        val level = glance()
        model.goByHeightOf(jerusalem)
        val high = glance()
        val tiles = model.today(model.now(), jerusalem, seen = emptySet()).tiles.mapNotNull { it.zman }
        val (netz, shkiah) = high.zmanim.netzAndShkiah().also { assertEquals(tiles.netzAndShkiah(), it) }
        val (levelNetz, levelShkiah) = level.zmanim.netzAndShkiah()
        assertTrue(checkNotNull(netz.at) < checkNotNull(levelNetz.at), "$netz")
        assertTrue(checkNotNull(shkiah.at) > checkNotNull(levelShkiah.at), "$shkiah")
        // Candle lighting and the end of Shabbos stay at sea level.
        assertEquals(level.rest, high.rest)
    }

    @Test
    fun outsideEretzYisroelAndBelowTheSeaNoHeightIsOffered() =
        runBlocking {
            for (place in listOf(brooklyn, tiberias)) {
                val model = app.openAt(place)
                model.learnHeight(place)
                assertNull(model.shitos.clock(byHeight = true).heightOf(place), "$place")
            }
        }

    @Test
    fun aCityHePickedStaysWhenThePhoneFindsHimElsewhere() {
        val model = app.openAt(jerusalem)
        app.phone.locationAllowed = true
        model.locations.foundPlace(brooklyn)
        assertEquals(jerusalem, model.locations.place)

        model.followPhone(brooklyn)
        assertEquals(LocationSource.PHONE, model.locations.location?.source)
        assertEquals(listOf(jerusalem), model.savedPlaces(), "where the phone is needs no saving")
        model.locations.foundPlace(london)
        assertEquals(london, model.locations.place)
    }

    @Test
    fun aDaysCardAndItsSquareAgreeOnShabbosInTheFarNorth() {
        for (place in listOf(helsinki, tromso)) {
            val model = app.openAt(place)
            val days = LocalDate(2027, 6, 1)..LocalDate(2027, 6, 30)
            val month = model.month(days, days.start, place)
            val titles = setOf(Zman.CANDLE_LIGHTING.title, Zman.HAVDALAH.title)
            for (square in month.weeks.flatten()) {
                val times = model.zmanim(square.date, place).rows.filter { it.title in titles }
                val onCard = times.mapNotNull { row -> row.at?.toLocalDateTime(place.timeZone)?.time }
                assertEquals(listOfNotNull(square.restTime?.at), onCard, "$place ${square.date}")
            }
        }
    }

    @Test
    fun theDayStartsWithTheGrasTimes() {
        val rows = app.openAt().let { it.zmanim(LocalDate(2026, 12, 28), brooklyn).rows }
        // Every one that starts on, but for those of Erev Pesach, Shabbos and the moon.
        val shown =
            listOf(LuachZman.DAWN.title, Zman.SUNRISE.title, LuachZman.LATEST_SHEMA.title) +
                listOf(LuachZman.LATEST_SHACHARIS.title, LuachZman.MIDDAY.title, LuachZman.MINCHA_GEDOLAH.title) +
                listOf(LuachZman.MINCHA_KETANAH.title, LuachZman.PLAG_HAMINCHA.title, Zman.SUNSET.title) +
                listOf(Zman.NIGHTFALL.title, LuachZman.MIDNIGHT.title)
        assertEquals(shown, rows.map { it.title })
    }

    private val tzeis = CalendarTime.NIGHTFALL.key
    private val alos = ZmanimTable.key(LuachZman.DAWN)
    private val tanya = ZmanimPreset.BAAL_HATANYA

    /** What [zman] is by on the Zmanim tab on a plain Monday. */
    private fun LuachModel.howOf(zman: StringResource): How? =
        zmanim(LocalDate(2026, 12, 28), brooklyn).rows.singleOrNull { it.title == zman }?.how

    private fun tzeisBy(key: String) = How.AfterSunset(TwilightRule.ByShita(checkNotNull(TZEIS_SHITOS.of(key))))

    @Test
    fun aPresetSetsEveryZmanUntilHeChangesOne() {
        app.openAt().shitos.pick(tanya)
        val model = app.open()
        assertEquals(tanya, model.shitos.preset)
        assertEquals(emptyList(), model.shitos.changed())
        assertEquals(tzeisBy("6-degrees"), model.howOf(Zman.NIGHTFALL.title))
        assertEquals(How.ByShita(tanya.shitos.getValue(LuachZman.DAWN)), model.howOf(LuachZman.DAWN.title))

        model.goBy("72-minutes")
        model.goBy("90-minutes", LuachZman.DAWN)
        val again = app.open()
        assertEquals(tanya, again.shitos.preset, "a preset he changed keeps its name")
        assertEquals(listOf(alos, tzeis), again.shitos.changed())
        assertEquals(tzeisBy("72-minutes"), again.howOf(Zman.NIGHTFALL.title))

        again.goBy("16.9-degrees", LuachZman.DAWN)
        assertEquals(listOf(tzeis), again.shitos.changed(), "what the preset has is no change")
        again.shitos.pick(tanya)
        assertEquals(emptyList(), app.open().shitos.changed())
        assertEquals(tanya, app.open().shitos.preset)
    }

    @Test
    fun anotherPresetTakesThePlaceOfWhatHeChanged() {
        val model = app.openAt()
        val before =
            model.shitos.settings
                .all()
                .keys
        model.goBy("72-minutes")
        model.shitos.saveRules(model.shitos.rules.copy(candleLightingMinutes = 40))
        assertEquals(listOf(tzeis, CalendarTime.CANDLE_LIGHTING.key), model.shitos.changed())
        model.shitos.pick(tanya)
        assertEquals(emptyList(), model.shitos.changed())
        assertEquals(tanya.rules, model.shitos.rules)
        assertEquals(
            before + LuachSetting.PRESET.key,
            model.shitos.settings
                .all()
                .keys,
            "only the preset is stored",
        )
    }

    @Test
    fun onlyAZmanThePresetStartsWithoutCanBeOff() {
        val model = app.openAt()
        val misheyakir = ZmanimTable.key(LuachZman.MISHEYAKIR)
        val off =
            (ZmanChoice.DAILY + ZmanChoice.OCCASIONAL - CalendarTime.CANDLE_LIGHTING.key).filter {
                model.shitos.choice(it).canBeOff
            }
        assertEquals(listOf(misheyakir, ZmanimTable.key(LuachZman.RABBEINU_TAM_BEIN_HASHMASHOS)), off)
        assertNull(model.howOf(LuachZman.MISHEYAKIR.title))
        model.goBy("11-degrees", LuachZman.MISHEYAKIR)
        assertNotNull(model.howOf(LuachZman.MISHEYAKIR.title))
        model.goBy(null, LuachZman.MISHEYAKIR)
        assertEquals(emptyList(), model.shitos.changed())
    }

    @Test
    fun theCommonShitosAreTheUsualOnesAndThePresets() {
        val dawn = app.openAt().shitos.choice(alos)
        val common = listOf("16.1-degrees", "72-minutes", "90-minutes", "72-seasonal-minutes", "16.9-degrees")
        assertEquals(common, dawn.common.map { it.key })
        assertEquals(
            LuachZman.DAWN.library.all
                .toSet(),
            (dawn.common + dawn.others).toSet(),
        )
        assertEquals(15, dawn.common.size + dawn.others.size)
    }

    /**
     * Erev Pesach has the most of them, and the others are a short night, one that does not get dark and none at all. A
     * time that is not by its shita, midnight for tzeis, is the list's alone.
     */
    @Test
    fun theSettingsHaveTheTimesOfTheDaysList() {
        val june = LocalDate(2027, 6, 21)
        for ((date, place) in listOf(
            LocalDate(2027, 4, 21) to brooklyn,
            june to london,
            june to helsinki,
            june to tromso,
        )) {
            val model = app.openAt(place)
            for (preset in ZmanimPreset.ALL) {
                model.shitos.pick(preset)
                val listed =
                    model.zmanim(date, place).rows.associate { row ->
                        row.title to
                            row.at.takeIf { row.how != null }
                    }
                for (key in ZmanChoice.DAILY + ZmanChoice.OCCASIONAL - CalendarTime.CANDLE_LIGHTING.key) {
                    val shown = model.shitos.timeOf(key, date, place)
                    assertEquals(listed[zmanimCardTitle(key)], shown, "$date ${preset.authority} $key")
                }
            }
        }
    }

    @Test
    fun chanukahHasItsRowAlsoWhereTheSunGivesNoTime() {
        val model = app.openAt(tromso).apply { shitos.chanukah = ChanukahLighting.SUNSET }
        val row = model.zmanim(LocalDate(2026, 12, 6), tromso).rows.single { it.title == Res.string.chanukah_candles }
        assertNull(row.at)
    }

    @Test
    fun chanukahCandlesAreOnTheDayOfEachEvening() {
        val model = app.openAt()

        fun lit(date: LocalDate) =
            model.zmanim(date, brooklyn).rows.withIndex().filter {
                it.value.title ==
                    Res.string.chanukah_candles
            }
        val friday = LocalDate(2026, 12, 4)
        assertEquals(emptyList(), lit(friday.eveningBefore()))
        // The first night is a Friday's: before the Shabbos candles, which are lit in the same minute.
        val first = lit(friday).single()
        assertEquals(How.InWords(Res.string.chanukah_before_shabbos), first.value.how)
        val next = model.zmanim(friday, brooklyn).rows[first.index + 1]
        assertEquals(Zman.CANDLE_LIGHTING.title to first.value.at, next.title to next.at)
        assertEquals(How.InWords(Res.string.chanukah_after_shabbos), lit(friday.plusDays(1)).single().value.how)

        val sunday = friday.plusDays(2)
        assertEquals(How.InWords(Res.string.at_tzeis), lit(sunday).single().value.how)
        model.shitos.chanukah = ChanukahLighting.SUNSET
        val rows = app.open().zmanim(sunday, brooklyn).rows
        assertEquals(
            How.InWords(Res.string.chanukah_sunset),
            rows.single { it.title == Res.string.chanukah_candles }.how,
        )
        assertEquals(emptyList(), lit(LocalDate(2026, 12, 12)))
    }

    @Test
    fun hisTilesAndTheirLookAreAsHeLeftThemOnceTheAppIsOpenedAgain() {
        val his = listOf(PlacedTile(Widget.PARSHA, isPinned = true), PlacedTile(Zman.SUNSET))
        with(app.openAt().todays) {
            assertEquals(StartingToday.TILES, tiles)
            put(his)
            size = TileSize.SMALL
            shows = TileShows.ICON
            fades = false
            lifts = false
            rearranges = false
            letLead(Zman.SUNSET, may = false)
        }
        with(app.open().todays) {
            assertEquals(his, tiles)
            assertEquals(TileSize.SMALL to TileShows.ICON, size to shows)
            assertEquals(listOf(false, false, false), listOf(fades, lifts, rearranges))
            assertEquals(StartingToday.MAY_LEAD - Zman.SUNSET, mayLead)
        }
    }

    @Test
    fun closingACardTwiceStaysOnItsTab() {
        val model = app.openAt()
        model.selectTab(LuachTab.SETTINGS)
        model.pages.push(LuachPage.Card.PLACE)
        repeat(2) { model.pages.closeOnTop(LuachPage.Card.PLACE) }
        assertEquals(LuachPage.Home(LuachTab.SETTINGS), model.pages.pages.last())
    }
}
