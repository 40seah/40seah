package app.fortyseah.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.clearAndSetSemantics
import app.fortyseah.calendar.ui.GRID_FONT_SCALE
import app.fortyseah.calendar.ui.Weekdays
import app.fortyseah.calendar.ui.Weeks
import app.fortyseah.calendar.ui.model.CalendarView
import app.fortyseah.calendar.ui.model.DayCell
import app.fortyseah.calendar.ui.model.HolidayLevel
import app.fortyseah.design.model.Palette
import app.fortyseah.design.parts.LinkLine
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.RowsCard
import app.fortyseah.design.parts.Section
import app.fortyseah.design.theme.CapFontScale
import app.fortyseah.design.theme.Corner
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.engine.Engine
import app.fortyseah.engine.facts.DayTints
import app.fortyseah.engine.facts.Snapshot
import app.fortyseah.engine.facts.TodayView
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.ui.MadeUp
import app.fortyseah.ui.calendar.Swatch
import app.fortyseah.ui.calendar.TintSwatch
import app.fortyseah.ui.calendar.drawHatch
import app.fortyseah.ui.calendar.drawNotClean
import app.fortyseah.ui.calendar.rememberTints
import app.fortyseah.ui.calendar.tintName
import app.fortyseah.ui.model.Tint
import app.fortyseah.ui.model.tintedGrid
import app.fortyseah.ui.parts.RoundButton
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.how_to_bedikah_ring
import app.fortyseah.ui.res.how_to_colors
import app.fortyseah.ui.res.how_to_colors_note
import app.fortyseah.ui.res.how_to_shailah_hatch
import app.fortyseah.ui.text.statusText
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.today.StatusWord
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

// The pictures on How to's pages: the app's own pieces, drawn from what the engine says of made-up entries. They are
// silent to a screen reader, as the rows under them say what they show.

/**
 * The made-up entries: a cycle whose onah has passed, one with its hefsek three days late after a bedikah that was not
 * clean, and a shailah.
 */
private val MADE_UP: List<Entry> =
    listOf(
        EntryType.SIGHTING to LocalDate(2027, 4, 12),
        EntryType.HEFSEK to LocalDate(2027, 4, 16),
        EntryType.MIKVAH to LocalDate(2027, 4, 23),
        EntryType.SIGHTING to LocalDate(2027, 5, 13),
        EntryType.HEFSEK to LocalDate(2027, 5, 20),
        EntryType.MIKVAH to LocalDate(2027, 5, 27),
        EntryType.SHAILAH to LocalDate(2027, 5, 28),
    ).map { (type, date) ->
        val time = if (type == EntryType.MIKVAH) LocalTime(22, 0) else MadeUp.AFTERNOON
        Entry("$type $date", type, MadeUp.at(date, time), MadeUp.CITY)
    } +
        Entry(
            "not clean",
            EntryType.SHAILAH,
            MadeUp.at(LocalDate(2027, 5, 18), MadeUp.AFTERNOON),
            MadeUp.CITY,
            aboutBedikah = true,
            outcome = ShailahOutcome.NIDDAH,
        )

/** What the engine says on the afternoon of [date], by the entries until then. */
private fun madeUpOn(date: LocalDate): Snapshot {
    val now = MadeUp.at(date, MadeUp.AFTERNOON)
    return Engine.snapshot(MADE_UP.filter { it.at <= now }, Presets.of(PresetId.CHASSIDISH), MadeUp.CITY, now)
}

/** Three weeks with every color: an onah, the days from a sighting to the mikvah, then a shailah that waits. */
internal fun madeUpWeeks(): List<List<DayCell<DayTints>>> {
    // From the day after them, so none is circled as today, which the key under them does not name.
    val shown = madeUpOn(LocalDate(2027, 5, 30))
    val days = LocalDate(2027, 5, 9)..LocalDate(2027, 5, 29)
    return tintedGrid(days, shown).weeks
}

/** The third of the seven days: apart, three of the ring's parts filled, the mikvah next. */
internal fun madeUpToday(): TodayView = madeUpOn(LocalDate(2027, 5, 23)).today.view

/** Today's word, ring and button, and the line under them. */
@Composable
internal fun TodayPicture() {
    val today = remember { madeUpToday() }
    RowsCard {
        Column(
            Modifier.fillMaxWidth().padding(vertical = Space.Section).clearAndSetSemantics {},
            Arrangement.spacedBy(Space.Small),
            Alignment.CenterHorizontally,
        ) {
            StatusWord(today, onWhy = null, onAskRav = {})
            RoundButton(
                today.action,
                typeName(today.action.type),
                today.ring,
                onClick = null,
                diameter = Sizes.PictureRoundButton,
            )
            LinkLine(statusText(today.lines.first(), MadeUp.CITY), onClick = null, strong = true)
        }
    }
}

/** Three weeks of the calendar. */
@Composable
internal fun WeeksPicture() {
    val weeks = remember { madeUpWeeks() }
    val tints = rememberTints()
    RowsCard {
        CapFontScale(GRID_FONT_SCALE) {
            Column(Modifier.clip(RoundedCornerShape(Corner.Card)).clearAndSetSemantics {}) {
                Weekdays()
                Weeks(
                    weeks,
                    CalendarView(holidays = HolidayLevel.OFF),
                    Modifier.height(Sizes.Row * weeks.size),
                    behind = tints,
                )
            }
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
                tintName(tint),
                detail = stringResource(textNamed("how_to_tint_${tint.name.lowercase()}")),
                start = { TintSwatch(tint) },
            )
        }
        ShownRow(
            stringResource(Res.string.how_to_shailah_hatch),
            detail = null,
            start = { DrawnSwatch { drawHatch(it) } },
        )
        ShownRow(
            stringResource(Res.string.how_to_bedikah_ring),
            detail = null,
            start = { DrawnSwatch { drawNotClean(it, center) } },
        )
    }
    Note(stringResource(Res.string.how_to_colors_note))
}

/** A swatch of what is drawn over a day's tints. */
@Composable
private fun DrawnSwatch(draw: DrawScope.(Palette) -> Unit) {
    val p = LocalPalette.current
    Swatch { clip(it).drawBehind { draw(p) } }
}
