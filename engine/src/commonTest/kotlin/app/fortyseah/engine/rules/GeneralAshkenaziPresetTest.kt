package app.fortyseah.engine.rules

import kotlin.test.Test
import kotlin.test.assertEquals

/** The General Ashkenazi preset, by Shiurei Shevet Halevi (ADR 0143). Sources are in docs/presets. */
class GeneralAshkenaziPresetTest {
    private val general = Presets.of(PresetId.GENERAL_ASHKENAZI)

    @Test
    fun itDiffersFromChassidishOnlyWhereItsPosekDoes() {
        val chassidish = SettingsCodec.encode(Presets.of(PresetId.CHASSIDISH))
        val differs = SettingsCodec.encode(general).filter { (key, value) -> chassidish[key] != value }
        assertEquals(
            mapOf(
                SettingsCodec.PRESET to "general-ashkenazi",
                SettingsCodec.BASE to "general-ashkenazi",
                "separation.vest-onah-on-mikvah-night" to "stays-apart",
                "separation.sighting-after-sunset" to "later-day",
                "separation.bedikah-from" to "dawn",
                "separation.missed-bedikah-day" to "add-a-day-if-checked-between",
                "separation.day-31-on-mikvah-night" to "kept-after-night-onset",
                "vestos.bedikah-blood" to "with-the-flow-after",
                "vestos.beinonis-bedikah-days" to "day-30-and-ask-on-31",
                "vestos.beside-kavua" to "stray-and-beinonis-kept",
                "vestos.weekday-vest" to "three-periods-in-full",
                "vestos.in-pregnancy" to "after-90-days",
                "vestos.beinonis-bedikah" to "each-onah",
                "vestos.or-zarua-on-mikvah-night" to "waived-after-bedikah",
                "vestos.missing-30th" to "first-of-following-month",
                "vestos.findings-set-a-vest" to "full",
            ),
            differs,
        )
    }

    @Test
    fun itLeavesToHerRavOnlyWhatItsPosekDoesNotRuleOn() =
        assertEquals(
            setOf(
                RavQuestion.REMINDER_BEDIKAH,
                RavQuestion.TISHA_BAV_PUT_OFF,
                RavQuestion.EARLY_DAWN,
                RavQuestion.THIRTIETH_PAST_A_SHORT_MONTH,
            ),
            general.leftToRav,
        )
}
