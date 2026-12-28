package app.fortyseah.luach.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import app.fortyseah.design.parts.Banner
import app.fortyseah.design.parts.BannerPadding
import app.fortyseah.design.parts.BannerPage
import app.fortyseah.design.parts.PassedBar
import app.fortyseah.design.res.tab_today
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.dateTimeText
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
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.OneLine
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.luach.ui.model.how
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.card_ago
import app.fortyseah.luach.ui.res.card_from
import app.fortyseah.luach.ui.res.card_next
import app.fortyseah.luach.ui.res.card_tonight
import app.fortyseah.luach.ui.res.card_until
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
import app.fortyseah.luach.ui.res.kiddush_levana_nights
import app.fortyseah.luach.ui.res.mevorchim
import app.fortyseah.luach.ui.res.mevorchim_shabbos
import app.fortyseah.luach.ui.res.molad_announced
import app.fortyseah.luach.ui.res.omer
import app.fortyseah.luach.ui.res.omer_count
import app.fortyseah.luach.ui.res.rosh_chodesh
import app.fortyseah.luach.ui.res.shabbos_ends
import app.fortyseah.luach.ui.res.this_and_that
import app.fortyseah.luach.ui.res.vesein_tal_umatar
import app.fortyseah.luach.ui.res.vesein_tal_umatar_in
import app.fortyseah.luach.ui.res.vesein_tal_umatar_since
import app.fortyseah.luach.ui.res.vesein_tal_umatar_tonight
import app.fortyseah.luach.ui.res.vesein_tal_umatar_until
import app.fortyseah.luach.ui.res.yom_tov_ends
import app.fortyseah.luach.ui.text.moladText
import app.fortyseah.luach.ui.text.omerText
import app.fortyseah.luach.ui.text.shortZmanName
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
import app.fortyseah.zmanim.ZmanState
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.res.time_left_in
import app.fortyseah.zmanim.ui.res.time_passed_now
import app.fortyseah.zmanim.ui.res.zmanim_tonight
import app.fortyseah.zmanim.ui.text.howText
import app.fortyseah.zmanim.ui.text.shitaText
import app.fortyseah.zmanim.ui.text.timeLeftText
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/**
 * The banner of [today]: its cards on the sky of the hour. Each time the app is [opened] it opens on the one that leads.
 * [onShown] hears what names each card he was shown, and [opens] says what a tap on a card's matter opens.
 */
@Composable
internal fun TodayBanner(
    today: Today,
    place: Place,
    chanukah: ChanukahLighting,
    opened: Any?,
    onShown: (String) -> Unit,
    opens: @Composable (Matter) -> Pair<String, () -> Unit>?,
) {
    val sky = SKY.getValue(today.sky)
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
                Picture(matter, opened, isNaming)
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
        Head(stringResource(Res.string.card_next), zmanName(zman.zman.title), words)
        val chip = zman.away?.let { if (isOver) goneText(it) else leftText(it) }
        // Only a zman with a time is ever next.
        TimeLine(checkNotNull(zman.at), chip, words, isOver)
        val hasShitos = (zman.zman as? LuachZman)?.only == null
        zman.shita?.takeIf { hasShitos }?.let { Line(shitaText(it)) }
    }

    @Composable
    private fun ChametzWords(chametz: Chametz) {
        holidayText(today.day)?.let { Eyebrow(it) }
        chametz.deadlines.forEach { (zman, stretch) ->
            val isOver = zman.state != ZmanState.AHEAD
            val at = checkNotNull(zman.at)
            Column(Modifier.padding(top = Space.Medium), Arrangement.spacedBy(Space.Tight)) {
                OneLine(zmanName(zman.zman.title), MaterialTheme.typography.titleSmall, ink)
                Figure(
                    largeTimeText(at, tz, SpanStyle(fontSize = MaterialTheme.typography.labelLarge.fontSize)),
                    MaterialTheme.typography.headlineMedium.copy(
                        textDecoration = if (isOver) TextDecoration.LineThrough else null,
                    ),
                    zman.away?.let { if (isOver) goneText(it) else leftText(it) },
                )
                PassedBar(stretch.passed, ink)
            }
        }
    }

    @Composable
    private fun FastWords(fast: Fast) {
        val names = holidayText(fast.day).orEmpty()
        Head(names, stringResource(if (fast.hasBegun) Res.string.fast_ends else Res.string.fast_begins))
        TimeLine(fast.at, leftText(fast.left))
        val (from, until) = fast.span
        if (fast.hasBegun) {
            from?.let { Line(stringResource(Res.string.card_from, timeText(it, tz))) }
            fast.stretch?.let { PassedBar(it.passed, ink, Modifier.padding(vertical = Space.Tight)) }
        } else {
            val dawn = fast.dawn?.let { dateLineText(shortZmanName(LuachZman.DAWN.title), shitaText(it)) }
            val end = until?.let { stringResource(Res.string.fast_ends_at, timeText(it, tz)) }
            listOfNotNull(dawn, end).takeIf { it.isNotEmpty() }?.let { Line(dateLineText(it)) }
        }
    }

    @Composable
    private fun CandlesWords(candles: Candles) {
        val isFriday = today.day.date.dayOfWeek == DayOfWeek.FRIDAY
        val evening =
            if (isFriday) null else holidayText(today.day) ?: stringResource(Res.string.erev_yom_tov)
        Head(evening ?: stringResource(Res.string.erev_shabbos), zmanName(candles.zman.zman.title))
        TimeLine(checkNotNull(candles.zman.at), candles.zman.away?.let { leftText(it) })
        candles.endsAt?.let {
            Line(
                if (candles.ends.isShabbos) {
                    stringResource(Res.string.shabbos_ends, timeText(it, tz))
                } else {
                    stringResource(Res.string.yom_tov_ends, weekdayTimeText(it, tz))
                },
            )
        }
    }

    @Composable
    private fun ChanukahWords(night: Chanukah) {
        val name = stringResource(Res.string.chanukah_candles)
        Head(stringResource(Res.string.chanukah_night, night.night.toString()), name)
        val at = night.candles.at ?: return
        TimeLine(at, night.away?.let { if (night.isTimeToLight) goneText(it) else leftText(it) })
        Line(howText(night.candles.how(chanukah)))
    }

    @Composable
    private fun OmerWords(omer: OmerCount) {
        val now = if (omer.isNight) Res.string.card_tonight else DesignRes.string.tab_today
        Head(stringResource(now), stringResource(Res.string.omer_count))
        Figure(AnnotatedString(omer.count.day.toString()), BannerNumerals, chip = null)
        val tonight = omer.tonight?.let { stringResource(ZmanimRes.string.zmanim_tonight, it.day.toString()) }
        Line(dateLineText(listOfNotNull(omerText(omer.count), tonight)))
    }

    @Composable
    private fun KiddushLevanaWords(month: KiddushLevana) {
        val until = month.span.until
        val name = stringResource(Res.string.kiddush_levana)
        if (month.isLast) {
            Head(stringResource(Res.string.kiddush_levana_last), name)
            until?.let { TimeLine(it, month.left?.let { left -> leftText(left) }) }
            return
        }
        Head(stringResource(Res.string.kiddush_levana_month), name)
        val nights = month.nightsLeft ?: return
        val some = pluralStringResource(Res.plurals.kiddush_levana_nights, nights, nights.toString())
        Figure(AnnotatedString(some), MaterialTheme.typography.headlineMedium, chip = null)
        month.span.from?.let { Line(stringResource(Res.string.card_from, dateTimeText(it, tz))) }
        until?.let { Line(stringResource(Res.string.card_until, dateTimeText(it, tz))) }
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
        val on =
            if (days.size >
                1
            ) {
                stringResource(Res.string.this_and_that, days.first(), days.last())
            } else {
                days.first()
            }
        Figure(AnnotatedString(on), MaterialTheme.typography.headlineMedium, chip = null)
        Line(moladText(month.molad))
        Line(stringResource(Res.string.molad_announced))
    }

    /** What is at the foot of the card: a picture of its own, or the day's arc. */
    @Composable
    fun Picture(
        matter: Matter,
        opened: Any?,
        isNaming: Boolean,
    ) {
        when (matter) {
            // Its two bars are its picture.
            is Chametz -> {
                Unit
            }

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
                    DayPicture(it, (matter as? Fast)?.takeIf { fast -> !fast.hasBegun }?.at, opened, isNaming)
                }
            }
        }
    }

    /** The arc of the day or the night, with a gold ring where a fast [begins]. */
    @Composable
    private fun DayPicture(
        arc: Arc,
        begins: Instant?,
        opened: Any?,
        isNaming: Boolean,
    ) {
        val now = travelled(arc.stretch.passed, opened)
        val ring = begins?.let(arc.stretch::placeOf)?.takeIf { it in 0f..1f }
        BannerPicture(timeText(arc.stretch.from, tz) to timeText(arc.stretch.until, tz), ink, isNaming) {
            drawArc(arc, now(), ring, sky, it)
        }
    }

    @Composable
    private fun dates(days: List<Pair<LocalDate, Float>>) =
        dayMonthText(days.first().first) to dayMonthText(days.last().first)

    @Composable
    private fun Eyebrow(
        text: String,
        ink: Color = this.ink,
    ) = OneLine(text, MaterialTheme.typography.labelMedium, ink)

    @Composable
    private fun Head(
        eyebrow: String,
        title: String,
        ink: Color = this.ink,
    ) {
        Eyebrow(eyebrow, ink)
        OneLine(title, MaterialTheme.typography.headlineSmall, ink)
    }

    @Composable
    private fun Line(text: String) = OneLine(text, MaterialTheme.typography.labelMedium, ink)

    @Composable
    private fun TimeLine(
        at: Instant,
        chip: String?,
        ink: Color = this.ink,
        warns: Boolean = false,
    ) {
        val mark = SpanStyle(fontSize = MaterialTheme.typography.titleLarge.fontSize)
        Figure(largeTimeText(at, tz, mark), BannerNumerals, chip, ink, warns)
    }

    /** The one thing to read on a card, and the time left beside it. */
    @Composable
    private fun Figure(
        text: AnnotatedString,
        style: TextStyle,
        chip: String?,
        ink: Color = this.ink,
        warns: Boolean = false,
    ) = Row(
        horizontalArrangement = Arrangement.spacedBy(Space.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OneLine(text, style, ink, Modifier.weight(1f))
        if (chip != null) TimeChip(chip, warns)
    }

    @Composable
    private fun TimeChip(
        text: String,
        warns: Boolean,
    ) {
        val on = color(if (warns) ON_CAUTION_CHIP else sky.ink)
        Row(
            Modifier
                .background(color(if (warns) CAUTION_CHIP else sky.chip), CircleShape)
                .padding(horizontal = Space.Medium, vertical = Space.Tight),
            Arrangement.spacedBy(Space.Tight),
            Alignment.CenterVertically,
        ) {
            if (warns) LineIconView(LineIcon.WARNING, on, size = Sizes.InlineIcon)
            OneLine(text, MaterialTheme.typography.labelMedium, on)
        }
    }
}

@Composable
private fun leftText(left: Duration): String =
    stringResource(ZmanimRes.string.time_left_in, timeLeftText(left, isShort = true))

/** "26 min ago". */
@Composable
private fun goneText(since: Duration): String =
    if (since < 1.minutes) {
        stringResource(ZmanimRes.string.time_passed_now)
    } else {
        stringResource(Res.string.card_ago, timeLeftText(since, isShort = true))
    }
