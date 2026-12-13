package app.fortyseah.data

import app.fortyseah.engine.rules.KavuaChoice
import app.fortyseah.engine.rules.KavuaDecision
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.testing.freshStore
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SettingsRepositoryTest {
    private val store = freshStore()
    private val settings = store.settings

    @Test
    fun startsAtStandardAshkenazi() {
        assertEquals(Presets.standardAshkenazi, settings.halachic())
    }

    @Test
    fun customRoundTripsOneRowPerRule() {
        val custom = Presets.custom().let { it.copy(vestos = it.vestos.copy(orZarua = false)) }
        settings.saveHalachic(custom)
        assertEquals(custom, settings.halachic())
        assertEquals(PresetId.CUSTOM.key, settings[SettingsCodec.PRESET]?.let { (it as JsonPrimitive).content })
        assertEquals(SettingsCodec.names.size.toLong(), store.changeLog.size())
    }

    @Test
    fun onlyChangedRulesAreWrittenAgain() {
        val custom = Presets.custom()
        settings.saveHalachic(custom)
        val before = store.changeLog.size()
        settings.saveHalachic(custom.copy(vestos = custom.vestos.copy(haflagah = false)))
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
        assertEquals(Presets.standardAshkenazi, settings.halachic())
        settings.remove(SettingsCodec.PRESET)
        assertEquals(SettingsCodec.names.size + 1L, store.changeLog.size())
    }

    @Test
    fun kavuaDecisionsAreSharedRowsThatRoundTrip() {
        val accepted = KavuaDecision("haflagah:28:0:day:days:a", KavuaChoice.ACCEPTED, cancelsOnahBeinonis = false)
        val ignored = KavuaDecision("sirug:10:2:night:days:b", KavuaChoice.IGNORED)
        settings.decideKavua(accepted.key, accepted)
        settings.decideKavua(ignored.key, ignored)
        assertEquals(setOf(accepted, ignored), settings.kavuaDecisions().toSet())
        assertEquals(2L, store.changeLog.size(), "logged, so they back up and sync")
        settings.decideKavua(ignored.key, null)
        assertEquals(listOf(accepted), settings.kavuaDecisions())
    }
}
