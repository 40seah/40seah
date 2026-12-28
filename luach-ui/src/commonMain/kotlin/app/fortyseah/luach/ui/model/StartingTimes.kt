package app.fortyseah.luach.ui.model

import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.TwilightRule

/** Tzeis at 8.5 degrees, and candles 18 minutes before shkiah: the Gra's times, which this app starts with. */
val STARTING_RULES = TimeRules(nightfall = TwilightRule.DegreesBelowHorizon(8.5), candleLightingMinutes = 18)

/** The shita each zman starts with, the Gra's where he has one; a zman not named here is off. */
val STARTING_SHITOS: Map<LuachZman, List<Shita>> =
    mapOf(
        LuachZman.DAWN to "16.1-degrees",
        LuachZman.LATEST_SHEMA to "gra",
        LuachZman.LATEST_SHACHARIS to "gra",
        LuachZman.LATEST_EATING_CHAMETZ to "gra",
        LuachZman.LATEST_BURNING_CHAMETZ to "gra",
        LuachZman.MIDDAY to "chatzos",
        LuachZman.MINCHA_GEDOLAH to "gra",
        LuachZman.MINCHA_KETANAH to "gra",
        LuachZman.PLAG_HAMINCHA to "gra",
        LuachZman.MIDNIGHT to "chatzos",
        LuachZman.EARLIEST_KIDDUSH_LEVANA to "7-days",
        LuachZman.LATEST_KIDDUSH_LEVANA to "between-moldos",
    ).mapValues { (zman, key) -> listOf(zman.shitos.single { it.key == key }) }
