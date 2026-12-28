package app.fortyseah.luach.ui.model

import app.fortyseah.places.Place
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.ShitaList
import app.fortyseah.zmanim.TZEIS_SHITOS
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.TwilightRule
import app.fortyseah.zmanim.ZmanimPreset
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.library
import app.fortyseah.zmanim.luachBySun
import app.fortyseah.zmanim.tzeisBySun
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/** A zman whose shita is his to choose, and the one it goes by. */
internal class ZmanChoice private constructor(
    /** Null for tzeis, which the calendar counts by. */
    val zman: LuachZman?,
    /** Null while it is off. */
    val chosen: Shita?,
    val canBeOff: Boolean,
    library: ShitaList,
    /** What the presets have for it. */
    ofPresets: List<Shita>,
) {
    /** Whether it comes every day, and so has to say why on a day it does not. */
    val isDaily: Boolean = zman?.occasional != true

    /** The shitos to show first: the usual ones, and whatever a preset goes by. */
    val common: List<Shita> = (library.common + ofPresets).distinct()

    /** The rest of what the library has. */
    val others: List<Shita> = library.all - common.toSet()

    /** When each of [shitos] is on [date] at [place]; one that does not come that day is missing or null. */
    fun times(
        shitos: List<Shita>,
        date: LocalDate,
        place: Place,
        clock: HalachicClock,
    ): Map<Shita, Instant?> =
        if (zman == null) {
            shitos.associateWith { tzeisBySun(it, date, place) }
        } else {
            clock.luachBySun(clock.sunDay(date, place), place, mapOf(zman to shitos)).associate { it.shita to it.at }
        }

    companion object {
        /** The keys of the zmanim he can set that come every day, and before every Shabbos. */
        val DAILY: List<String> = luach(occasional = false) + CalendarTime.entries.map { it.key }

        /** Those of the others. */
        val OCCASIONAL: List<String> = luach(occasional = true)

        /** The keys of the luach times that have more than one shita. */
        private fun luach(occasional: Boolean) =
            LuachZman.entries.filter { it.occasional == occasional && it.library.all.size > 1 }.map(ZmanimTable::key)

        fun of(
            zman: LuachZman,
            chosen: Shita?,
            canBeOff: Boolean,
        ) = ZmanChoice(zman, chosen, canBeOff, zman.library, ZmanimPreset.ALL.mapNotNull { it.shitos[zman] })

        fun ofTzeis(rules: TimeRules) =
            ZmanChoice(
                zman = null,
                (rules.nightfall as TwilightRule.ByShita).shita,
                canBeOff = false,
                TZEIS_SHITOS,
                ZmanimPreset.ALL.map { it.tzeis },
            )
    }
}
