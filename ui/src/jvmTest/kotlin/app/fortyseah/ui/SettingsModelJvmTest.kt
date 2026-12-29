package app.fortyseah.ui

import app.fortyseah.data.RecordsFile
import app.fortyseah.design.res.cancel
import app.fortyseah.design.res.increase
import app.fortyseah.design.text.shortDateText
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.MikvahNightAfterRestDay
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.string
import app.fortyseah.shell.res.about_privacy
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.MinhagChange
import app.fortyseah.ui.model.Offer
import app.fortyseah.ui.model.PastPeriod
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.custom_base
import app.fortyseah.ui.res.custom_base_note
import app.fortyseah.ui.res.custom_reset_confirm
import app.fortyseah.ui.res.custom_reset_title
import app.fortyseah.ui.res.minhag_switch_confirm
import app.fortyseah.ui.res.minhag_switch_kept
import app.fortyseah.ui.res.minhag_switch_more
import app.fortyseah.ui.res.minhag_switch_title
import app.fortyseah.ui.res.minhag_switch_to
import app.fortyseah.ui.res.zman_custom_confirm
import app.fortyseah.ui.res.zman_custom_lost
import app.fortyseah.ui.res.zman_custom_title
import app.fortyseah.ui.settings.presetTitle
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.MinhagGroup
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.TwilightRule
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.text.title
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes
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
        // Going to a card that is open already returns to it rather than stacking cards.
        val rule = Card.Rule("vestos.during-the-onah")
        model.pages.open(rule)
        model.pages.open(Card.Halacha("vestos.during-the-onah"))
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
    fun customPickedAgainKeepsAValueThatOnlyALaterVersionCanRead() {
        val file = RecordsFile.write(freshStore(clock).also { AppModel(it, platform, clock).withCustomOfHerOwn() })
        RecordsFile.apply(store, file.replace("minutes:50", "moonrise"))
        val kept = RecordsFile.write(store)
        assertTrue("moonrise" in kept)
        model().settings.choosePreset(PresetId.CUSTOM)
        assertEquals(kept, RecordsFile.write(store))
    }

    /** The app on the Minhag page, [of] a new phone's minhag unless given, while [act] works it. */
    private fun onMinhagPage(
        of: AppModel.() -> Unit = {},
        act: AppScene.(AppModel) -> Unit,
    ) {
        val model = modelInBrooklyn().pastFirstRun()
        model.of()
        model.pages.open(CardKind.MINHAG)
        drawingApp(model) {
            render()
            act(model)
        }
    }

    private fun name(preset: PresetId) = string(presetTitle(preset))

    /** The pop-up's button. */
    private val switch = string(Res.string.minhag_switch_confirm)

    private val sephardi = Card.Minhagim(MinhagGroup.SEPHARDI)

    @Test
    fun aGroupOpensItsMinhagimAndItsPageStaysAfterAPick() =
        onMinhagPage { model ->
            val groups = MinhagGroup.entries.map { string(it.title) }
            assertTrue(texts().containsAll(groups + name(PresetId.GENERAL_ASHKENAZI)), "${texts()}")
            assertFalse(name(PresetId.OVADIA_YOSEF) in texts())
            pickMinhag(PresetId.OVADIA_YOSEF)
            tap(switch)
            assertEquals(PresetId.OVADIA_YOSEF, model.settings.halachic().preset)
            assertEquals(Page.Setting(sephardi), model.pages.stack.last())
            val marked = PresetId.under(MinhagGroup.SEPHARDI).filter { isChosen(name(it)) }
            assertEquals(listOf(PresetId.OVADIA_YOSEF), marked)
            goBack()
            assertTrue(name(PresetId.OVADIA_YOSEF) in texts(), "on its group's row: ${texts()}")
            assertFalse(name(PresetId.GENERAL_ASHKENAZI) in texts(), "her minhag before stands on no row")
        }

    @Test
    fun underCustomNoGroupShowsAMinhag() =
        onMinhagPage({ settings.choosePreset(PresetId.CUSTOM) }) {
            assertEquals(emptyList(), PresetId.bases.map(::name).filter { it in texts() })
            assertTrue(isChosen(name(PresetId.CUSTOM)))
        }

    @Test
    fun aSwitchThatChangesSomethingAsksAndCancelOrBackChangesNothing() =
        onMinhagPage { model ->
            val before = model.settings.halachic()
            val title = string(Res.string.minhag_switch_title, name(PresetId.OVADIA_YOSEF))
            pickMinhag(PresetId.OVADIA_YOSEF)
            assertTrue(title in texts(), "${texts()}")
            assertFalse(string(Res.string.minhag_switch_kept) in texts(), "she changed no rules")
            tap(string(DesignRes.string.cancel))
            assertFalse(title in texts())
            assertEquals(before, model.settings.halachic())
        }

    @Test
    fun customToAMinhagSaysWhichTimesAreLostAndThatRulesAreKept() =
        onMinhagPage({ withCustomOfHerOwn() }) { model ->
            val base = Presets.custom(PresetId.NEW_PHONE)
            val hers = MinhagChange(base, model.settings.halachic()).rules.single()
            pickMinhag(PresetId.CHASSIDISH)
            assertTrue("Nightfall, 72 minutes instead of 50 minutes" in texts(), "${texts()}")
            assertTrue(string(Res.string.minhag_switch_kept) in texts())
            tap(switch)
            assertEquals(Presets.of(PresetId.CHASSIDISH), model.settings.halachic())
            goBack()
            tap(name(PresetId.CUSTOM))
            assertTrue(string(Res.string.zman_custom_title) in texts(), "her rules come back: ${texts()}")
            tap(switch)
            assertEquals(Page.Setting(CardKind.CUSTOM), model.pages.stack.last())
            val back = model.settings.halachic()
            assertEquals(listOf(hers), MinhagChange(base, back).rules)
            assertEquals(base.time, back.time)
        }

    @Test
    fun customPickedOnWhatChangesTakesThatPagesPlace() =
        onMinhagPage({
            withCustomOfHerOwn()
            settings.choosePreset(PresetId.CHASSIDISH)
        }) { model ->
            tap(name(PresetId.CUSTOM))
            tap(string(Res.string.minhag_switch_more))
            tap(string(Res.string.zman_custom_confirm))
            assertTrue(model.settings.halachic().isEditable)
            assertEquals(listOf(CardKind.MINHAG, CardKind.CUSTOM).map(Page::Setting), model.pages.stack.takeLast(2))
        }

    @Test
    fun aTimeChangedUnderAMinhagSaysThatCustomsRulesAreLost() {
        val lost = string(Res.string.zman_custom_lost)

        fun asks(of: AppModel.() -> Unit): Boolean {
            val model = modelInBrooklyn().pastFirstRun().apply(of)
            model.settings.choosePreset(PresetId.CHASSIDISH)
            model.pages.open(Card.Zman(CalendarTime.CANDLE_LIGHTING.key))
            return drawingApp(model) {
                render()
                tapIcon(string(DesignRes.string.increase))
                assertTrue(string(Res.string.zman_custom_title) in texts(), "${texts()}")
                lost in texts()
            }
        }
        assertFalse(asks {})
        assertTrue(asks { withCustomOfHerOwn() })
    }

    @Test
    fun aMinhagToAnUntouchedCustomAndBackDoesNotAsk() =
        onMinhagPage { model ->
            tap(name(PresetId.CUSTOM))
            assertEquals(Page.Setting(CardKind.CUSTOM), model.pages.stack.last())
            assertTrue(model.settings.halachic().isEditable)
            goBack()
            pickMinhag(PresetId.GENERAL_ASHKENAZI)
            assertFalse(switch in texts())
            assertEquals(Presets.of(PresetId.GENERAL_ASHKENAZI), model.settings.halachic())
        }

    @Test
    fun seeWhichListsEachChangeAndItsButtonSwitches() =
        onMinhagPage { model ->
            val before = model.settings.halachic()
            val change = MinhagChange(before, model.settings.afterChoosing(PresetId.OVADIA_YOSEF))
            pickMinhag(PresetId.OVADIA_YOSEF)
            tap(string(Res.string.minhag_switch_more))
            assertEquals(Page.Setting(Card.MinhagChanges(PresetId.OVADIA_YOSEF)), model.pages.stack.last())
            assertEquals(change.size, texts().count { it.startsWith("Now: ") }, "${texts()}")
            goBack()
            assertEquals(Page.Setting(sephardi), model.pages.stack.last())
            assertEquals(before, model.settings.halachic())
            tap(name(PresetId.OVADIA_YOSEF))
            tap(string(Res.string.minhag_switch_more))
            tap(string(Res.string.minhag_switch_to, name(PresetId.OVADIA_YOSEF)))
            assertEquals(PresetId.OVADIA_YOSEF, model.settings.halachic().preset)
            assertEquals(Page.Setting(sephardi), model.pages.stack.last())
        }

    @Test
    fun customsPageHasOneRowForTheMinhagItIsBasedOn() {
        val model = modelInBrooklyn()
        model.settings.choosePreset(PresetId.CUSTOM)
        val shown = model.textsOn(CardKind.CUSTOM)
        assertTrue(string(Res.string.custom_base) in shown)
        assertEquals(listOf(PresetId.GENERAL_ASHKENAZI), PresetId.bases.filter { name(it) in shown })
        assertFalse(string(Res.string.custom_base_note) in shown)
    }

    @Test
    fun anotherBaseAsksFirstOnlyWhenSheChangedSomething() =
        onMinhagPage({ settings.choosePreset(PresetId.CUSTOM) }) { model ->
            val asks = string(Res.string.custom_reset_title)
            model.pages.open(CardKind.BASED_ON)
            render()
            pickMinhag(PresetId.SHULCHAN_ARUCH)
            assertFalse(asks in texts())
            assertEquals(Presets.custom(PresetId.SHULCHAN_ARUCH), model.settings.halachic())
            assertTrue(model.settings.setRule("separation.mikvah-night-after-rest-day", "next-night"))
            render()
            tap(name(PresetId.OVADIA_YOSEF))
            assertTrue(asks in texts())
            assertEquals(PresetId.SHULCHAN_ARUCH, model.settings.halachic().base)
            tap(string(Res.string.custom_reset_confirm))
            assertEquals(Presets.custom(PresetId.OVADIA_YOSEF), model.settings.halachic())
        }

    @Test
    fun theLuachListNeverTouchesTheMinhag() {
        val model = model()
        val atFirst = model.settings.shitos()
        model.settings.setShitos(LuachZman.MIDDAY, emptyList())
        model.settings.setShitos(LuachZman.DAWN, LuachZman.DAWN.shitos)
        assertEquals(Presets.of(PresetId.NEW_PHONE), model.settings.halachic())
        assertEquals(emptyList(), model.settings.shitos().getValue(LuachZman.MIDDAY))
        model.settings.resetShitos()
        assertEquals(atFirst, model.settings.shitos())
    }
}
