package app.fortyseah.luach.ui.text

import androidx.compose.runtime.Composable
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.named
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.allStringResources
import app.fortyseah.luach.ui.res.compass_mizrach
import app.fortyseah.luach.ui.res.compass_unknown
import app.fortyseah.luach.ui.res.compass_yerushalayim_mark
import app.fortyseah.zmanim.FULL_CIRCLE
import app.fortyseah.zmanim.Facing
import app.fortyseah.zmanim.Mark
import app.fortyseah.zmanim.Measure
import app.fortyseah.zmanim.compassPoint
import app.fortyseah.zmanim.ui.text.measureText
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
internal fun markName(mark: Mark): String =
    stringResource(if (mark == Mark.MIZRACH) Res.string.compass_mizrach else Res.string.compass_yerushalayim_mark)

/** Where the [mark] is from here, "Southeast · 127°", or that it is not known. */
@Composable
internal fun directionText(
    facing: Facing,
    mark: Mark,
): String {
    val degrees = facing.degreesOf(mark) ?: return stringResource(Res.string.compass_unknown)
    // As told, 359.6 degrees is 0 and not 360.
    val told = measureText(Measure.Degrees(degrees.roundToInt().mod(FULL_CIRCLE.toInt()).toDouble()))
    val point = stringResource(Res.allStringResources.named("compass_${compassPoint(degrees).name.lowercase()}"))
    // In Hebrew and Yiddish mizrach is also the word for east.
    return if (point == markName(mark)) told else dateLineText(point, told)
}
