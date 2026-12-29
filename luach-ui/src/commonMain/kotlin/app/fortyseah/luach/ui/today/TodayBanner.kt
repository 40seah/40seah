package app.fortyseah.luach.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import app.fortyseah.design.parts.Banner
import app.fortyseah.design.parts.BannerPadding
import app.fortyseah.design.parts.BannerPage
import app.fortyseah.design.parts.BesideOrUnder
import app.fortyseah.design.parts.OnOneLine
import app.fortyseah.design.parts.PassedBar
import app.fortyseah.design.parts.Pill
import app.fortyseah.design.res.tab_today
import app.fortyseah.design.res.tonight
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.dayMonthText
import app.fortyseah.design.text.hebrewMonthName
import app.fortyseah.design.text.holidayText
import app.fortyseah.design.text.largeTimeText
import app.fortyseah.design.text.nightText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.weekdayText
import app.fortyseah.design.text.weekdayTimeText
import app.fortyseah.design.text.zmanName
import app.fortyseah.design.theme.BannerNumerals
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.OneLine
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.luach.ui.model.SkyOpening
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
import app.fortyseah.luach.ui.res.tile_over
import app.fortyseah.luach.ui.res.vesein_tal_umatar
import app.fortyseah.luach.ui.res.vesein_tal_umatar_in
import app.fortyseah.luach.ui.res.vesein_tal_umatar_since
import app.fortyseah.luach.ui.res.vesein_tal_umatar_tonight
import app.fortyseah.luach.ui.res.vesein_tal_umatar_until
import app.fortyseah.luach.ui.text.fromText
import app.fortyseah.luach.ui.text.moladText
import app.fortyseah.luach.ui.text.nightsLeftText
import app.fortyseah.luach.ui.text.omerText
import app.fortyseah.luach.ui.text.openText
import app.fortyseah.luach.ui.text.restEndText
import app.fortyseah.luach.ui.text.shortZmanName
import app.fortyseah.luach.ui.text.untilText
import app.fortyseah.luach.ui.theme.CAUTION_CHIP
import app.fortyseah.luach.ui.theme.ON_CAUTION_CHIP
import app.fortyseah.luach.ui.theme.SKY
import app.fortyseah.luach.ui.theme.SkyColors
import app.fortyseah.places.Place
import app.fortyseah.zmanim.Arc
import app.fortyseah.zmanim.Candles
import app.fortyseah.zmanim.CardLevel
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
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanFact
import app.fortyseah.zmanim.ZmanState
import app.fortyseah.zmanim.ui.model.How
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.res.zmanim_tonight
import app.fortyseah.zmanim.ui.text.agoText
import app.fortyseah.zmanim.ui.text.howText
import app.fortyseah.zmanim.ui.text.leftText
import app.fortyseah.zmanim.ui.text.noTimeText
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/**
 * The banner of [today]: its cards on the sky of the hour. Each time the app is [opened] it opens on the one that
 * leads. [onShown] hears what names each card he was shown, and [opens] says what a tap on a card's matter opens.
 */
@Composable
internal fun TodayBanner(
    today: Today,
    place: Place,
    chanukah: ChanukahLighting,
    opened: Instant,
    onShown: (String) -> Unit,
    opens: @Composable (Matter) -> Pair<String, () -> Unit>?,
) {
    val sky = SKY.getValue(today.sky)
    val played = rememberSaveable { mutableStateOf<Long?>(null) }
    Banner(
        today.cards.map {
            BannerPage(it.coming, matterName(it.matter), it.level == CardLevel.ANNOUNCED, opens(it.matter))
        },
        today.leader,
        opened,
        listOf(color(sky.top), color(sky.foot)),
        color(sky.ink),
        onShown,
    ) { i, isNaming ->
        val card = remember(today, place, chanukah) { Card(today, place, chanukah, sky) }
        with(card) {
            Column(Modifier.fillMaxSize().padding(BannerPadding)) {
                val matter = today.cards[i].matter
                Words(matter)
                Spacer(Modifier.weight(1f))
                Picture(matter, opened, played, isNaming)
            }
        }
    }
}

/** A card's short name, for the hint beside the dots. */
@Composable
private fun matterName(matter: Matter): String =
    when (matter) {
        is NextZman -> shortZmanName(matter.zman.zman.title)
        is Chametz -> stringResource(Res.string.chametz)
        is Fast -> stringResource(Res.string.fast)
        is Candles -> zmanName(Zman.CANDLE_LIGHTING.title)
        is Chanukah -> stringResource(Res.string.chanukah)
        is OmerCount -> stringResource(Res.string.omer)
        is KiddushLevana -> stringResource(Res.string.kiddush_levana)
        is VeseinTalUmatar -> stringResource(Res.string.vesein_tal_umatar)
        is ShabbosMevorchim -> stringResource(Res.string.mevorchim)
    }

/** What a card of [today] says and draws, in the [sky]'s colors. */
private class Card(
    private val today: Today,
    private val place: Place,
    private val chanukah: ChanukahLighting,
    private val sky: SkyColors,
) {
    private val ink = color(sky.ink)
    private val tz = place.timeZone

    @Composable
    fun ColumnScope.Words(matter: Matter) =
        when (matter) {
            is NextZman -> NextWords(matter)
            is Chametz -> ChametzWords(matter)
            is Fast -> FastWords(matter)
            is Candles -> CandlesWords(matter)
            is Chanukah -> ChanukahWords(matter)
            is OmerCount -> OmerWords(matter)
            is KiddushLevana -> KiddushLevanaWords(matter)
            is VeseinTalUmatar -> VeseinTalUmatarWords(matter)
            is ShabbosMevorchim -> MevorchimWords(matter)
        }

    @Composable
    private fun NextWords(next: NextZman) {
        val zman = next.zman
        val isOver = zman.state == ZmanState.CAUTION
        val words = color(if (isOver) sky.caution else sky.ink)
        Head(
            stringResource(if (isOver) Res.string.card_over else Res.string.card_next),
            zmanName(zman.zman.title),
            words,
        )
        // Only a zman with a time is ever next.
        TimeLine(checkNotNull(zman.at), chipOf(zman), words, isOver)
        val shita = zman.shita?.takeIf { zman.hasChoice }
        when {
            !zman.isReached -> Line(noTimeText(zman.sun))
            shita != null -> Line(howText(How.ByShita(shita)))
        }
        zman.openBy?.let { Line(openText(it, tz), words) }
    }

    /** How long until [zman], or since. */
    @Composable
    private fun chipOf(zman: ZmanFact): String? = chipOf(zman.away, zman.state != ZmanState.AHEAD)

    /** How long until a time that is so far [away], or since it once it [isPast]. */
    @Composable
    private fun chipOf(
        away: Duration?,
        isPast: Boolean = false,
    ): String? = away?.let { if (isPast) agoText(it, isShort = true) else leftText(it, isShort = true) }

    @Composable
    private fun ChametzWords(chametz: Chametz) {
        holidayText(today.day)?.let { Line(it) }
        chametz.deadlines.forEach { (zman, stretch) ->
            val warns = zman.state == ZmanState.CAUTION
            val words = color(if (warns) sky.caution else sky.ink)
            Column(Modifier.padding(top = Space.Medium), Arrangement.spacedBy(Space.Tight)) {
                OneLine(zmanName(zman.zman.title), MaterialTheme.typography.titleSmall, words)
                Figure(
                    AnnotatedString(timeText(checkNotNull(zman.at), tz)),
                    MaterialTheme.typography.headlineMedium,
                    chipOf(zman),
                    words,
                    warns,
                    isOver = zman.state != ZmanState.AHEAD,
                )
                zman.openBy?.let { Line(openText(it, tz), words) } ?: PassedBar(stretch.passed, ink)
            }
        }
    }

    @Composable
    private fun FastWords(fast: Fast) {
        val names = holidayText(fast.day).orEmpty()
        Head(names, stringResource(if (fast.hasBegun) Res.string.fast_ends else Res.string.fast_begins))
        fast.at?.let { TimeLine(it, chipOf(fast.left)) } ?: Line(noTimeText(today.sun))
        val (from, until) = fast.span
        if (fast.hasBegun) {
            from?.let { Line(stringResource(Res.string.card_from, timeText(it, tz))) }
            fast.stretch?.let { PassedBar(it.passed, ink, Modifier.padding(vertical = Space.Tight)) }
        } else {
            val dawn = fast.dawn?.let { dateLineText(shortZmanName(LuachZman.DAWN.title), howText(How.ByShita(it))) }
            val end = until?.let { stringResource(Res.string.fast_ends_at, timeText(it, tz)) }
            listOfNotNull(dawn, end).takeIf { it.isNotEmpty() }?.let { Line(dateLineText(it)) }
        }
    }

    @Composable
    private fun CandlesWords(candles: Candles) {
        val evening =
            when {
                candles.isForShabbos -> stringResource(Res.string.erev_shabbos)
                else -> holidayText(today.day) ?: stringResource(Res.string.erev_yom_tov)
            }
        Head(evening, zmanName(candles.zman.zman.title))
        TimeLine(checkNotNull(candles.zman.at), chipOf(candles.zman))
        val (day, at) = candles.ends
        // Of a Shabbos that begins tonight, its end needs no day.
        val isTomorrow = candles.isForShabbos && day.isShabbos
        at?.let { Line(restEndText(day, if (isTomorrow) timeText(it, tz) else weekdayTimeText(it, tz))) }
    }

    @Composable
    private fun ChanukahWords(night: Chanukah) {
        val name = stringResource(Res.string.chanukah_candles)
        Head(stringResource(Res.string.chanukah_night, night.night.toString()), name)
        val at = night.candles.at ?: return
        TimeLine(at, chipOf(night.away, night.isTimeToLight))
        Line(howText(night.candles.how(chanukah)))
    }

    @Composable
    private fun OmerWords(omer: OmerCount) {
        val now = if (omer.isNight) DesignRes.string.tonight else DesignRes.string.tab_today
        Head(stringResource(now), stringResource(Res.string.omer_count))
        Figure(AnnotatedString(omer.count.day.toString()), BannerNumerals, chip = null)
        val tonight = omer.tonight?.let { stringResource(ZmanimRes.string.zmanim_tonight, it.day.toString()) }
        Line(dateLineText(listOfNotNull(omerText(omer.count), tonight)))
    }

    @Composable
    private fun KiddushLevanaWords(month: KiddushLevana) {
        if (month.isLast) {
            Head(stringResource(Res.string.kiddush_levana_last), zmanName(LuachZman.LATEST_KIDDUSH_LEVANA.title))
            month.span.until?.let { TimeLine(it, chipOf(month.left)) }
            return
        }
        Head(stringResource(Res.string.kiddush_levana_month), stringResource(Res.string.kiddush_levana))
        nightsLeftText(month)?.let { Figure(AnnotatedString(it), MaterialTheme.typography.headlineMedium, chip = null) }
        fromText(month, tz)?.let { Line(it) }
        untilText(month, tz)?.let { Line(it) }
    }

    @Composable
    private fun VeseinTalUmatarWords(begins: VeseinTalUmatar) {
        Head(stringResource(Res.string.vesein_tal_umatar_in), stringResource(Res.string.vesein_tal_umatar))
        val from =
            if (begins.isTonight) {
                stringResource(Res.string.vesein_tal_umatar_tonight)
            } else {
                stringResource(Res.string.vesein_tal_umatar_since, nightText(begins.evening))
            }
        Figure(AnnotatedString(from), MaterialTheme.typography.headlineMedium, chip = null)
        Line(stringResource(Res.string.vesein_tal_umatar_until))
    }

    @Composable
    private fun MevorchimWords(month: ShabbosMevorchim) {
        val name = stringResource(Res.string.rosh_chodesh, hebrewMonthName(month.month))
        Head(stringResource(Res.string.mevorchim_shabbos), name)
        val days = month.roshChodesh.map { weekdayText(it.dayOfWeek) }
        val on = days.singleOrNull() ?: stringResource(Res.string.this_and_that, days.first(), days.last())
        Figure(AnnotatedString(on), MaterialTheme.typography.headlineMedium, chip = null)
        Line(moladText(month.molad))
        Line(stringResource(Res.string.molad_announced))
    }

    /** What is at the foot of the card: a picture of its own, or the day's arc. */
    @Composable
    fun Picture(
        matter: Matter,
        opened: Instant,
        played: MutableState<Long?>,
        isNaming: Boolean,
    ) {
        when (matter) {
            // Its two bars are its picture.
            is Chametz -> {}

            is KiddushLevana -> {
                BannerPicture(dates(matter.nights), ink, isNaming) {
                    drawNights(matter.nights.map { it.second }, matter.tonight, ink, it)
                }
            }

            is ShabbosMevorchim -> {
                BannerPicture(dates(matter.moons), ink, isNaming) {
                    drawToRoshChodesh(matter.moons.map { it.second }, matter.moladDay, ink, it)
                }
            }

            is Chanukah -> {
                BannerPicture(null, ink, isNaming) { drawMenorah(matter.night, matter.isTimeToLight, ink) }
            }

            else -> {
                today.arc?.let {
                    val begins = (matter as? Fast)?.takeIf { fast -> !fast.hasBegun }?.at
                    DayPicture(it, begins, skyOpening(opened, played), isNaming)
                }
            }
        }
    }

    /** The arc of the day or the night, with a gold ring where a fast [begins]. */
    @Composable
    private fun DayPicture(
        arc: Arc,
        begins: Instant?,
        opening: () -> SkyOpening,
        isNaming: Boolean,
    ) {
        val ring = begins?.let(arc.stretch::placeOf)?.takeIf { it in 0f..1f }
        BannerPicture(timeText(arc.stretch.from, tz) to timeText(arc.stretch.until, tz), ink, isNaming) {
            drawArc(arc, opening(), ring, sky, it)
        }
    }

    @Composable
    private fun dates(days: List<Pair<LocalDate, Float>>) =
        dayMonthText(days.first().first) to dayMonthText(days.last().first)

    @Composable
    private fun Head(
        eyebrow: String,
        title: String,
        ink: Color = this.ink,
    ) {
        Line(eyebrow, ink)
        OneLine(title, MaterialTheme.typography.headlineSmall, ink)
    }

    @Composable
    private fun Line(
        text: String,
        ink: Color = this.ink,
    ) = OneLine(text, MaterialTheme.typography.labelMedium, ink)

    @Composable
    private fun TimeLine(
        at: Instant,
        chip: String?,
        ink: Color = this.ink,
        warns: Boolean = false,
    ) = Figure(largeTimeText(at, tz), BannerNumerals, chip, ink, warns, isOver = warns)

    /**
     * The one thing to read on a card, struck through if it [isOver], and the time left beside it, or under it where the
     * two do not fit.
     */
    @Composable
    private fun Figure(
        text: AnnotatedString,
        style: TextStyle,
        chip: String?,
        ink: Color = this.ink,
        warns: Boolean = false,
        isOver: Boolean = false,
    ) {
        val struck = style.copy(textDecoration = TextDecoration.LineThrough.takeIf { isOver })
        val figure = @Composable { modifier: Modifier -> OneLine(text, struck, ink, modifier) }
        if (chip == null) return figure(Modifier)
        val apart = Modifier.padding(bottom = Space.Tight)
        BesideOrUnder(apart, trailing = { TimeChip(chip, warns) }) { figure(OnOneLine) }
    }

    @Composable
    private fun TimeChip(
        text: String,
        warns: Boolean,
    ) = Pill(
        text,
        color(if (warns) CAUTION_CHIP else sky.chip),
        color(if (warns) ON_CAUTION_CHIP else sky.ink),
        if (warns) LineIcon.WARNING to stringResource(Res.string.tile_over) else null,
        isLarge = true,
    )
}
