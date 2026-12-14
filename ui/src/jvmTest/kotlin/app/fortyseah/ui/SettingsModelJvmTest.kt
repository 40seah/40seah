package app.fortyseah.ui

import app.fortyseah.engine.place.PlaceLookup
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.MikvahNightAfterRestDay
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.time.Onah
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.TestPlaces.jerusalem
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.PastPeriod
import app.fortyseah.ui.model.Zman
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class SettingsModelJvmTest {
    private val now = Instant.parse("2026-12-09T17:00:00Z")
    private val clock = TestClock(now)
    private val store = freshStore(clock)
    private val platform = NoPlatform

    @Test
    fun firstRunGoesThroughEachStepOnce() {
        val model = AppModel(store, platform, clock)
        // No language step where the language cannot be chosen apart from the phone's.
        assertEquals(SetupStep.PLACES, model.setup)
        assertFalse(model.hasOverlay)
        model.nextStep()
        assertEquals(SetupStep.HOME, model.setup)
        assertTrue(model.hasOverlay)
        model.back()
        assertEquals(SetupStep.PLACES, model.setup)
        model.nextStep()
        model.nextStep()
        assertEquals(SetupStep.PAST_PERIODS, model.setup)
        model.nextStep()
        assertEquals(SetupStep.READY, model.setup)
        model.nextStep()
        assertNull(model.setup)
        assertNull(AppModel(store, platform, clock).setup)
    }

    @Test
    fun firstRunStartsWithTheLanguageOnceThePhoneOffersOne() {
        // The model outlives the screens: it is made with no platform, and the screen brings one.
        val model = AppModel(store, clock = clock)
        assertEquals(SetupStep.PLACES, model.setup)
        val canChoose =
            object : Platform {
                override val canChooseLanguage: Boolean get() = true
            }
        model.platform = canChoose
        assertEquals(SetupStep.LANGUAGE, model.setup)
        assertFalse(model.hasOverlay)
        // Past the first step, a screen that comes and goes leaves setup where it is.
        model.nextStep()
        model.platform = NoPlatform
        model.platform = canChoose
        assertEquals(SetupStep.PLACES, model.setup)
    }

    @Test
    fun anExistingHistorySkipsTheFirstRun() {
        store.entries.add(EntryType.SIGHTING, now, brooklyn)
        assertNull(AppModel(store, platform, clock).setup)
    }

    @Test
    fun cardsOpenAndBackClosesThemInOrder() {
        val model = AppModel(store, platform, clock)
        repeat(4) { model.nextStep() }
        val custom = Card(CardKind.CUSTOM)
        model.open(Card(CardKind.MINHAG))
        model.open(custom)
        model.open(Card(CardKind.RULE, "time.nightfall"))
        assertTrue(model.hasOverlay)
        model.back()
        assertEquals(listOf(Card(CardKind.MINHAG), custom), model.cards)
        model.back()
        model.back()
        assertFalse(model.hasOverlay)
    }

    @Test
    fun rulesChangeOnlyOnCustomAndCustomKeepsItsValues() {
        val model = AppModel(store, platform, clock)
        assertFalse(model.setRule("separation.mikvah-night-after-rest-day", "next-night"))
        model.choosePreset(PresetId.CUSTOM)
        assertTrue(model.setRule("separation.mikvah-night-after-rest-day", "next-night"))
        assertFalse(model.setRule("time.candle-lighting-minutes", "91"))
        assertEquals(MikvahNightAfterRestDay.NEXT_NIGHT, model.halachic().separation.mikvahNightAfterRestDay)
        model.choosePreset(PresetId.CHASSIDISH)
        assertEquals(MikvahNightAfterRestDay.PREPARE_BEFORE, model.halachic().separation.mikvahNightAfterRestDay)
        model.choosePreset(PresetId.CUSTOM)
        assertEquals(MikvahNightAfterRestDay.NEXT_NIGHT, model.halachic().separation.mikvahNightAfterRestDay)
        // Choosing the base already chosen keeps her changes.
        model.startCustomFrom(PresetId.CHASSIDISH)
        assertEquals(MikvahNightAfterRestDay.NEXT_NIGHT, model.halachic().separation.mikvahNightAfterRestDay)
    }

    @Test
    fun resetSetsCustomBackToItsBase() {
        val model = AppModel(store, platform, clock)
        model.choosePreset(PresetId.CUSTOM)
        assertTrue(model.setRule("separation.mikvah-night-after-rest-day", "next-night"))
        model.resetCustom()
        assertEquals(Presets.custom(PresetId.CHASSIDISH), model.halachic())
    }

    @Test
    fun homeLocationIsUsedWithoutTheCurrentPlace() {
        val model = AppModel(store, platform, clock)
        assertNull(model.place())
        model.setHomePlace(jerusalem)
        assertEquals(jerusalem, model.homePlace())
        assertEquals(jerusalem, model.place())
        model.currentPlace = brooklyn
        assertEquals(brooklyn, model.place())
        model.setHomePlace(null)
        assertNull(model.homePlace())
    }

    @Test
    fun simpleSettingsRoundTrip() {
        val model = AppModel(store, platform, clock)
        assertEquals(10, model.autoSaveSeconds())
        model.setAutoSaveSeconds(0)
        assertEquals(0, model.autoSaveSeconds())
        assertNull(model.autoSaveDuration())
        assertEquals(PlaceLookup.OFFLINE, model.placeLookup())
        model.setPlaceLookup(PlaceLookup.PHONE)
        assertEquals(PlaceLookup.PHONE, model.placeLookup())
    }

    @Test
    fun pastPeriodsNotYetToMikvahStartSeparated() {
        val model = AppModel(store, platform, clock).also { it.currentPlace = brooklyn }
        val periods =
            listOf(PastPeriod(LocalDate(2026, 12, 6), Onah.DAY), PastPeriod(LocalDate(2026, 11, 8), Onah.NIGHT))
        assertTrue(model.savePastPeriods(periods, wentToMikvah = false))
        assertEquals(2, model.sightingCount())
        assertEquals(Action.HEFSEK, model.today(now)?.view?.action)
    }

    @Test
    fun pastPeriodsAfterTheMikvahStartPermitted() {
        val model = AppModel(store, platform, clock).also { it.currentPlace = brooklyn }
        val periods =
            listOf(PastPeriod(LocalDate(2026, 11, 20), Onah.DAY), PastPeriod(LocalDate(2026, 10, 22), Onah.DAY))
        assertTrue(model.savePastPeriods(periods, wentToMikvah = true))
        val types = store.entries.active().map { it.type }
        // The earlier period is closed too, since the later one followed it.
        assertEquals(
            listOf(
                EntryType.SIGHTING,
                EntryType.SIGHTING,
                EntryType.HEFSEK,
                EntryType.HEFSEK,
                EntryType.MIKVAH,
                EntryType.MIKVAH,
            ),
            types.sorted(),
        )
        assertEquals(Action.SIGHTING, model.today(now)?.view?.action)
    }

    @Test
    fun pastPeriodsCloseEarlierOnesEvenWhenTheLatestIsOpen() {
        val model = AppModel(store, platform, clock).also { it.currentPlace = brooklyn }
        val periods =
            listOf(PastPeriod(LocalDate(2026, 12, 6), Onah.DAY), PastPeriod(LocalDate(2026, 11, 8), Onah.NIGHT))
        assertTrue(model.savePastPeriods(periods, wentToMikvah = false))
        val mikvah = store.entries.active().single { it.type == EntryType.MIKVAH }
        assertTrue(
            mikvah.at <
                store.entries
                    .active()
                    .filter { it.type == EntryType.SIGHTING }
                    .maxOf { it.at },
        )
        assertEquals(Action.HEFSEK, model.today(now)?.view?.action)
    }

    @Test
    fun pastPeriodsSkipDatesAlreadySaved() {
        val model = AppModel(store, platform, clock).also { it.currentPlace = brooklyn }
        model.savePastPeriods(listOf(PastPeriod(LocalDate(2026, 11, 8), Onah.DAY)), wentToMikvah = true)
        model.savePastPeriods(
            listOf(PastPeriod(LocalDate(2026, 11, 8), Onah.DAY), PastPeriod(LocalDate(2026, 10, 10), Onah.DAY)),
            wentToMikvah = true,
        )
        assertEquals(listOf(LocalDate(2026, 11, 8), LocalDate(2026, 10, 10)), model.sightingDates())
    }

    @Test
    fun calendarIconsCycleOffOverlayMain() {
        val model = AppModel(store, platform, clock)
        assertFalse(model.flag(Flag.HEBREW_CALENDAR))
        model.tapCalendar(hebrew = false) // the main one, with no overlay: stays alone
        assertFalse(model.flag(Flag.OTHER_DATES))
        model.tapCalendar(hebrew = true) // off to overlay
        assertFalse(model.flag(Flag.HEBREW_CALENDAR))
        assertTrue(model.flag(Flag.OTHER_DATES))
        model.tapCalendar(hebrew = true) // overlay to main; Gregorian stays as the overlay
        assertTrue(model.flag(Flag.HEBREW_CALENDAR))
        assertTrue(model.flag(Flag.OTHER_DATES))
        model.tapCalendar(hebrew = true) // the main one again: the overlay goes off
        assertTrue(model.flag(Flag.HEBREW_CALENDAR))
        assertFalse(model.flag(Flag.OTHER_DATES))
    }

    @Test
    fun theCalendarStripIsHintedOnce() {
        val model = AppModel(store, platform, clock)
        assertFalse(model.flag(Flag.CALENDAR_STRIP_HINTED))
        model.setFlag(Flag.CALENDAR_STRIP_HINTED, true)
        assertTrue(AppModel(store, platform, clock).flag(Flag.CALENDAR_STRIP_HINTED))
    }

    @Test
    fun pastPeriodsNeedAPlace() {
        val model = AppModel(store, platform, clock)
        assertFalse(model.savePastPeriods(listOf(PastPeriod(LocalDate(2026, 12, 6), Onah.DAY)), false))
    }

    @Test
    fun zmanimForAFridayIncludeCandleLighting() {
        val model = AppModel(store, platform, clock)
        val friday = model.zmanim(LocalDate(2026, 12, 11), brooklyn, full = false)
        assertEquals(
            listOf(Zman.SUNRISE, Zman.CANDLE_LIGHTING, Zman.SUNSET, Zman.NIGHTFALL),
            friday.rows.map { it.zman },
        )
        assertNotNull(friday.rows.first().at)
    }
}
