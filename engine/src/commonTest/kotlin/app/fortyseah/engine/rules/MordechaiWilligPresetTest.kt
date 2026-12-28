package app.fortyseah.engine.rules

import app.fortyseah.testing.rulesUnlike
import kotlin.test.Test
import kotlin.test.assertEquals

/** The R. Mordechai Willig preset, by his Am Mordechai (ADR 0145). Sources are in docs/presets. */
class MordechaiWilligPresetTest {
    private val willig = Presets.of(PresetId.MORDECHAI_WILLIG)
    private val root = Presets.of(PresetId.GENERAL_ASHKENAZI)

    @Test
    fun itDiffersFromGeneralAshkenaziOnlyWhereHeRulesOtherwise() {
        assertEquals(
            mapOf(
                "vestos.bedikah-blood" to "no-vest",
                "vestos.onah-beinonis-days" to "day-30",
                "vestos.onah-beinonis-length" to "sighting-onah",
                "vestos.long-cycles" to "after-three-past-30-or-by-29",
                "vestos.beinonis-bedikah-days" to "day-30-best-on-31",
                "vestos.reminder-bedikah-until" to "not-asked",
                "vestos.or-zarua-vestos" to "none",
                "vestos.onah-before-beinonis" to "never",
                "vestos.longer-interval" to "uprooted",
                "vestos.yom-hachodesh-carried" to "not-kept",
                "vestos.outside-her-cycles" to "not-kept",
                "vestos.kavua-after-changes" to "gone",
                "vestos.beside-kavua" to "stray-kept",
            ),
            willig.rulesUnlike(root),
        )
    }

    @Test
    fun itLeavesToHerRavWhatGeneralAshkenaziDoesButTheBedikahHeRulesOn() =
        assertEquals(root.leftToRav - RavQuestion.REMINDER_BEDIKAH, willig.leftToRav)
}
