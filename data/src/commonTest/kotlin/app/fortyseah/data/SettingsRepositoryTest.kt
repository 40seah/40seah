package app.fortyseah.data

import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.engine.rules.KavuaActivation
import app.fortyseah.engine.rules.KavuaChoice
import app.fortyseah.engine.rules.KavuaDecision
import app.fortyseah.engine.rules.OrZaruaBeforeBeinonis
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RAV_NOTED
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.time.CalendarTime
import app.fortyseah.engine.time.LuachZman
import app.fortyseah.engine.time.TwilightRule
import app.fortyseah.engine.time.ZmanimTable
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import app.fortyseah.testing.startingShitos
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SettingsRepositoryTest {
    private val store = freshStore()
    private val settings = store.settings

    @Test
    fun startsAtChassidish() {
        assertEquals(Presets.of(PresetId.CHASSIDISH), settings.halachic())
    }

    @Test
    fun aStoredStandardAshkenaziLoadsAsChassidish() {
        // The preset Chassidish replaced (ADR 0028): kept on a phone, with no migration.
        settings.put(SettingsCodec.PRESET, JsonPrimitive("standard-ashkenazi"))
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
        assertEquals(PresetId.CUSTOM.key, settings[SettingsCodec.PRESET]?.let { (it as JsonPrimitive).content })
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
    fun perPhoneSettingsAreStoredButNotLogged() {
        settings.put("shabbos-mode", JsonPrimitive(true))
        assertEquals(JsonPrimitive(true), settings["shabbos-mode"])
        assertEquals(0, store.changeLog.size())
        assertEquals(SettingScope.DEVICE, SettingsRepository.scopeOf("shabbos-mode"))
        assertEquals(SettingScope.SHARED, SettingsRepository.scopeOf(SettingsCodec.PRESET))
    }

    @Test
    fun removingASettingBringsBackItsDefault() {
        settings.saveHalachic(Presets.custom())
        settings.remove(SettingsCodec.PRESET)
        assertNull(settings[SettingsCodec.PRESET])
        assertEquals(Presets.of(PresetId.CHASSIDISH), settings.halachic())
        settings.remove(SettingsCodec.PRESET)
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
        CalendarTime.entries.forEach { assertEquals(SettingScope.SHARED, SettingsRepository.scopeOf(it.key)) }
        settings.saveHalachic(Presets.custom())
        assertNull(settings[CalendarTime.NIGHTFALL.key])
        assertEquals(Presets.custom().time, settings.halachic().time)
    }

    @Test
    fun aNamedPresetAlwaysCountsByItsOwnTimes() {
        // A row left by another phone, as a sync could merge it, never changes what a named preset means.
        settings.put(CalendarTime.NIGHTFALL.key, JsonPrimitive("minutes:50"))
        assertEquals(Presets.of(PresetId.CHASSIDISH), settings.halachic())
        settings.put(SettingsCodec.PRESET, JsonPrimitive("custom"))
        assertEquals(TwilightRule.MinutesAfterSunset(50), settings.halachic().time.nightfall)
    }

    @Test
    fun theMinhagsRulesLeaveOutWhatIsHers() {
        val rules = herOwnCustom()
        val answer = KavuaDecision("haflagah:28:0:day:a", KavuaChoice.ACCEPTED)
        settings.saveHalachic(rules)
        settings.decideKavua(answer.key, answer)
        settings.answerRav(RavQuestion.YOM_TOV_FOR_A_VISITOR, RAV_NOTED)
        settings.saveBedikahPlan(BedikahPlan.NONE)
        assertEquals(rules, settings.minhagRules())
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
    fun theLuachListStaysOnThePhone() {
        val dawn = LuachZman.DAWN
        assertEquals(dawn.starting, settings.shitos().getValue(dawn))
        settings.saveShitos(dawn, dawn.shitos)
        settings.saveShitos(LuachZman.MIDDAY, emptyList())
        assertEquals(mapOf(dawn to dawn.shitos, LuachZman.MIDDAY to emptyList()), settings.shitos())
        assertEquals(0L, store.changeLog.size())
        assertEquals(SettingScope.DEVICE, SettingsRepository.scopeOf(ZmanimTable.key(dawn)))
        settings.resetShitos()
        assertEquals(startingShitos, settings.shitos())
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
        settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, "never")
        settings.answerRav(RavQuestion.YOM_TOV_FOR_A_VISITOR, RAV_NOTED)
        assertEquals(2L, store.changeLog.size(), "logged, so they back up and sync")
        val answered = settings.halachic()
        assertEquals(PresetId.CHASSIDISH, answered.preset)
        assertEquals(OrZaruaBeforeBeinonis.NEVER, answered.vestos.orZaruaBeforeBeinonis)
        assertEquals(
            setOf(RavQuestion.ONAH_BEFORE_BEINONIS, RavQuestion.YOM_TOV_FOR_A_VISITOR),
            answered.ravAnswers.keys,
        )
        // Under Custom an answered rule is not stored as hers: taking his answer back restores the base.
        settings.saveHalachic(Presets.custom().copy(ravAnswers = answered.ravAnswers))
        settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, null)
        assertEquals(OrZaruaBeforeBeinonis.AFTER_NIGHT_ONSET, settings.halachic().vestos.orZaruaBeforeBeinonis)
        // A value she set on Custom before he answered goes too, with no other save between.
        val own =
            Presets.custom().let {
                it.copy(vestos = it.vestos.copy(orZaruaBeforeBeinonis = OrZaruaBeforeBeinonis.ALWAYS))
            }
        settings.saveHalachic(own)
        settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, "never")
        settings.answerRav(RavQuestion.ONAH_BEFORE_BEINONIS, null)
        assertEquals(OrZaruaBeforeBeinonis.AFTER_NIGHT_ONSET, settings.halachic().vestos.orZaruaBeforeBeinonis)
    }

    @Test
    fun theBedikosSheKeepsAreASharedRowAndANewPhoneStartsWithNone() {
        // None stored, as on a phone set up before the plan (ADR 0088): every one, as before.
        assertEquals(BedikahPlan.EVERY, settings.halachic().bedikos)
        val plan = BedikahPlan.NONE.keeping(1, BedikahTime.MORNING, true).keeping(7, BedikahTime.BEFORE_SUNSET, true)
        settings.saveBedikahPlan(plan)
        assertEquals(plan, settings.halachic().bedikos)
        assertEquals(1L, store.changeLog.size(), "logged, so it backs up and syncs")
        assertEquals(
            """{"1":[1],"7":[2]}""",
            store.db.settingsQueries
                .byKey(SettingsRepository.BEDIKOS_KEY)
                .executeAsOne()
                .value_,
        )
        // Days or times this version does not know are skipped; a row it cannot read at all keeps every one.
        settings.put(SettingsRepository.BEDIKOS_KEY, JsonPrimitive("every"))
        assertEquals(BedikahPlan.EVERY, settings.bedikahPlan())
        settings.put(SettingsRepository.BEDIKOS_KEY, recordJson.parseToJsonElement("""{"1":[1,3],"9":[1]}"""))
        assertEquals(BedikahPlan(mapOf(1 to setOf(BedikahTime.MORNING))), settings.bedikahPlan())

        // A new phone keeps none until she ticks one, a mark that stays on the phone; cleared, every one again.
        val newPhone = freshStore()
        newPhone.settings.startsWithNone(true)
        assertEquals(BedikahPlan.NONE, newPhone.settings.bedikahPlan())
        assertEquals(0L, newPhone.changeLog.size(), "never in a backup")
        newPhone.settings.startsWithNone(false)
        assertEquals(BedikahPlan.EVERY, newPhone.settings.bedikahPlan())
    }

    @Test
    fun placesAndKavuaDecisionsKeepTheirStoredForm() {
        fun stored(key: String) =
            store.db.settingsQueries
                .byKey(key)
                .executeAsOne()
                .value_

        // The text these values are stored as. An earlier version's elevation is ignored (see below).
        settings.putPlace("home-place", brooklyn)
        assertEquals(
            """{"lat":40.6501,"lng":-73.9496,"tz":"America/New_York","label":"Brooklyn, NY"}""",
            stored("home-place"),
        )
        assertEquals(brooklyn, settings.place("home-place"))
        val unnamed = Place(1e-7, 100.0, "Asia/Bangkok")
        settings.putPlace("last-place", unnamed)
        assertEquals("""{"lat":1.0E-7,"lng":100.0,"tz":"Asia/Bangkok"}""", stored("last-place"))
        assertEquals(unnamed, settings.place("last-place"))

        settings.decideKavua("a", KavuaDecision("a", KavuaChoice.ACCEPTED, cancelsOnahBeinonis = false))
        settings.decideKavua("b", KavuaDecision("b", KavuaChoice.IGNORED))
        assertEquals("""{"choice":"accepted","cancels-onah-beinonis":false}""", stored("kavua.a"))
        assertEquals("""{"choice":"ignored"}""", stored("kavua.b"))
    }

    @Test
    fun aValueThisVersionCannotReadIsSkipped() {
        fun put(
            key: String,
            json: String,
        ) = settings.put(key, recordJson.parseToJsonElement(json))

        // An elevation, from an earlier version, is ignored.
        put("home-place", """{"lat":40.0,"lng":-74.0,"tz":"America/New_York","elevation":58.5}""")
        assertEquals(Place(40.0, -74.0, "America/New_York"), settings.place("home-place"))
        put("home-place", """{"lat":95.0,"lng":-74.0,"tz":"America/New_York"}""")
        assertNull(settings.place("home-place"))
        put("home-place", """"Brooklyn"""")
        assertNull(settings.place("home-place"))
        assertNull(settings.place("never-set"))

        put("kavua.a", """{"choice":"postponed"}""")
        put("kavua.b", """{"cancels-onah-beinonis":true}""")
        put("kavua.c", """{"choice":"ignored","added-later":1}""")
        assertEquals(listOf(KavuaDecision("c", KavuaChoice.IGNORED)), settings.kavuaDecisions())
    }
}
