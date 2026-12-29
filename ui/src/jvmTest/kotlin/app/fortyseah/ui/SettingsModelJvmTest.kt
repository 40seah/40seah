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
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.shell.res.about_privacy
import app.fortyseah.shell.res.settings_replace
import app.fortyseah.testing.History
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.startingShitos
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.Offer
import app.fortyseah.ui.model.PastPeriod
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.kavua_cancels_beinonis
import app.fortyseah.ui.res.kavua_cancels_beinonis_from_day_30
import app.fortyseah.ui.res.kavua_explain
import app.fortyseah.ui.res.kavua_explain_ask_rav
import app.fortyseah.ui.res.minhag_times_title
import app.fortyseah.ui.res.rav_none
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.Source
import app.fortyseah.ui.settings.presetTitle
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.TwilightRule
import app.fortyseah.zmanim.Zman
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
import app.fortyseah.shell.res.Res as ShellRes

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
        assertEquals(SetupStep.WELCOME, model.setup.current)
        model.nextStep()
        assertEquals(SetupStep.MINHAG, model.setup.current)
        model.nextStep()
        assertEquals(SetupStep.WHERE, model.setup.current)
        model.locations.chooseDefaultPlace(brooklyn)
        model.nextStep()
        assertEquals(SetupStep.REMINDERS, model.setup.current)
        model.nextStep()
        assertNull(model.setup.current)
        assertNull(model().setup.current)
    }

    @Test
    fun theFirstRunCannotFinishWithoutACity() {
        val model = model()
        repeat(5) { model.nextStep() }
        assertEquals(SetupStep.WHERE, model.setup.current)
        model.locations.chooseDefaultPlace(brooklyn)
        model.nextStep()
        assertEquals(SetupStep.REMINDERS, model.setup.current)
        model.nextStep()
        assertNull(model.setup.current)
    }

    /** A first run on a phone that offers the language step. */
    private fun modelWithLanguageStep() = AppModel(store, ReminderPhone(canChooseLanguage = true), clock)

    @Test
    fun firstRunStepsAreTheStepsUpToTheOneShowing() {
        val model = modelWithLanguageStep()
        assertEquals(listOf(SetupStep.WELCOME), model.setup.stack)
        model.nextStep()
        assertEquals(listOf(SetupStep.WELCOME, SetupStep.LANGUAGE), model.setup.stack)
    }

    @Test
    fun backFromLanguageReturnsToWelcome() {
        val model = modelWithLanguageStep()
        assertEquals(SetupStep.WELCOME, model.setup.current)
        model.nextStep()
        assertEquals(SetupStep.LANGUAGE, model.setup.current)
        assertFalse(pressBack(model))
        assertEquals(SetupStep.WELCOME, model.setup.current)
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
        model.entry.press(Action.SIGHTING)
        model.entry.submit()
        model.entry.editConfirming()
        model.entry.deleteEditing()
        assertTrue(store.entries.active().isEmpty())
        assertNull(model.offer())
        assertNull(model().offer())
    }

    @Test
    fun aPhoneSetUpBeforeThisChangeNeverSeesTheOffer() {
        store.settings.put(PhoneValue.SETUP_DONE, JsonPrimitive(true))
        assertNull(model().setup.current)
        assertNull(model().offer())
    }

    @Test
    fun anExistingHistorySkipsTheFirstRun() {
        store.entries.add(EntryType.SIGHTING, now, brooklyn)
        assertNull(model().setup.current)
    }

    @Test
    fun cardsOpenAndBackClosesThemInOrder() {
        val model = model().pastFirstRun()
        model.pages.selectTab(Tab.Settings)
        model.pages.open(CardKind.MINHAG)
        model.pages.open(CardKind.CUSTOM)
        model.pages.open(Card.Zman(CalendarTime.NIGHTFALL.key))
        assertFalse(pressBack(model))
        assertEquals(listOf(CardKind.MINHAG, CardKind.CUSTOM).map(Page::Setting), model.pages.stack.drop(2))
        repeat(2) { pressBack(model) }
        // The cards close first, on Settings; only then does Back go to Today.
        assertEquals(Tab.Settings, model.pages.tab)
        assertFalse(pressBack(model))
        assertTrue(pressBack(model))
        // A rule's source links back to the rule: going there again returns to it rather than stacking cards.
        val rule = Card.Rule("vestos.during-the-onah")
        model.pages.open(rule)
        model.pages.open(Card.Ruling(Source.DURING_THE_ONAH))
        model.pages.open(rule)
        assertEquals(listOf(Page.Home(Tab.Today), Page.Setting(rule)), model.pages.stack)
    }

    @Test
    fun rulesChangeOnlyOnCustomAndCustomKeepsItsValues() {
        val model = model()
        assertFalse(model.settings.setRule("separation.mikvah-night-after-rest-day", "next-night"))
        model.settings.choosePreset(PresetId.CUSTOM)
        assertTrue(model.settings.setRule("separation.mikvah-night-after-rest-day", "next-night"))
        assertFalse(model.settings.setRule("separation.mikvah-night-after-rest-day", "maybe"))
        assertEquals(
            MikvahNightAfterRestDay.NEXT_NIGHT,
            model.settings
                .halachic()
                .separation.mikvahNightAfterRestDay,
        )
        model.settings.choosePreset(PresetId.CHASSIDISH)
        assertEquals(
            MikvahNightAfterRestDay.PREPARE_BEFORE,
            model.settings
                .halachic()
                .separation.mikvahNightAfterRestDay,
        )
        model.settings.choosePreset(PresetId.CUSTOM)
        assertEquals(
            MikvahNightAfterRestDay.NEXT_NIGHT,
            model.settings
                .halachic()
                .separation.mikvahNightAfterRestDay,
        )
    }

    @Test
    fun customWithNoRuleEditedStartsFromTheMinhagInUse() {
        val model = model()
        model.settings.choosePreset(PresetId.OVADIA_YOSEF)
        model.settings.choosePreset(PresetId.CUSTOM)
        assertEquals(Presets.custom(PresetId.OVADIA_YOSEF), model.settings.halachic())
        // Opened only to look, Custom keeps nothing: from Chassidish it starts from Chassidish.
        model.settings.choosePreset(PresetId.CHASSIDISH)
        model.settings.choosePreset(PresetId.CUSTOM)
        assertEquals(Presets.custom(PresetId.CHASSIDISH), model.settings.halachic())
    }

    @Test
    fun resetSetsCustomBackToItsBase() {
        val model = model()
        model.settings.choosePreset(PresetId.CUSTOM)
        assertTrue(model.settings.setRule("separation.mikvah-night-after-rest-day", "next-night"))
        model.settings.startCustomFrom(PresetId.CHASSIDISH)
        assertEquals(Presets.custom(PresetId.CHASSIDISH), model.settings.halachic())
    }

    @Test
    fun simpleSettingsRoundTrip() {
        val model = model()
        assertEquals(10, model.settings.autoSaveSeconds())
        model.settings.setAutoSaveSeconds(0)
        assertEquals(0, model.settings.autoSaveSeconds())
        assertNull(model.settings.autoSaveDuration())
    }

    @Test
    fun pastPeriodsNotYetToMikvahStartSeparated() {
        val model = modelInBrooklyn()
        val periods =
            listOf(PastPeriod(LocalDate(2026, 12, 6), Onah.DAY), PastPeriod(LocalDate(2026, 11, 8), Onah.NIGHT))
        assertTrue(model.records.savePastPeriods(periods, wentToMikvah = false))
        assertEquals(2, model.records.sightingCount())
        assertEquals(
            Action.HEFSEK,
            model.calendar
                .today(now)
                ?.view
                ?.action,
        )
    }

    @Test
    fun pastPeriodsAfterTheMikvahStartPermitted() {
        val model = modelInBrooklyn()
        val periods =
            listOf(PastPeriod(LocalDate(2026, 11, 20), Onah.DAY), PastPeriod(LocalDate(2026, 10, 22), Onah.DAY))
        assertTrue(model.records.savePastPeriods(periods, wentToMikvah = true))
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
        assertEquals(
            Action.SIGHTING,
            model.calendar
                .today(now)
                ?.view
                ?.action,
        )
    }

    @Test
    fun pastPeriodsCloseEarlierOnesEvenWhenTheLatestIsOpen() {
        val model = modelInBrooklyn()
        val periods =
            listOf(PastPeriod(LocalDate(2026, 12, 6), Onah.DAY), PastPeriod(LocalDate(2026, 11, 8), Onah.NIGHT))
        assertTrue(model.records.savePastPeriods(periods, wentToMikvah = false))
        val mikvah = store.entries.active().single { it.type == EntryType.MIKVAH }
        assertTrue(
            mikvah.at <
                store.entries
                    .active()
                    .filter { it.type == EntryType.SIGHTING }
                    .maxOf { it.at },
        )
        assertEquals(
            Action.HEFSEK,
            model.calendar
                .today(now)
                ?.view
                ?.action,
        )
    }

    @Test
    fun pastPeriodsSkipDatesAlreadySaved() {
        val model = modelInBrooklyn().withPastPeriod(LocalDate(2026, 11, 8))
        model.records.savePastPeriods(
            listOf(PastPeriod(LocalDate(2026, 11, 8), Onah.DAY), PastPeriod(LocalDate(2026, 10, 10), Onah.DAY)),
            wentToMikvah = true,
        )
        assertEquals(listOf(LocalDate(2026, 11, 8), LocalDate(2026, 10, 10)), model.records.sightings().map { it.date })
    }

    @Test
    fun aSavedPeriodOnThePastPeriodsCardOpensItsEntryAndDeletingItGoesBackThere() {
        val model = model().pastFirstRun().withPastPeriod(LocalDate(2026, 11, 8))
        val sighting = model.records.sightings().single()
        model.pages.open(CardKind.PAST_PERIODS)
        val row = composed { keep -> keep(shortDateText(sighting.date)) }
        drawingApp(model) {
            tap(row)
            assertEquals(
                sighting.id,
                model.entry.draft
                    ?.editing
                    ?.id,
            )
            assertEquals(Page.Entry, model.pages.stack.last())
            model.entry.deleteEditing()
            render()
            assertEquals(Page.Setting(CardKind.PAST_PERIODS), model.pages.stack.last())
            assertTrue(row !in texts(), "it is gone from the card")
        }
    }

    @Test
    fun aboutLinksToThePrivacyPolicy() {
        val model = model().pastFirstRun()
        model.pages.open(CardKind.ABOUT)
        drawingApp(model) { assertTrue(string(ShellRes.string.about_privacy) in texts()) }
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
        assertFalse(model.records.savePastPeriods(listOf(PastPeriod(LocalDate(2026, 12, 6), Onah.DAY)), false))
    }

    @Test
    fun zmanimForAFridayIncludeCandleLighting() {
        val model = model()
        val friday = model.calendar.zmanim(LocalDate(2026, 12, 11), brooklyn, full = false)
        assertEquals(
            listOf(Zman.SUNRISE, Zman.CANDLE_LIGHTING, Zman.SUNSET, Zman.NIGHTFALL).map { it.title },
            friday.rows.map { it.title },
        )
        assertNotNull(friday.rows.first().at)
        // All times adds the luach times that are on, in the order of the clock.
        model.settings.setShitos(LuachZman.DAWN, LuachZman.DAWN.shitos)
        val full = model.calendar.zmanim(LocalDate(2026, 12, 11), brooklyn, full = true).rows
        assertEquals(listOf(LuachZman.DAWN.title, LuachZman.DAWN.title), full.take(2).map { it.title })
        assertTrue(full.any { it.title == LuachZman.MIDDAY.title })
    }

    @Test
    fun changingACalendarTimeUnderANamedMinhagMakesItCustomWithOnlyThatTime() {
        val model = model()
        val nightfall = TwilightRule.DegreesBelowHorizon(8.5)
        model.settings.setCalendarTimes(TimeRules(nightfall))
        val settings = model.settings.halachic()
        val custom = Presets.custom(PresetId.NEW_PHONE)
        assertEquals(custom.copy(time = custom.time.copy(nightfall = nightfall)), settings)
        // Custom's rules she never edited keep following the base, so no rule row is stored for them.
        SettingsCodec.rules.forEach { assertNull(store.settings.all()[it.key], it.key) }
        // Under Custom the next change keeps the minhag as it is.
        model.settings.setCalendarTimes(TimeRules(nightfall, 40))
        assertEquals(PresetId.CUSTOM, model.settings.halachic().preset)
        assertEquals(
            40,
            model.settings
                .halachic()
                .time.candleLightingMinutes,
        )
    }

    @Test
    fun choosingANamedMinhagOrResettingCustomBringsBackItsTimes() {
        val model = model()
        model.settings.setCalendarTimes(TimeRules(candleLightingMinutes = 40))
        model.settings.choosePreset(PresetId.CHASSIDISH)
        assertEquals(Presets.of(PresetId.CHASSIDISH), model.settings.halachic())
        assertNull(store.settings.all()[CalendarTime.CANDLE_LIGHTING.key])
        model.settings.setCalendarTimes(TimeRules(candleLightingMinutes = 40))
        model.settings.startCustomFrom(PresetId.CHASSIDISH)
        assertEquals(Presets.custom(PresetId.CHASSIDISH), model.settings.halachic())
    }

    @Test
    fun customKeepsItsRulesButNotItsTimesAfterANamedMinhag() {
        val model = model()
        model.settings.choosePreset(PresetId.CUSTOM)
        assertTrue(model.settings.setRule("separation.mikvah-night-after-rest-day", "next-night"))
        model.settings.setCalendarTimes(TimeRules(candleLightingMinutes = 40))
        model.settings.choosePreset(PresetId.CHASSIDISH)
        model.settings.choosePreset(PresetId.CUSTOM)
        assertEquals(
            MikvahNightAfterRestDay.NEXT_NIGHT,
            model.settings
                .halachic()
                .separation.mikvahNightAfterRestDay,
        )
        assertEquals(Presets.custom().time, model.settings.halachic().time)
    }

    @Test
    fun customTakesItsBasesTimesNotThoseOfTheMinhagLastInUse() {
        val model = model()
        model.settings.choosePreset(PresetId.CUSTOM)
        assertTrue(model.settings.setRule("separation.mikvah-night-after-rest-day", "next-night"))
        model.settings.choosePreset(PresetId.CHABAD)
        model.settings.choosePreset(PresetId.CUSTOM)
        // Her Custom is based on General Ashkenazi, so it never takes on Chabad's nightfall unasked.
        assertEquals(PresetId.NEW_PHONE, model.settings.halachic().base)
        assertEquals(Presets.of(PresetId.NEW_PHONE).time, model.settings.halachic().time)
        // Tapped again, Custom keeps a time she set in it.
        model.settings.setCalendarTimes(
            model.settings
                .halachic()
                .time
                .copy(candleLightingMinutes = 40),
        )
        val hers = model.settings.halachic()
        model.settings.choosePreset(PresetId.CUSTOM)
        assertEquals(hers, model.settings.halachic())
    }

    @Test
    fun aMinhagAsksOnlyBeforeItReplacesTimesOfHerOwn() {
        val model = modelInBrooklyn().pastFirstRun()
        model.settings.setCalendarTimes(TimeRules(candleLightingMinutes = 40))
        val hers = model.settings.halachic()
        model.pages.open(CardKind.MINHAG)
        val chassidish = string(presetTitle(PresetId.CHASSIDISH))
        drawingApp(model) {
            render()
            tap(chassidish)
            assertTrue(string(Res.string.minhag_times_title) in texts())
            assertEquals(hers, model.settings.halachic())
            tap(string(ShellRes.string.settings_replace))
            assertFalse(string(Res.string.minhag_times_title) in texts())
            // From a minhag's own times to another's there is nothing of hers to ask about.
            tap(string(presetTitle(PresetId.CHABAD)))
            assertFalse(string(Res.string.minhag_times_title) in texts())
            assertEquals(Presets.of(PresetId.CHABAD), model.settings.halachic())
            // Nor from a Custom whose times she left as its base has them.
            model.settings.choosePreset(PresetId.CUSTOM)
            assertTrue(model.settings.halachic().isEditable)
            render()
            tap(chassidish)
            assertFalse(string(Res.string.minhag_times_title) in texts())
        }
        assertEquals(Presets.of(PresetId.CHASSIDISH), model.settings.halachic())
    }

    @Test
    fun theLuachListNeverTouchesTheMinhag() {
        val model = model()
        model.settings.setShitos(LuachZman.MIDDAY, emptyList())
        model.settings.setShitos(LuachZman.DAWN, LuachZman.DAWN.shitos)
        assertEquals(Presets.of(PresetId.NEW_PHONE), model.settings.halachic())
        assertEquals(emptyList(), model.settings.shitos().getValue(LuachZman.MIDDAY))
        model.settings.resetShitos()
        assertEquals(startingShitos, model.settings.shitos())
    }

    @Test
    fun theVestKavuaPageSendsHerToHerRavOnlyWhereHerMinhagDoes() {
        // Kitzur Dinei Taharah 8:16: a pattern that moves by steps is asked of a rav.
        val texts = listOf(Res.string.kavua_explain, Res.string.kavua_explain_ask_rav).map(::string)
        val model = sampleModel(Instant.parse("2026-12-14T17:00:00Z"))
        PresetId.bases.forEach { preset ->
            model.settings.choosePreset(preset)
            val said = textsDrawn { SettingCard(CardKind.KAVUA, model, platform) }.filter { it in texts }
            assertEquals(listOf(texts[if (preset == PresetId.CHABAD) 1 else 0]), said, preset.key)
        }
    }

    @Test
    fun theQuestionsPageSaysSoWhenThereIsNoAnswerToSave() {
        val nothing = string(Res.string.rav_none)
        val model = sampleModel(Instant.parse("2026-12-14T17:00:00Z"))
        for ((preset, isEmpty) in listOf(PresetId.CHASSIDISH to true, PresetId.SHULCHAN_ARUCH to false)) {
            model.settings.choosePreset(preset)
            assertEquals(isEmpty, nothing in textsDrawn { SettingCard(CardKind.RAV, model, platform) }, preset.key)
        }
    }

    @Test
    fun theVestKavuaSwitchSaysWhatItDoesUnderHerMinhag() {
        // Synthetic: three intervals of 28 days, a vest kavua.
        val kavua = History().apply { sightings("10:00", "2027-01-03", "2027-01-30", "2027-02-26", "2027-03-25") }
        val texts = listOf(Res.string.kavua_cancels_beinonis, Res.string.kavua_cancels_beinonis_from_day_30)
        for ((preset, says) in listOf(PresetId.CHASSIDISH, PresetId.GENERAL_ASHKENAZI).zip(texts)) {
            val model = sampleModel(kavua.at("2027-03-28T12:00"), history = kavua)
            model.settings.choosePreset(preset)
            val said = textsDrawn { SettingCard(CardKind.KAVUA, model, platform) }
            assertEquals(listOf(string(says)), said.filter { it in texts.map { text -> string(text) } }, "$preset")
        }
    }
}
