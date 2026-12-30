package app.fortyseah.engine.rules

import app.fortyseah.testing.rulesUnlike
import kotlin.test.Test
import kotlin.test.assertEquals

/** The General Ashkenazi preset, by Shiurei Shevet Halevi (ADR 0143). Sources are in docs/presets. */
class GeneralAshkenaziPresetTest {
    private val general = Presets.of(PresetId.GENERAL_ASHKENAZI)

    @Test
    fun itDiffersFromChassidishOnlyWhereItsPosekDoes() {
        assertEquals(
            mapOf(
                "separation.vest-onah-on-mikvah-night" to "stays-apart",
                "separation.sighting-after-sunset" to "later-day",
                "separation.missed-bedikah-day" to "add-a-day-if-checked-between",
                "separation.day-31-on-mikvah-night" to "kept-after-night-onset",
                "vestos.onah-after-travel" to "cut-short-or-interval",
                "vestos.bedikah-blood" to "with-the-flow-after",
                "vestos.beinonis-bedikah-days" to "day-30-and-ask-on-31",
                "vestos.beside-kavua" to "stray-and-beinonis-kept",
                "vestos.in-pregnancy" to "after-90-days",
                "vestos.kavua-missed-in-pregnancy" to "does-not-count",
                "vestos.beinonis-bedikah" to "each-onah",
                "vestos.or-zarua-on-mikvah-night" to "waived-after-bedikah",
                "vestos.missing-30th" to "first-of-following-month",
                "vestos.onah-before-beinonis" to "after-night-onset",
                "separation.moved-onto-yom-tov" to "moves",
                "vestos.months-after-a-birth" to "leap-month-added",
                "vestos.equal-onahs" to "lechumra",
                "vestos.rosh-chodesh" to "either-day",
                "vestos.after-a-miscarriage" to "kavua-at-once",
            ),
            general.rulesUnlike(Presets.of(PresetId.CHASSIDISH)),
        )
    }
}
