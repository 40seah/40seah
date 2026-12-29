package app.fortyseah.data

import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.engine.rules.OrZaruaBeforeBeinonis
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RAV_EACH_TIME
import app.fortyseah.engine.rules.RAV_NOTED
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.rules.SirugVest
import app.fortyseah.engine.rules.askedEachTime
import app.fortyseah.store.recordJson
import app.fortyseah.testing.days147
import app.fortyseah.testing.freshStore
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.TwilightRule
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SettingsRepositoryTest {
    private val store = freshStore()
    private val settings = store.settings
    private val nightfall = CalendarSetting(CalendarTime.NIGHTFALL.key)
    private val bedikos = CalendarSetting(SettingsRepository.BEDIKOS)
    private val preset = CalendarSetting(SettingsCodec.PRESET)

    @Test
    fun aPhoneWithNoPresetStoredStaysOnChassidish() {
        assertEquals(Presets.of(PresetId.CHASSIDISH), settings.halachic())
    }

    @Test
    fun theLuachListStartsWithDawnAt16Point1DegreesAndMiddayAlone() {
        val on = settings.shitos().mapValues { (_, shitos) -> shitos.map { it.key } }.filterValues { it.isNotEmpty() }
        assertEquals(mapOf(LuachZman.DAWN to listOf("16.1-degrees"), LuachZman.MIDDAY to listOf("chatzos")), on)
    }

    @Test
    fun theLuachListOffersTwoDawnsAndMiddayAlone() =
        assertEquals(
            mapOf("dawn" to listOf("16.1-degrees", "72-minutes"), "midday" to listOf("chatzos")),
            OFFERED_SHITOS.entries.associate { (zman, shitos) -> zman.key to shitos.map { it.key } },
        )

    @Test
    fun aNewPhoneStartsOnGeneralAshkenaziUntilShePicks() {
        settings.startOnNewPhonesPreset()
        assertEquals(Presets.of(PresetId.GENERAL_ASHKENAZI), settings.halachic())
        settings.saveHalachic(Presets.of(PresetId.CHABAD))
        settings.startOnNewPhonesPreset()
        assertEquals(Presets.of(PresetId.CHABAD), settings.halachic())
    }

    @Test
    fun aStoredStandardAshkenaziLoadsAsChassidish() {
        // The preset Chassidish replaced (ADR 0028): kept on a phone, with no migration.
        settings.put(preset, JsonPrimitive("standard-ashkenazi"))
        assertEquals(Presets.of(PresetId.CHASSIDISH), settings.halachic())
    }

    @Test
    fun customRoundTripsStoringOnlyTheRulesSheEdited() {
        val custom =
            Presets.custom().let {
                it.copy(
                    vestos = it.vestos.copy(sirugVest = SirugVest.THREE_PERIODS),
                )
            }
        settings.saveHalachic(custom)
        assertEquals(custom, settings.halachic())
        assertEquals(PresetId.CUSTOM.key, settings[preset]?.let { (it as JsonPrimitive).content })
        // The preset, its base and the one rule that differs from the base.
        assertEquals(3L, store.changeLog.size())
    }

    @Test
    fun onlyChangedRulesAreWrittenAgain() {
        val custom = Presets.custom()
        settings.saveHalachic(custom)
        val before = store.changeLog.size()
        settings.saveHalachic(custom.copy(vestos = custom.vestos.copy(sirugVest = SirugVest.THREE_PERIODS)))
        assertEquals(before + 1, store.changeLog.size())
    }

    @Test
    fun removingASettingBringsBackItsDefault() {
        settings.saveHalachic(Presets.custom())
        settings.remove(preset)
        assertNull(settings[preset])
        assertEquals(Presets.of(PresetId.CHASSIDISH), settings.halachic())
        settings.remove(preset)
        assertEquals(3L, store.changeLog.size())
    }

    @Test
    fun customKeepsItsTimesInSharedRowsOnlyWhenChanged() {
        settings.saveHalachic(Presets.of(PresetId.CHASSIDISH))
        assertEquals(1L, store.changeLog.size(), "the preset alone")
        val rules =
            Presets.custom().time.copy(
                nightfall = TwilightRule.DegreesBelowHorizon(8.5),
                candleLightingMinutes = 40,
            )
        settings.saveHalachic(Presets.custom().copy(time = rules))
        assertEquals(rules, settings.halachic().time)
        // The preset, its base and the two times, logged so they back up and sync.
        assertEquals(5L, store.changeLog.size())
        settings.saveHalachic(Presets.custom())
        assertNull(settings[nightfall])
        assertEquals(Presets.custom().time, settings.halachic().time)
    }

    @Test
    fun customFromAMinhagWithItsOwnTimesKeepsOnlyHerChangesToThem() {
        val chabad = Presets.custom(PresetId.CHABAD)
        settings.saveHalachic(chabad)
        assertEquals(chabad, settings.halachic())
        assertTrue(CalendarTime.entries.all { settings.all()[it.key] == null })
        // The app's starting nightfall is a change like any other here.
        val hers = chabad.copy(time = chabad.time.copy(nightfall = TimeRules().nightfall))
        settings.saveHalachic(hers)
        assertEquals(hers, settings.halachic())
        assertNotNull(settings[nightfall])
    }

    @Test
    fun aNamedPresetAlwaysCountsByItsOwnTimes() {
        // A row left by another phone, as a sync could merge it, never changes what a named preset means.
        settings.put(nightfall, JsonPrimitive("minutes:50"))
        assertEquals(Presets.of(PresetId.CHASSIDISH), settings.halachic())
        settings.put(preset, JsonPrimitive("custom"))
        assertEquals(TwilightRule.MinutesAfterSunset(50), settings.halachic().time.nightfall)
    }

    @Test
    fun theKeptRulesFollowEveryWriteAndNothingThatFailed() {
        val kept = settings.halachic()
        assertSame(kept, settings.halachic(), "read once until something is saved")
        val custom = herOwnCustom()
        assertFailsWith<UnsupportedOperationException> {
            store.transaction {
                settings.saveHalachic(custom)
                assertEquals(custom, settings.halachic(), "read as just written")
                throw UnsupportedOperationException("Synthetic")
            }
        }
        assertEquals(kept, settings.halachic())
        settings.saveHalachic(custom)
        assertEquals(custom, settings.halachic())
    }

    @Test
    fun theMinhagsRulesLeaveOutWhatIsHers() {
        val rules = herOwnCustom()
        settings.saveHalachic(rules)
        settings.answerRav(RavQuestion.YOM_TOV_FOR_A_VISITOR, RAV_NOTED)
        settings.saveBedikahPlan(days147())
        assertEquals(rules, settings.minhagRules())
        assertEquals(days147(), settings.halachic().bedikos)
        assertEquals(setOf(RavQuestion.YOM_TOV_FOR_A_VISITOR), settings.halachic().ravAnswers.keys)
    }

    @Test
    fun theMinhagsRulesSavedInAnotherStoreReadTheSame() =
        (PresetId.bases.map(Presets::of) + herOwnCustom()).forEach { rules ->
            settings.saveHalachic(rules)
            val other = freshStore().settings.apply { saveHalachic(settings.minhagRules()) }
            assertEquals(rules, other.minhagRules())
        }

    /** Custom with a rule and a time she changed. */
    private fun herOwnCustom() =
        Presets.custom().let {
            it.copy(
                vestos = it.vestos.copy(orZaruaBeforeBeinonis = OrZaruaBeforeBeinonis.ALWAYS),
                time = it.time.copy(candleLightingMinutes = 40),
            )
        }

    @Test
    fun herRavsAnswersAreSharedRowsAppliedOverThePreset() {
        settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, "always")
        settings.answerRav(RavQuestion.YOM_TOV_FOR_A_VISITOR, RAV_NOTED)
        assertEquals(2L, store.changeLog.size(), "logged, so they back up and sync")
        val answered = settings.halachic()
        assertEquals(PresetId.CHASSIDISH, answered.preset)
        assertEquals(OrZaruaBeforeBeinonis.ALWAYS, answered.vestos.orZaruaBeforeBeinonis)
        assertEquals(
            setOf(RavQuestion.ONAH_BEFORE_BEINONIS, RavQuestion.YOM_TOV_FOR_A_VISITOR),
            answered.ravAnswers.keys,
        )
        // Under Custom an answered rule is not stored as hers: taking his answer back restores the base.
        settings.saveHalachic(Presets.custom().copy(ravAnswers = answered.ravAnswers))
        settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, null)
        assertEquals(OrZaruaBeforeBeinonis.NEVER, settings.halachic().vestos.orZaruaBeforeBeinonis)
        // A value she set on Custom before he answered goes too, with no other save between.
        val own =
            Presets.custom().let {
                it.copy(vestos = it.vestos.copy(orZaruaBeforeBeinonis = OrZaruaBeforeBeinonis.AFTER_NIGHT_ONSET))
            }
        settings.saveHalachic(own)
        settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, "always")
        settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, null)
        assertEquals(OrZaruaBeforeBeinonis.NEVER, settings.halachic().vestos.orZaruaBeforeBeinonis)
    }

    @Test
    fun anAnswerSavedBeforeHerMinhagRuledStaysInForce() {
        // Saved while the question was left to her rav (ADR 0087); Chassidish has its own ruling since ADR 0147.
        settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, RAV_EACH_TIME)
        assertEquals(OrZaruaBeforeBeinonis.AFTER_NIGHT_ONSET, settings.halachic().vestos.orZaruaBeforeBeinonis)
        assertTrue(RavQuestion.ONAH_BEFORE_BEINONIS in settings.halachic().askedEachTime)
        settings.saveHalachic(settings.minhagRules())
        assertEquals(RAV_EACH_TIME, settings.ravAnswers()[RavQuestion.ONAH_BEFORE_BEINONIS])
    }

    @Test
    fun theBedikosSheIsRemindedOfAreASharedRowAndNoneUntilSheAsks() {
        assertEquals(BedikahPlan.NONE, settings.halachic().bedikos)
        val plan = BedikahPlan.NONE.keeping(1, BedikahTime.MORNING, true).keeping(7, BedikahTime.BEFORE_SUNSET, true)
        settings.saveBedikahPlan(plan)
        assertEquals(plan, settings.halachic().bedikos)
        assertEquals(1L, store.changeLog.size(), "logged, so it backs up and syncs")
        assertEquals(
            """{"1":[1],"7":[2]}""",
            store.db.settingsQueries
                .byKey(SettingsRepository.BEDIKOS)
                .executeAsOne()
                .value_,
        )
        // Days or times this version does not know are skipped; a row it cannot read at all is none.
        settings.put(bedikos, JsonPrimitive("every"))
        assertEquals(BedikahPlan.NONE, settings.bedikahPlan())
        settings.put(bedikos, recordJson.parseToJsonElement("""{"1":[1,3],"9":[1]}"""))
        assertEquals(BedikahPlan(mapOf(1 to setOf(BedikahTime.MORNING))), settings.bedikahPlan())
    }

    @Test
    fun whatAnEarlierVersionSavedAboutAVestKavuaChangesNothingButIsStillShared() {
        // Until ADR 0152 she accepted or ignored a pattern, and Custom had a rule for it.
        settings.saveHalachic(Presets.custom())
        settings.put(CalendarSetting("vestos.kavua-activation"), JsonPrimitive("confirm-all"))
        settings.put(
            CalendarSetting("kavua.haflagah:28:0:day:a"),
            recordJson.parseToJsonElement("""{"choice":"ignored"}"""),
        )
        assertEquals(Presets.custom(), settings.halachic())
        // As PRIVACY.md says.
        val shared = store.changeLog.current().map { it.rowId }
        assertTrue("kavua.haflagah:28:0:day:a" in shared && "vestos.kavua-activation" in shared, "$shared")
    }
}
