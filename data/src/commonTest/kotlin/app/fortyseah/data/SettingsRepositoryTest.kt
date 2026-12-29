package app.fortyseah.data

import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.engine.rules.KavuaActivation
import app.fortyseah.engine.rules.KavuaChoice
import app.fortyseah.engine.rules.KavuaDecision
import app.fortyseah.engine.rules.OrZaruaBeforeBeinonis
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RAV_EACH_TIME
import app.fortyseah.engine.rules.RAV_NOTED
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.rules.openForRav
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
                    vestos = it.vestos.copy(kavuaActivation = KavuaActivation.CONFIRM_ALL),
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
        settings.saveHalachic(custom.copy(vestos = custom.vestos.copy(kavuaActivation = KavuaActivation.CONFIRM_ALL)))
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
        val answer = KavuaDecision("haflagah:28:0:day:a", KavuaChoice.ACCEPTED)
        settings.saveHalachic(rules)
        settings.decideKavua(answer.key, answer)
        settings.answerRav(RavQuestion.YOM_TOV_FOR_A_VISITOR, RAV_NOTED)
        settings.saveBedikahPlan(days147())
        assertEquals(rules, settings.minhagRules())
        assertEquals(days147(), settings.halachic().bedikos)
        assertEquals(listOf(answer), settings.halachic().kavuaDecisions.toList())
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
    fun kavuaDecisionsAreSharedRowsThatRoundTrip() {
        val accepted = KavuaDecision("haflagah:28:0:day:a", KavuaChoice.ACCEPTED, cancelsOnahBeinonis = false)
        val ignored = KavuaDecision("sirug:10:2:night:b", KavuaChoice.IGNORED)
        settings.decideKavua(accepted.key, accepted)
        settings.decideKavua(ignored.key, ignored)
        assertEquals(setOf(accepted, ignored), settings.kavuaDecisions().toSet())
        assertEquals(2L, store.changeLog.size(), "logged, so they back up and sync")
        settings.decideKavua(ignored.key, null)
        assertEquals(listOf(accepted), settings.kavuaDecisions())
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
        // Saved while the question was left to her rav (ADR 0087); Chassidish has its own ruling since ADR 0146.
        settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, RAV_EACH_TIME)
        assertEquals(OrZaruaBeforeBeinonis.AFTER_NIGHT_ONSET, settings.halachic().vestos.orZaruaBeforeBeinonis)
        assertTrue(RavQuestion.ONAH_BEFORE_BEINONIS in settings.halachic().openForRav)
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
    fun kavuaDecisionsKeepTheirStoredForm() {
        fun stored(key: String) =
            store.db.settingsQueries
                .byKey(key)
                .executeAsOne()
                .value_

        settings.decideKavua("a", KavuaDecision("a", KavuaChoice.ACCEPTED, cancelsOnahBeinonis = false))
        settings.decideKavua("b", KavuaDecision("b", KavuaChoice.IGNORED))
        assertEquals("""{"choice":"accepted","cancels-onah-beinonis":false}""", stored("kavua.a"))
        assertEquals("""{"choice":"ignored"}""", stored("kavua.b"))
    }

    @Test
    fun aKavuaDecisionThisVersionCannotReadIsSkipped() {
        fun put(
            key: String,
            json: String,
        ) = settings.put(CalendarSetting(key), recordJson.parseToJsonElement(json))

        put("kavua.a", """{"choice":"postponed"}""")
        put("kavua.b", """{"cancels-onah-beinonis":true}""")
        put("kavua.c", """{"choice":"ignored","added-later":1}""")
        assertEquals(listOf(KavuaDecision("c", KavuaChoice.IGNORED)), settings.kavuaDecisions())
    }
}
