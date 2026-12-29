package app.fortyseah.zmanim

import io.github.jewnix.limudim.DailyLearningEvent
import io.github.jewnix.limudim.DailyRambam3Event
import io.github.jewnix.limudim.DailyRambamEvent
import io.github.jewnix.limudim.DirshuAmudYomiEvent
import io.github.jewnix.limudim.Locale
import io.github.jewnix.limudim.MishnaYomiEvent
import io.github.jewnix.limudim.MishnaYomiIndex
import io.github.jewnix.limudim.dailyRambam1
import io.github.jewnix.limudim.dailyRambam3
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishCalendar
import kotlinx.datetime.LocalDate

/**
 * What many learn together, a piece a day, each a tile: [CalendarDay.reading] has the day's. The dapim are
 * KosherKotlin's, which says "No Daf Today" of the Yerushalmi on Yom Kippur and Tisha B'Av; the rest limudim's (ADR 0155).
 */
enum class Limud(
    override val key: String,
    /** The name of a day's piece, in English or in Hebrew. Before its cycle began it is null or throws. */
    internal val pieceOf: (day: JewishCalendar, inHebrew: Boolean) -> String?,
) : Tile {
    DAF_YOMI_BAVLI(
        "daf-yomi-bavli",
        { day, inHebrew -> day.dafYomiBavli?.let(libraryText(inHebrew)::formatDafYomiBavli) },
    ),
    DAF_YOMI_YERUSHALMI(
        "daf-yomi-yerushalmi",
        { day, inHebrew -> libraryText(inHebrew).formatDafYomiYerushalmi(day.dafYomiYerushalmi) },
    ),

    /** Dirshu's, an amud of the Bavli. */
    AMUD_YOMI("amud-yomi", limudims(::DirshuAmudYomiEvent)),
    MISHNA_YOMIS("mishna-yomis", limudims { MishnaYomiEvent(it, MISHNAYOS.lookup(it)) }),
    RAMBAM_ONE_PEREK("rambam-1", limudims { DailyRambamEvent(it, dailyRambam1(it)) }),
    RAMBAM_THREE_PERAKIM("rambam-3", limudims { DailyRambam3Event(it, dailyRambam3(it)) }),
}

private fun limudims(event: (LocalDate) -> DailyLearningEvent): (JewishCalendar, Boolean) -> String? =
    { day, inHebrew -> event(day.gregorianLocalDate).renderBrief(if (inHebrew) Locale.HE else Locale.ASHKENAZI) }

/** The whole Mishna by its days, made once and only for who learns it. */
private val MISHNAYOS by lazy { MishnaYomiIndex() }
