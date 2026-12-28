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
                "vestos.beinonis-bedikah" to "each-onah",
                "vestos.or-zarua-on-mikvah-night" to "waived-after-bedikah",
                "vestos.missing-30th" to "first-of-following-month",
                "vestos.findings-set-a-vest" to "full",
            ),
            differs,
        )
    }

    @Test
    fun itLeavesToHerRavOnlyWhatNoOptionHasFromItsPosek() =
        assertEquals(
            setOf(
                RavQuestion.REMINDER_BEDIKAH,
                RavQuestion.DAY_31_ON_MIKVAH_NIGHT,
                RavQuestion.TISHA_BAV_PUT_OFF,
                RavQuestion.EARLY_DAWN,
                RavQuestion.THIRTIETH_PAST_A_SHORT_MONTH,
                RavQuestion.WEEKDAY_VEST,
                RavQuestion.MISSED_BEDIKAH_DAY,
            ),
            general.leftToRav,
        )
}
