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
import app.fortyseah.design.res.tonight
import app.fortyseah.design.text.dayMonthText
import app.fortyseah.design.text.holidayText
import app.fortyseah.design.text.largeTimeText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.zmanName
import app.fortyseah.design.theme.BannerNumerals
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.OneLine
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.luach.ui.model.SkyOpening
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.chametz
import app.fortyseah.luach.ui.res.chanukah
import app.fortyseah.luach.ui.res.fast
import app.fortyseah.luach.ui.res.tile_over
import app.fortyseah.luach.ui.text.chipText
import app.fortyseah.luach.ui.text.matterWords
import app.fortyseah.luach.ui.text.openText
import app.fortyseah.luach.ui.theme.SKY
import app.fortyseah.luach.ui.theme.SkyColors
import app.fortyseah.places.Place
import app.fortyseah.zmanim.Arc
import app.fortyseah.zmanim.CardLevel
import app.fortyseah.zmanim.Chametz
import app.fortyseah.zmanim.Chanukah
import app.fortyseah.zmanim.ChanukahLighting
import app.fortyseah.zmanim.Fast
import app.fortyseah.zmanim.KiddushLevana
import app.fortyseah.zmanim.Matter
import app.fortyseah.zmanim.OmerCount
import app.fortyseah.zmanim.ShabbosMevorchim
import app.fortyseah.zmanim.Today
import app.fortyseah.zmanim.ZmanState
import app.fortyseah.zmanim.ui.model.title
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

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
            val name = matterWords(it.matter, today, place, chanukah).short
            BannerPage(it.coming, name, it.level == CardLevel.ANNOUNCED, opens(it.matter))
        },
        today.leader,
        opened,
        sky.ground,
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
    fun ColumnScope.Words(matter: Matter) {
        if (matter is Chametz) return ChametzWords(matter)
        val words = matterWords(matter, today, place, chanukah)
        val ink = color(sky.inks(words.isOver).text)
        Line(words.eyebrow, ink)
        OneLine(words.title, MaterialTheme.typography.headlineSmall, ink)
        words.at?.let { Figure(largeTimeText(it, tz), BannerNumerals, words.chip, ink, words.isOver, words.isOver) }
        words.figure?.let {
            val style = if (matter is OmerCount) BannerNumerals else MaterialTheme.typography.headlineMedium
            Figure(AnnotatedString(it), style, chip = null)
        }
        words.lines.forEach { Line(it) }
        words.stillOpen?.let { Line(it, ink) }
        (matter as? Fast)?.stretch?.let { PassedBar(it.passed, ink, Modifier.padding(vertical = Space.Tight)) }
    }

    @Composable
    private fun ChametzWords(chametz: Chametz) {
        holidayText(today.day)?.let { Line(it) }
        chametz.deadlines.forEach { (zman, stretch) ->
            val warns = zman.state == ZmanState.CAUTION
            val words = color(sky.inks(warns).text)
            Column(Modifier.padding(top = Space.Medium), Arrangement.spacedBy(Space.Tight)) {
                OneLine(zmanName(zman.zman.title), MaterialTheme.typography.titleSmall, words)
                Figure(
                    AnnotatedString(timeText(checkNotNull(zman.at), tz)),
                    MaterialTheme.typography.headlineMedium,
                    chipText(zman),
                    words,
                    warns,
                    isOver = zman.state != ZmanState.AHEAD,
                )
                zman.openBy?.let { Line(openText(it, tz), words) } ?: PassedBar(stretch.passed, ink)
            }
        }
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
    private fun Line(
        text: String,
        ink: Color = this.ink,
    ) = OneLine(text, MaterialTheme.typography.labelMedium, ink)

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
    ) {
        val ink = sky.inks(warns)
        Pill(
            text,
            color(ink.chip),
            color(ink.onChip),
            if (warns) LineIcon.WARNING to stringResource(Res.string.tile_over) else null,
            isLarge = true,
        )
    }
}
