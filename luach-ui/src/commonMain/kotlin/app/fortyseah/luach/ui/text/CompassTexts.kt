package app.fortyseah.luach.ui.text

import androidx.compose.runtime.Composable
import app.fortyseah.design.text.dateLineText
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.allStringResources
import app.fortyseah.luach.ui.res.compass_mizrach
import app.fortyseah.luach.ui.res.compass_unknown
import app.fortyseah.luach.ui.res.compass_yerushalayim_mark
import app.fortyseah.design.text.named
import app.fortyseah.zmanim.Mark
import app.fortyseah.zmanim.Measure
import app.fortyseah.zmanim.compassPoint
import app.fortyseah.zmanim.ui.text.measureText
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
internal fun markName(mark: Mark): String =
    stringResource(if (mark == Mark.MIZRACH) Res.string.compass_mizrach else Res.string.compass_yerushalayim_mark)

/** "Southeast · 127°", or that the direction is not known. */
@Composable
internal fun directionText(degrees: Double?): String {
    if (degrees == null) return stringResource(Res.string.compass_unknown)
    val point = stringResource(Res.allStringResources.named("compass_${compassPoint(degrees).name.lowercase()}"))
    // As told, 359.6 degrees is 0 and not 360.
    return dateLineText(point, measureText(Measure.Degrees((degrees.roundToInt() % FULL_CIRCLE).toDouble())))
}

private const val FULL_CIRCLE = 360
