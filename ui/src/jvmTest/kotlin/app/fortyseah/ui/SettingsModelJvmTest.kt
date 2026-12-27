package app.fortyseah.ui

import app.fortyseah.design.text.shortDateText
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.MikvahNightAfterRestDay
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.string
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.startingShitos
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.HolidayLevel
import app.fortyseah.ui.model.Offer
import app.fortyseah.ui.model.PastPeriod
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.about_privacy
import app.fortyseah.ui.settings.Source
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.TwilightRule
import app.fortyseah.zmanim.ui.model.Zman
import app.fortyseah.zmanim.ui.model.title
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonPrimitive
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

    private fun model() = AppModel(store, platform, clock)

    private fun modelInBrooklyn() = model().also { it.locations.chooseDefaultPlace(brooklyn) }

    @Test
    fun firstRunSkipsTheLanguageWhereItCannotBeChosen() {
        val model = model()
        assertEquals(SetupStep.WELCOME, model.setup)
        model.nextStep()
        assertEquals(SetupStep.MINHAG, model.setup)
        model.nextStep()
        assertEquals(SetupStep.WHERE, model.setup)
        model.locations.chooseDefaultPlace(brooklyn)
        model.nextStep()
        assertEquals(SetupStep.REMINDERS, model.setup)
        model.nextStep()
        assertNull(model.setup)
        assertNull(model().setup)
    }

    @Test
    fun theFirstRunCannotFinishWithoutACity() {
        val model = model()
        repeat(5) { model.nextStep() }
        assertEquals(SetupStep.WHERE, model.setup)
        model.locations.chooseDefaultPlace(brooklyn)
        model.nextStep()
        assertEquals(SetupStep.REMINDERS, model.setup)
        model.nextStep()
        assertNull(model.setup)
    }

    /** A first run on a phone that offers the language step. */
    private fun modelWithLanguageStep() = AppModel(store, ReminderPhone(canChooseLanguage = true), clock)

    @Test
    fun firstRunStepsAreTheStepsUpToTheOneShowing() {
        val model = modelWithLanguageStep()
        assertEquals(listOf(SetupStep.WELCOME), model.setupSteps)
        model.nextStep()
        assertEquals(listOf(SetupStep.WELCOME, SetupStep.LANGUAGE), model.setupSteps)
    }

    @Test
    fun backFromLanguageReturnsToWelcome() {
        val model = modelWithLanguageStep()
        assertEquals(SetupStep.WELCOME, model.setup)
        model.nextStep()
        assertEquals(SetupStep.LANGUAGE, model.setup)
        assertFalse(pressBack(model))
        assertEquals(SetupStep.WELCOME, model.setup)
        assertTrue(pressBack(model))
    }

    @Test
    fun finishingTheFirstRunOffersPastPeriodsOnToday() {
        val model = model()
        assertNull(model.offer())
        model.pastFirstRun()
        assertEquals(Offer.PAST_PERIODS, model.offer())
        assertEquals(Offer.PAST_PERIODS, model().offer())
    }

    @Test
    fun notNowHidesTheOfferForGood() {
        val model = model().pastFirstRun()
        model.dismiss(Offer.PAST_PERIODS)
        assertNull(model.offer())
        assertNull(model().offer())
    }

    @Test
    fun theOfferNeverReturnsOnceAnEntryWasRecorded() {
        val model = model().pastFirstRun()
        model.press(Action.SIGHTING)
        model.entry.submit()
        model.editConfirming()
        model.deleteEditing()
        assertTrue(store.entries.active().isEmpty())
        assertNull(model.offer())
        assertNull(model().offer())
    }

    @Test
    fun aPhoneSetUpBeforeThisChangeNeverSeesTheOffer() {
        store.settings.put(PhoneValue.SETUP_DONE, JsonPrimitive(true))
        assertNull(model().setup)
        assertNull(model().offer())
    }

    @Test
    fun anExistingHistorySkipsTheFirstRun() {
        store.entries.add(EntryType.SIGHTING, now, brooklyn)
        assertNull(model().setup)
    }

    @Test
    fun cardsOpenAndBackClosesThemInOrder() {
        val model = model().pastFirstRun()
        model.selectTab(Tab.Settings)
        val custom = Card(CardKind.CUSTOM)
        model.open(Card(CardKind.MINHAG))
        model.open(custom)
        model.open(Card(CardKind.ZMAN, CalendarTime.NIGHTFALL.key))
        assertFalse(pressBack(model))
        assertEquals(listOf(Card(CardKind.MINHAG), custom).map(Page::Setting), model.pages.drop(2))
        repeat(2) { pressBack(model) }
        // The cards close first, on Settings; only then does Back go to Today.
        assertEquals(Tab.Settings, model.tab)
        assertFalse(pressBack(model))
        assertTrue(pressBack(model))
        // A rule's source links back to the rule: going there again returns to it rather than stacking cards.
        val rule = Card(CardKind.RULE, "vestos.during-the-onah")
        model.open(rule)
        model.open(Card(CardKind.SOURCE, source = Source.DURING_THE_ONAH))
        model.open(rule)
        assertEquals(listOf(Page.Home(Tab.Today), Page.Setting(rule)), model.pages)
    }

    @Test
    fun rulesChangeOnlyOnCustomAndCustomKeepsItsValues() {
        val model = model()
        assertFalse(model.setRule("separation.mikvah-night-after-rest-day", "next-night"))
        model.choosePreset(PresetId.CUSTOM)
        assertTrue(model.setRule("separation.mikvah-night-after-rest-day", "next-night"))
        assertFalse(model.setRule("separation.mikvah-night-after-rest-day", "maybe"))
        assertEquals(MikvahNightAfterRestDay.NEXT_NIGHT, model.halachic().separation.mikvahNightAfterRestDay)
        model.choosePreset(PresetId.CHASSIDISH)
        assertEquals(MikvahNightAfterRestDay.PREPARE_BEFORE, model.halachic().separation.mikvahNightAfterRestDay)
        model.choosePreset(PresetId.CUSTOM)
        assertEquals(MikvahNightAfterRestDay.NEXT_NIGHT, model.halachic().separation.mikvahNightAfterRestDay)
    }

    @Test
    fun customWithNoRuleEditedStartsFromTheMinhagInUse() {
        val model = model()
        model.choosePreset(PresetId.OVADIA_YOSEF)
        model.choosePreset(PresetId.CUSTOM)
        assertEquals(Presets.custom(PresetId.OVADIA_YOSEF), model.halachic())
        // Opened only to look, Custom keeps nothing: from Chassidish it starts from Chassidish.
        model.choosePreset(PresetId.CHASSIDISH)
        model.choosePreset(PresetId.CUSTOM)
        assertEquals(Presets.custom(PresetId.CHASSIDISH), model.halachic())
    }

    @Test
    fun resetSetsCustomBackToItsBase() {
        val model = model()
        model.choosePreset(PresetId.CUSTOM)
        assertTrue(model.setRule("separation.mikvah-night-after-rest-day", "next-night"))
        model.startCustomFrom(PresetId.CHASSIDISH)
        assertEquals(Presets.custom(PresetId.CHASSIDISH), model.halachic())
    }

    @Test
    fun simpleSettingsRoundTrip() {
        val model = model()
        assertEquals(10, model.autoSaveSeconds())
        model.setAutoSaveSeconds(0)
        assertEquals(0, model.autoSaveSeconds())
        assertNull(model.autoSaveDuration())
    }

    @Test
    fun pastPeriodsNotYetToMikvahStartSeparated() {
        val model = modelInBrooklyn()
        val periods =
            listOf(PastPeriod(LocalDate(2026, 12, 6), Onah.DAY), PastPeriod(LocalDate(2026, 11, 8), Onah.NIGHT))
        assertTrue(model.savePastPeriods(periods, wentToMikvah = false))
        assertEquals(2, model.sightingCount())
        assertEquals(Action.HEFSEK, model.today(now)?.view?.action)
    }

    @Test
    fun pastPeriodsAfterTheMikvahStartPermitted() {
        val model = modelInBrooklyn()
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
        val model = modelInBrooklyn()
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
        val model = modelInBrooklyn().withPastPeriod(LocalDate(2026, 11, 8))
        model.savePastPeriods(
            listOf(PastPeriod(LocalDate(2026, 11, 8), Onah.DAY), PastPeriod(LocalDate(2026, 10, 10), Onah.DAY)),
            wentToMikvah = true,
        )
        assertEquals(listOf(LocalDate(2026, 11, 8), LocalDate(2026, 10, 10)), model.sightings().map { it.date })
    }

    @Test
    fun aSavedPeriodOnThePastPeriodsCardOpensItsEntryAndDeletingItGoesBackThere() {
        val model = model().pastFirstRun().withPastPeriod(LocalDate(2026, 11, 8))
        val sighting = model.sightings().single()
        val card = Card(CardKind.PAST_PERIODS)
        model.open(card)
        val row = composed { keep -> keep(shortDateText(sighting.date)) }
        drawingApp(model) {
            tap(row)
            assertEquals(
                sighting.id,
                model.entry.draft
                    ?.editing
                    ?.id,
            )
            assertEquals(Page.Entry, model.pages.last())
            model.deleteEditing()
            render()
            assertEquals(Page.Setting(card), model.pages.last())
            assertTrue(row !in texts(), "it is gone from the card")
        }
    }

    @Test
    fun aboutLinksToThePrivacyPolicy() {
        val model = model().pastFirstRun()
        model.open(Card(CardKind.ABOUT))
        drawingApp(model) { assertTrue(string(Res.string.about_privacy) in texts()) }
    }

    @Test
    fun calendarIconsCycleOffOverlayMain() {
        val model = model()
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
    fun theCandlesGoFromThePicturesToTheTimesToOff() {
        val model = model()
        val levels =
            List(4) {
                model.holidaysShown().also { model.tapHolidays() }
            }
        assertEquals(
            listOf(HolidayLevel.PICTURES, HolidayLevel.TIMES, HolidayLevel.OFF, HolidayLevel.PICTURES),
            levels,
        )
    }

    @Test
    fun theCalendarShowsTheTimesOrTheOtherDatesNeverBoth() {
        val model = model()
        model.tapCalendar(hebrew = true)
        model.tapHolidays() // from the pictures to the times: the other dates go
        assertEquals(HolidayLevel.TIMES, model.holidaysShown())
        assertFalse(model.flag(Flag.OTHER_DATES))
        model.setFlag(Flag.OTHER_DATES, true) // from Settings, as from the strip: the times go
        assertEquals(HolidayLevel.PICTURES, model.holidaysShown())
        model.setFlag(Flag.OTHER_DATES, false) // and come back with the other dates put away
        assertEquals(HolidayLevel.TIMES, model.holidaysShown())
    }

    @Test
    fun theCalendarStripIsHintedOnce() {
        val model = model()
        assertFalse(model.flag(Flag.CALENDAR_STRIP_HINTED))
        model.setFlag(Flag.CALENDAR_STRIP_HINTED, true)
        assertTrue(model().flag(Flag.CALENDAR_STRIP_HINTED))
    }

    @Test
    fun pastPeriodsNeedAPlace() {
        val model = model()
        assertFalse(model.savePastPeriods(listOf(PastPeriod(LocalDate(2026, 12, 6), Onah.DAY)), false))
    }

    @Test
    fun zmanimForAFridayIncludeCandleLighting() {
        val model = model()
        val friday = model.zmanim(LocalDate(2026, 12, 11), brooklyn, full = false)
        assertEquals(
            listOf(Zman.SUNRISE, Zman.CANDLE_LIGHTING, Zman.SUNSET, Zman.NIGHTFALL).map { it.title },
            friday.rows.map { it.title },
        )
        assertNotNull(friday.rows.first().at)
        // All times adds the luach times that are on, in the order of the clock.
        model.setShitos(LuachZman.DAWN, LuachZman.DAWN.shitos)
        val full = model.zmanim(LocalDate(2026, 12, 11), brooklyn, full = true).rows
        assertEquals(listOf(LuachZman.DAWN.title, LuachZman.DAWN.title), full.take(2).map { it.title })
        assertTrue(full.any { it.title == LuachZman.MIDDAY.title })
    }

    @Test
    fun changingACalendarTimeUnderANamedMinhagMakesItCustomWithOnlyThatTime() {
        val model = model()
        val nightfall = TwilightRule.DegreesBelowHorizon(8.5)
        model.setCalendarTimes(TimeRules(nightfall))
        val settings = model.halachic()
        val custom = Presets.custom(PresetId.CHASSIDISH)
        assertEquals(custom.copy(time = custom.time.copy(nightfall = nightfall)), settings)
        // Custom's rules she never edited keep following the base, so no rule row is stored for them.
        SettingsCodec.rules.forEach { assertNull(store.settings.all()[it.key], it.key) }
        // Under Custom the next change keeps the minhag as it is.
        model.setCalendarTimes(TimeRules(nightfall, 40))
        assertEquals(PresetId.CUSTOM, model.halachic().preset)
        assertEquals(40, model.halachic().time.candleLightingMinutes)
    }

    @Test
    fun choosingANamedMinhagOrResettingCustomBringsBackItsTimes() {
        val model = model()
        model.setCalendarTimes(TimeRules(candleLightingMinutes = 40))
        model.choosePreset(PresetId.CHASSIDISH)
        assertEquals(Presets.of(PresetId.CHASSIDISH), model.halachic())
        assertNull(store.settings.all()[CalendarTime.CANDLE_LIGHTING.key])
        model.setCalendarTimes(TimeRules(candleLightingMinutes = 40))
        model.startCustomFrom(PresetId.CHASSIDISH)
        assertEquals(Presets.custom(PresetId.CHASSIDISH), model.halachic())
    }

    @Test
    fun customKeepsItsRulesButNotItsTimesAfterANamedMinhag() {
        val model = model()
        model.choosePreset(PresetId.CUSTOM)
        assertTrue(model.setRule("separation.mikvah-night-after-rest-day", "next-night"))
        model.setCalendarTimes(TimeRules(candleLightingMinutes = 40))
        model.choosePreset(PresetId.CHASSIDISH)
        model.choosePreset(PresetId.CUSTOM)
        assertEquals(MikvahNightAfterRestDay.NEXT_NIGHT, model.halachic().separation.mikvahNightAfterRestDay)
        assertEquals(Presets.custom().time, model.halachic().time)
    }

    @Test
    fun theLuachListNeverTouchesTheMinhag() {
        val model = model()
        model.setShitos(LuachZman.MIDDAY, emptyList())
        model.setShitos(LuachZman.DAWN, LuachZman.DAWN.shitos)
        assertEquals(Presets.of(PresetId.CHASSIDISH), model.halachic())
        assertEquals(emptyList(), model.shitos().getValue(LuachZman.MIDDAY))
        model.resetShitos()
        assertEquals(startingShitos, model.shitos())
    }
}
