package app.fortyseah.zmanim.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.fortyseah.design.parts.BottomSheet
import app.fortyseah.design.parts.FoldedRows
import app.fortyseah.design.parts.IconToggle
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.RowsCard
import app.fortyseah.design.parts.SkippedRows
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.zmanName
import app.fortyseah.design.theme.Corner
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.color
import app.fortyseah.places.Place
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.ShitaTime
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.ZmanSheet
import app.fortyseah.zmanim.ZmanState
import app.fortyseah.zmanim.ui.model.howOf
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.hide
import app.fortyseah.zmanim.ui.res.show
import app.fortyseah.zmanim.ui.res.time_left_in
import app.fortyseah.zmanim.ui.res.zman_all_shitos
import app.fortyseah.zmanim.ui.res.zman_earlier_shitos
import app.fortyseah.zmanim.ui.res.zman_earlier_than_yesterday
import app.fortyseah.zmanim.ui.res.zman_later_than_yesterday
import app.fortyseah.zmanim.ui.res.zman_none
import app.fortyseah.zmanim.ui.res.zman_passed_shitos
import app.fortyseah.zmanim.ui.res.zman_yours
import app.fortyseah.zmanim.ui.text.aboutText
import app.fortyseah.zmanim.ui.text.awayText
import app.fortyseah.zmanim.ui.text.howText
import app.fortyseah.zmanim.ui.text.shitaText
import app.fortyseah.zmanim.ui.text.timeLeftText
import app.fortyseah.zmanim.ui.text.timeNote
import app.fortyseah.zmanim.ui.text.warningText
import org.jetbrains.compose.resources.stringResource
import kotlin.math.absoluteValue
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * A tapped zman: what it is, and its shitos on the day of [sheet] at [place], built around his own (ADR 0139). [options]
 * are what else the app lets him set about it.
 */
@Composable
fun ZmanSheetPage(
    sheet: ZmanSheet,
    place: Place,
    rules: TimeRules,
    onClose: () -> Unit,
    options: @Composable () -> Unit = {},
) = BottomSheet(onClose, zmanName(sheet.mine.zman.title)) {
    val zman = sheet.mine.zman
    Note(dateLineText(listOfNotNull(shortDateText(sheet.mine.date), sheet.mine.change?.let { changeText(it) })))
    if (zman is LuachZman && zman.only == null) Note(aboutText(zman))
    RowsCard { Shitos(sheet, place, rules) }
    options()
}

/** "2 min later than yesterday"; null for a time that did not move. */
@Composable
private fun changeText(change: Duration): String? {
    val by = timeLeftText(change.absoluteValue)
    return when {
        change.isPositive() -> stringResource(Res.string.zman_later_than_yesterday, by)
        change.isNegative() -> stringResource(Res.string.zman_earlier_than_yesterday, by)
        else -> null
    }
}

/** His shita, under those before it once he opens them, then the ones after it, and the rest folded. */
@Composable
private fun Shitos(
    sheet: ZmanSheet,
    place: Place,
    rules: TimeRules,
) {
    var earlier by rememberSaveable { mutableStateOf(false) }
    if (earlier) sheet.earlier.forEach { ShitaRow(it, place) }
    HisRow(sheet, place, rules, earlier) { earlier = it }
    if (sheet.passed.isNotEmpty()) {
        SkippedRows(stringResource(Res.string.zman_passed_shitos, sheet.passed.size.toString())) {
            sheet.passed.forEach { ShitaRow(it, place) }
        }
    }
    sheet.later.forEachIndexed { i, time -> ShitaRow(time, place, isNext = i == 0 && sheet.canStillMakeIt) }
    if (sheet.others.isNotEmpty()) {
        FoldedRows(
            stringResource(Res.string.zman_all_shitos, sheet.others.size.toString()),
            stringResource(Res.string.show),
            stringResource(Res.string.hide),
        ) { sheet.others.forEach { ShitaRow(it, place) } }
    }
}

/** His own, framed, with the arrow that opens the [ZmanSheet.earlier] ones. */
@Composable
private fun HisRow(
    sheet: ZmanSheet,
    place: Place,
    rules: TimeRules,
    earlier: Boolean,
    onEarlier: (Boolean) -> Unit,
) {
    val mine = sheet.mine
    val shita = mine.shita
    val how = howOf(mine.zman, shita, rules)
    // One of several is named as they are; a zman with a single way says how it is found.
    val label =
        when {
            shita != null && how != null -> shitaText(shita)
            how != null -> howText(how)
            else -> zmanName(mine.zman.title)
        }
    ListRow(
        label,
        Modifier.border(Sizes.Outline, color(LocalPalette.current.accent), RoundedCornerShape(Corner.Card)),
        detail = awayText(mine) ?: timeNote(mine.at, mine.date, place, mine.sun),
        value = valueText(mine.at, place),
        strong = true,
        mark = stringResource(Res.string.zman_yours).takeIf { shita != null && how != null },
        isOver = mine.at != null && mine.state != ZmanState.AHEAD,
    ) {
        if (sheet.earlier.isNotEmpty()) {
            IconToggle(LineIcon.UP, stringResource(Res.string.zman_earlier_shitos), earlier, onEarlier)
        }
    }
}

@Composable
private fun ShitaRow(
    time: ShitaTime,
    place: Place,
    isNext: Boolean = false,
) = ListRow(
    shitaText(time.shita),
    detail = warningText(time.shita.warning),
    value = valueText(time.at, place),
    strong = isNext,
    mark = if (isNext) time.away?.let { stringResource(Res.string.time_left_in, timeLeftText(it)) } else null,
    isOver = time.hasPassed,
)

@Composable
private fun valueText(
    at: Instant?,
    place: Place,
): String = at?.let { timeText(it, place.timeZone) } ?: stringResource(Res.string.zman_none)
