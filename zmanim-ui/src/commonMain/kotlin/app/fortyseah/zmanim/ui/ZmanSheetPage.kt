package app.fortyseah.zmanim.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import app.fortyseah.design.parts.BottomSheet
import app.fortyseah.design.parts.FoldedRows
import app.fortyseah.design.parts.IconToggle
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.RowsCard
import app.fortyseah.design.parts.SkippedRows
import app.fortyseah.design.text.dateLineOrNull
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.zmanName
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.places.Place
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.ShitaTime
import app.fortyseah.zmanim.ZmanSheet
import app.fortyseah.zmanim.ZmanState
import app.fortyseah.zmanim.ui.model.howOf
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.zman_all_shitos
import app.fortyseah.zmanim.ui.res.zman_earlier_shitos
import app.fortyseah.zmanim.ui.res.zman_earlier_than_before
import app.fortyseah.zmanim.ui.res.zman_later_than_before
import app.fortyseah.zmanim.ui.res.zman_passed_shitos
import app.fortyseah.zmanim.ui.res.zman_yours
import app.fortyseah.zmanim.ui.text.aboutText
import app.fortyseah.zmanim.ui.text.awayText
import app.fortyseah.zmanim.ui.text.durationText
import app.fortyseah.zmanim.ui.text.howText
import app.fortyseah.zmanim.ui.text.leftText
import app.fortyseah.zmanim.ui.text.otherDateText
import app.fortyseah.zmanim.ui.text.shitaText
import app.fortyseah.zmanim.ui.text.timeNote
import app.fortyseah.zmanim.ui.text.timeOrDash
import app.fortyseah.zmanim.ui.text.warningText
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.math.absoluteValue
import kotlin.time.Duration

/**
 * A tapped zman: what it is, and its shitos on the day of [sheet] at [place], built around the user's own.
 * [onSetting] opens where that one is set, if anything sets it, and [options] are what else the app has to set.
 */
@Composable
fun ZmanSheetPage(
    sheet: ZmanSheet,
    place: Place,
    clock: HalachicClock,
    onClose: () -> Unit,
    onSetting: (() -> Unit)?,
    options: @Composable () -> Unit,
) = BottomSheet(onClose, zmanName(sheet.mine.zman.title)) {
    val zman = sheet.mine.zman
    Note(dateLineText(listOfNotNull(shortDateText(sheet.mine.date), sheet.mine.change?.let { changeText(it) })))
    if (zman is LuachZman && zman.only == null) Note(aboutText(zman))
    RowsCard { Shitos(sheet, place, clock, onSetting) }
    options()
}

/** "2 min later than the day before"; null for a time that did not move. */
@Composable
private fun changeText(change: Duration): String? {
    val by = durationText(change.absoluteValue)
    return when {
        change.isPositive() -> stringResource(Res.string.zman_later_than_before, by)
        change.isNegative() -> stringResource(Res.string.zman_earlier_than_before, by)
        else -> null
    }
}

/** The user's shita, under those before it once they are opened, then the ones after it, and the rest folded. */
@Composable
private fun Shitos(
    sheet: ZmanSheet,
    place: Place,
    clock: HalachicClock,
    onSetting: (() -> Unit)?,
) {
    var earlier by rememberSaveable { mutableStateOf(false) }

    @Composable
    fun Row(
        time: ShitaTime,
        isNext: Boolean = false,
    ) = ShitaRow(time, sheet.mine.date, place, isNext)
    if (earlier) sheet.earlier.forEach { Row(it) }
    OwnRow(sheet, place, clock, onSetting, earlier) { earlier = it }
    if (sheet.passed.isNotEmpty()) {
        SkippedRows(stringResource(Res.string.zman_passed_shitos, sheet.passed.size.toString())) {
            sheet.passed.forEach { Row(it) }
        }
    }
    sheet.later.forEachIndexed { i, time -> Row(time, isNext = i == 0 && sheet.canStillMakeIt) }
    OtherShitos(sheet.others.size) { sheet.others.forEach { Row(it) } }
}

/** The [rows] of a zman's shitos that are not the usual ones, folded under how [many] there are; none for none. */
@Composable
fun OtherShitos(
    many: Int,
    rows: @Composable () -> Unit,
) {
    if (many > 0) FoldedRows(stringResource(Res.string.zman_all_shitos, "$many"), rows)
}

/** The user's own, framed: a tap opens its setting, and the arrow the [ZmanSheet.earlier] ones. */
@Composable
private fun OwnRow(
    sheet: ZmanSheet,
    place: Place,
    clock: HalachicClock,
    onSetting: (() -> Unit)?,
    earlier: Boolean,
    onEarlier: (Boolean) -> Unit,
) {
    val mine = sheet.mine
    val shita = mine.shita
    val how = if (mine.isReached) howOf(mine.zman, shita, clock, place) else null
    // One of several is named as they are; a zman with a single way says how it is found.
    val label =
        when {
            shita != null && how != null -> shitaText(shita)
            how != null -> howText(how)
            else -> zmanName(mine.zman.title)
        }
    ListRow(
        label,
        detail =
            dateLineOrNull(
                listOfNotNull(
                    warningText(shita?.warning).takeIf { how != null },
                    awayText(mine),
                    timeNote(mine, place),
                ),
            ),
        value = timeOrDash(mine.at, place.timeZone),
        onClick = onSetting,
        opens = false,
        strong = true,
        isBold = true,
        isFramed = true,
        mark = stringResource(Res.string.zman_yours).takeIf { shita != null && how != null },
        isOver = mine.at != null && mine.state != ZmanState.AHEAD,
        valueAtEnd = true,
    ) {
        if (sheet.earlier.isNotEmpty()) {
            IconToggle(LineIcon.UP, stringResource(Res.string.zman_earlier_shitos), earlier, onEarlier)
        }
    }
}

@Composable
private fun ShitaRow(
    time: ShitaTime,
    date: LocalDate,
    place: Place,
    isNext: Boolean,
) = ListRow(
    shitaText(time.shita),
    detail = dateLineOrNull(listOfNotNull(warningText(time.shita.warning), otherDateText(time.at, date, place))),
    value = timeOrDash(time.at, place.timeZone),
    strong = isNext,
    mark = if (isNext) time.away?.let { leftText(it) } else null,
    isOver = time.hasPassed,
    valueAtEnd = true,
)
