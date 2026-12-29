package app.fortyseah.luach.ui.model

import app.fortyseah.zmanim.CompassPoint
import app.fortyseah.zmanim.compassPoint

/** Where something is for one who looks the way the phone points. */
enum class Side { AHEAD, RIGHT, BEHIND, LEFT }

/** On which side a direction of so many [degrees] is while the phone points to [heading]. */
fun sideOf(
    degrees: Double,
    heading: Float,
): Side =
    when (compassPoint((degrees - heading).mod(FULL_CIRCLE))) {
        CompassPoint.NORTH -> Side.AHEAD
        CompassPoint.NORTHEAST, CompassPoint.EAST, CompassPoint.SOUTHEAST -> Side.RIGHT
        CompassPoint.SOUTH -> Side.BEHIND
        CompassPoint.SOUTHWEST, CompassPoint.WEST, CompassPoint.NORTHWEST -> Side.LEFT
    }

/** The dial's next turn, from where it [stands] to [heading] by the short way: from 359 on to 361, and not back to 1. */
fun turnedTo(
    stands: Float,
    heading: Float,
): Float = stands + (heading - stands + HALF_CIRCLE).mod(2 * HALF_CIRCLE) - HALF_CIRCLE

private const val FULL_CIRCLE = 360.0
private const val HALF_CIRCLE = 180f
