package app.fortyseah.luach.ui.text

import androidx.compose.runtime.Composable
import app.fortyseah.design.res.tab_today
import app.fortyseah.design.res.tonight
import app.fortyseah.design.text.dateLineOrNull
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.hebrewMonthName
import app.fortyseah.design.text.holidayText
import app.fortyseah.design.text.nightText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.weekdayText
import app.fortyseah.design.text.zmanName
import app.fortyseah.luach.ui.model.how
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.card_from
import app.fortyseah.luach.ui.res.card_next
import app.fortyseah.luach.ui.res.card_over
import app.fortyseah.luach.ui.res.chametz
import app.fortyseah.luach.ui.res.chanukah
import app.fortyseah.luach.ui.res.chanukah_candles
import app.fortyseah.luach.ui.res.chanukah_night
import app.fortyseah.luach.ui.res.erev_shabbos
import app.fortyseah.luach.ui.res.erev_yom_tov
import app.fortyseah.luach.ui.res.fast
import app.fortyseah.luach.ui.res.fast_begins
import app.fortyseah.luach.ui.res.fast_ends
import app.fortyseah.luach.ui.res.fast_ends_at
import app.fortyseah.luach.ui.res.kiddush_levana
import app.fortyseah.luach.ui.res.kiddush_levana_last
import app.fortyseah.luach.ui.res.kiddush_levana_month
import app.fortyseah.luach.ui.res.mevorchim
import app.fortyseah.luach.ui.res.mevorchim_shabbos
import app.fortyseah.luach.ui.res.molad_announced
import app.fortyseah.luach.ui.res.omer
import app.fortyseah.luach.ui.res.omer_count
import app.fortyseah.luach.ui.res.rosh_chodesh
import app.fortyseah.luach.ui.res.this_and_that
import app.fortyseah.luach.ui.res.vesein_tal_umatar
import app.fortyseah.luach.ui.res.vesein_tal_umatar_in
import app.fortyseah.luach.ui.res.vesein_tal_umatar_since
import app.fortyseah.luach.ui.res.vesein_tal_umatar_tonight
import app.fortyseah.luach.ui.res.vesein_tal_umatar_until
import app.fortyseah.places.Place
import app.fortyseah.zmanim.Candles
import app.fortyseah.zmanim.Chametz
import app.fortyseah.zmanim.Chanukah
import app.fortyseah.zmanim.ChanukahLighting
import app.fortyseah.zmanim.Fast
import app.fortyseah.zmanim.KiddushLevana
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Matter
import app.fortyseah.zmanim.NextZman
import app.fortyseah.zmanim.OmerCount
import app.fortyseah.zmanim.ShabbosMevorchim
import app.fortyseah.zmanim.Today
import app.fortyseah.zmanim.VeseinTalUmatar
import app.fortyseah.zmanim.ZmanFact
import app.fortyseah.zmanim.ZmanState
import app.fortyseah.zmanim.ui.model.How
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.res.zmanim_tonight
import app.fortyseah.zmanim.ui.text.agoText
import app.fortyseah.zmanim.ui.text.howText
import app.fortyseah.zmanim.ui.text.leftText
import app.fortyseah.zmanim.ui.text.noTimeText
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** What a card of the banner says of its matter, and the widget of the next zman after it. */
internal class MatterWords(
    val eyebrow: String,
    val title: String,
    /** Its name for a small widget: short, and never one that beside the time would say something else. */
    val short: String,
    /** The one thing to read: a time, or else the words of [figure]; neither where the sun gives no time. */
    val at: Instant? = null,
    val figure: String? = null,
    /** How long until [at], or since it. */
    val chip: String? = null,
    /** The time is over by his shita, and [stillOpen] says until when it is not by another. */
    val isOver: Boolean = false,
    val lines: List<String> = emptyList(),
    val stillOpen: String? = null,
    /** Its name beside the banner's dots. */
    val hint: String = short,
)

@Composable
internal fun matterWords(
    matter: Matter,
    today: Today,
    place: Place,
    chanukah: ChanukahLighting,
): MatterWords {
    val tz = place.timeZone
    return when (matter) {
        is NextZman -> nextWords(matter.zman, tz)
        is Chametz -> chametzWords(matter, today, tz)
        is Fast -> fastWords(matter, today, tz)
        is Candles -> candlesWords(matter, today, tz)
        is Chanukah -> chanukahWords(matter, chanukah)
        is OmerCount -> omerWords(matter)
        is KiddushLevana -> kiddushLevanaWords(matter, tz)
        is VeseinTalUmatar -> veseinTalUmatarWords(matter)
        is ShabbosMevorchim -> mevorchimWords(matter)
    }
}

/** How long until [zman], or since it: "in 42 min", "5 min ago"; null without a time. */
@Composable
internal fun chipText(zman: ZmanFact): String? = chipText(zman.away, zman.state != ZmanState.AHEAD)

/** How long until a time that is so far [away], or since it once it [isPast]. */
@Composable
private fun chipText(
    away: Duration?,
    isPast: Boolean = false,
): String? = away?.let { if (isPast) agoText(it, isShort = true) else leftText(it, isShort = true) }

@Composable
private fun zmanWords(
    eyebrow: String,
    short: String,
    zman: ZmanFact,
    tz: TimeZone,
    line: String? = null,
    hint: String = short,
) = MatterWords(
    eyebrow,
    zmanName(zman.zman.title),
    short,
    at = zman.at,
    chip = chipText(zman),
    isOver = zman.state == ZmanState.CAUTION,
    lines = listOfNotNull(line),
    stillOpen = zman.openBy?.let { openText(it, tz) },
    hint = hint,
)

@Composable
private fun nextWords(
    zman: ZmanFact,
    tz: TimeZone,
): MatterWords {
    val isOver = zman.state == ZmanState.CAUTION
    val shita = zman.shita?.takeIf { zman.hasChoice }
    return zmanWords(
        stringResource(if (isOver) Res.string.card_over else Res.string.card_next),
        shortZmanName(zman.zman.title),
        zman,
        tz,
        if (zman.isReached) shita?.let { howText(How.ByShita(it)) } else noTimeText(zman.sun),
    )
}

/** Of the deadline that is over first, by its own name. The banner alone has both, so its hint is of the two. */
@Composable
private fun chametzWords(
    chametz: Chametz,
    today: Today,
    tz: TimeZone,
): MatterWords {
    val zman = chametz.soonest ?: chametz.deadlines.last().first
    return zmanWords(
        holidayText(today.day).orEmpty(),
        shortZmanName(zman.zman.title),
        zman,
        tz,
        hint = stringResource(Res.string.chametz),
    )
}

@Composable
private fun fastWords(
    fast: Fast,
    today: Today,
    tz: TimeZone,
): MatterWords {
    val (from, until) = fast.span
    val line =
        if (fast.hasBegun) {
            from?.let { stringResource(Res.string.card_from, timeText(it, tz)) }
        } else {
            val dawn = fast.dawn?.let { dateLineText(shortZmanName(LuachZman.DAWN.title), howText(How.ByShita(it))) }
            dateLineOrNull(
                listOfNotNull(dawn, until?.let { stringResource(Res.string.fast_ends_at, timeText(it, tz)) }),
            )
        }
    // Short too, it says which end of the fast the time is.
    val name = stringResource(if (fast.hasBegun) Res.string.fast_ends else Res.string.fast_begins)
    return MatterWords(
        holidayText(fast.day).orEmpty(),
        name,
        name,
        at = fast.at,
        chip = chipText(fast.left),
        lines = listOfNotNull(if (fast.at == null) noTimeText(today.sun) else null, line),
        hint = stringResource(Res.string.fast),
    )
}

@Composable
private fun candlesWords(
    candles: Candles,
    today: Today,
    tz: TimeZone,
): MatterWords {
    val evening =
        when {
            candles.isForShabbos -> stringResource(Res.string.erev_shabbos)
            else -> holidayText(today.day) ?: stringResource(Res.string.erev_yom_tov)
        }
    val (day, at) = candles.ends
    // Of a Shabbos that begins tonight, its end needs no day.
    val isTomorrow = candles.isForShabbos && day.isShabbos
    val ends = at?.let { restEndText(day, restTimeText(it, plainShabbos = isTomorrow, tz)) }
    return zmanWords(evening, shortZmanName(candles.zman.zman.title), candles.zman, tz, ends)
}

@Composable
private fun chanukahWords(
    night: Chanukah,
    lighting: ChanukahLighting,
) = MatterWords(
    stringResource(Res.string.chanukah_night, night.night.toString()),
    stringResource(Res.string.chanukah_candles),
    // "Chanukah" with a time would say when Chanukah begins.
    stringResource(Res.string.chanukah_candles),
    at = night.candles.at,
    chip = chipText(night.away, night.isTimeToLight),
    lines = if (night.candles.at == null) emptyList() else listOf(howText(night.candles.how(lighting))),
    hint = stringResource(Res.string.chanukah),
)

@Composable
private fun omerWords(omer: OmerCount): MatterWords {
    val tonight = omer.tonight?.let { stringResource(ZmanimRes.string.zmanim_tonight, it.day.toString()) }
    return MatterWords(
        stringResource(if (omer.isNight) DesignRes.string.tonight else DesignRes.string.tab_today),
        stringResource(Res.string.omer_count),
        stringResource(Res.string.omer),
        figure = omer.count.day.toString(),
        lines = listOf(dateLineText(listOfNotNull(omerText(omer.count), tonight))),
    )
}

@Composable
private fun kiddushLevanaWords(
    month: KiddushLevana,
    tz: TimeZone,
): MatterWords {
    val name = stringResource(Res.string.kiddush_levana)
    return if (month.isLast) {
        val until = zmanName(LuachZman.LATEST_KIDDUSH_LEVANA.title)
        MatterWords(
            stringResource(Res.string.kiddush_levana_last),
            until,
            until,
            at = month.span.until,
            chip = chipText(month.left),
            hint = name,
        )
    } else {
        MatterWords(
            stringResource(Res.string.kiddush_levana_month),
            name,
            name,
            figure = nightsLeftText(month),
            lines = listOfNotNull(fromText(month, tz), untilText(month, tz)),
        )
    }
}

@Composable
private fun veseinTalUmatarWords(begins: VeseinTalUmatar): MatterWords {
    val name = stringResource(Res.string.vesein_tal_umatar)
    return MatterWords(
        stringResource(Res.string.vesein_tal_umatar_in),
        name,
        name,
        figure =
            if (begins.isTonight) {
                stringResource(Res.string.vesein_tal_umatar_tonight)
            } else {
                stringResource(Res.string.vesein_tal_umatar_since, nightText(begins.evening))
            },
        lines = listOf(stringResource(Res.string.vesein_tal_umatar_until)),
    )
}

@Composable
private fun mevorchimWords(month: ShabbosMevorchim): MatterWords {
    val days = month.roshChodesh.map { weekdayText(it.dayOfWeek) }
    return MatterWords(
        stringResource(Res.string.mevorchim_shabbos),
        stringResource(Res.string.rosh_chodesh, hebrewMonthName(month.month)),
        stringResource(Res.string.mevorchim),
        figure = days.singleOrNull() ?: stringResource(Res.string.this_and_that, days.first(), days.last()),
        lines = listOf(moladText(month.molad), stringResource(Res.string.molad_announced)),
    )
}
