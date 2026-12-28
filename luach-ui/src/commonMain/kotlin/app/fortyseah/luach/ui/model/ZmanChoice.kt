package app.fortyseah.luach.ui.model

import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.DayZman
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.allShitos
import app.fortyseah.zmanim.common

/** A zman whose shita is his to choose, tzeis or a luach time, and the one it goes by. */
internal class ZmanChoice(
    val zman: DayZman,
    /** Null while it is off. */
    val chosen: Shita?,
    val canBeOff: Boolean,
) {
    /** The shitos to show first. */
    val common: List<Shita> = zman.common

    /** The rest of what the library has. */
    val others: List<Shita> = zman.allShitos - common.toSet()

    companion object {
        /** The keys of the zmanim he can set that come every day, and before every Shabbos. */
        val DAILY: List<String> = luach(occasional = false) + CalendarTime.entries.map { it.key }

        /** Those of the others. */
        val OCCASIONAL: List<String> = luach(occasional = true)

        /** The keys of the luach times that have more than one shita. */
        private fun luach(occasional: Boolean) =
            LuachZman.entries.filter { it.isOccasional == occasional && it.allShitos.size > 1 }.map(ZmanimTable::key)
    }
}
