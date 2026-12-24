package app.fortyseah.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.clearAndSetSemantics
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.Ring
import app.fortyseah.engine.facts.Shade
import app.fortyseah.engine.facts.TodayView
import app.fortyseah.engine.facts.Tone
import app.fortyseah.engine.rules.SeparatedBy
import app.fortyseah.ui.calendar.GRID_FONT_SCALE
import app.fortyseah.ui.calendar.Swatch
import app.fortyseah.ui.calendar.TintSwatch
import app.fortyseah.ui.calendar.WeekRow
import app.fortyseah.ui.calendar.Weekdays
import app.fortyseah.ui.calendar.drawHatch
import app.fortyseah.ui.model.DayCell
import app.fortyseah.ui.model.Tint
import app.fortyseah.ui.parts.LinkLine
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.RoundButton
import app.fortyseah.ui.parts.RowsCard
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.parts.plainTerms
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.how_to_colors
import app.fortyseah.ui.res.how_to_colors_note
import app.fortyseah.ui.res.status_day_of_seven
import app.fortyseah.ui.res.status_shailah_pending
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.theme.CapFontScale
import app.fortyseah.ui.theme.Corner
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.today.StatusWord
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

// The pictures on How to's pages, drawn by the app's own pieces from made-up facts, so they follow the language, the
// reading direction and the theme. They are silent to a screen reader: the rows under them say what they show.

/** Today on the third of the seven days: apart, three of the ring's seven parts filled, the mikvah next. */
private val SAMPLE_TODAY =
    TodayView(Action.MIKVAH, Ring.Segments(Tone.SEVEN_DAYS, count = 7, filled = 3), lines = emptyList())

/**
 * Three weeks with every tint: an onah that passed, five days from a sighting to a hefsek, then the seven days,
 * and later a shailah that still waits. No real dates: only the numbers show.
 */
private val SAMPLE_WEEKS: List<List<DayCell>> =
    List(21) { day ->
        val shades =
            when (day) {
                1 -> listOf(Shade(SUNSET, 1f, SeparatedBy.ONAH))
                2 -> listOf(Shade(0f, SUNSET, SeparatedBy.ONAH))
                4 -> listOf(Shade(0.4f, 1f, SeparatedBy.NIDDAH))
                in 5..7 -> listOf(Shade(0f, 1f, SeparatedBy.NIDDAH))
                8 -> listOf(Shade(0f, SUNSET, SeparatedBy.NIDDAH), Shade(SUNSET, 1f, SeparatedBy.SEVEN_DAYS))
                in 9..14 -> listOf(Shade(0f, 1f, SeparatedBy.SEVEN_DAYS))
                15 -> listOf(Shade(0f, SUNSET, SeparatedBy.SEVEN_DAYS))
                else -> emptyList()
            }
        val pending = if (day >= 19) listOf(0f..1f) else emptyList()
        DayCell(LocalDate(2026, 12, 6 + day), inMonth = true, shades, pending, isToday = false)
    }.chunked(7)

/** Where in a square the pictures put sunset. */
private const val SUNSET = 0.7f

/** Today's word, ring and button, and the line under them. */
@Composable
internal fun TodayPicture() =
    RowsCard {
        Column(
            Modifier.fillMaxWidth().padding(vertical = Space.Section).clearAndSetSemantics {},
            Arrangement.spacedBy(Space.Small),
            Alignment.CenterHorizontally,
        ) {
            StatusWord(SAMPLE_TODAY, onWhy = null, onAskRav = {})
            RoundButton(
                SAMPLE_TODAY.action,
                typeName(SAMPLE_TODAY.action.type),
                SAMPLE_TODAY.ring,
                onClick = null,
                diameter = Sizes.PictureRoundButton,
            )
            LinkLine(stringResource(Res.string.status_day_of_seven, "3"), onClick = null, strong = true)
        }
    }

/** Three weeks of the calendar. */
@Composable
internal fun WeeksPicture() =
    RowsCard {
        CapFontScale(GRID_FONT_SCALE) {
            Column(Modifier.clip(RoundedCornerShape(Corner.Card)).clearAndSetSemantics {}) {
                Weekdays()
                SAMPLE_WEEKS.forEach { WeekRow(it, Modifier.padding(horizontal = Space.Tight).height(Sizes.Row)) }
            }
        }
    }

/** A piece of the calendar, then what each color in it means. */
@Composable
internal fun CalendarPicture() {
    WeeksPicture()
    Section(stringResource(Res.string.how_to_colors)) {
        Tint.entries.forEach { tint ->
            ShownRow(
                stringResource(tint.keyName),
                detail = stringResource(textNamed("how_to_tint_${tint.name.lowercase()}")),
                start = { TintSwatch(tint) },
            )
        }
        ShownRow(
            plainTerms(stringResource(Res.string.status_shailah_pending)),
            detail = null,
            start = { HatchSwatch() },
        )
    }
    Note(stringResource(Res.string.how_to_colors_note))
}

/** A swatch of the hatch over a day whose shailah waits. */
@Composable
private fun HatchSwatch() {
    val p = LocalPalette.current
    Swatch { clip(it).drawBehind { drawHatch(p) } }
}
