package app.fortyseah.luach.ui.model

import app.fortyseah.zmanim.FULL_CIRCLE
import kotlin.math.abs
import kotlin.math.roundToInt

/** Where something is for one who looks the way the phone points. */
internal enum class Side { AHEAD, RIGHT, BEHIND, LEFT }

/** On which side a direction of so many [degrees] is while the phone points to [heading]. */
internal fun sideOf(
    degrees: Double,
    heading: Float,
): Side {
    val turn = shortTurn(heading, degrees.toFloat())
    return when {
        abs(turn) <= AHEAD -> Side.AHEAD
        abs(turn) >= BEHIND -> Side.BEHIND
        turn > 0 -> Side.RIGHT
        else -> Side.LEFT
    }
}

/** The dial's next turn, from where it [stands] to [heading] by the short way: from 359 on to 361, and not back to 1. */
internal fun turnedTo(
    stands: Float,
    heading: Float,
): Float = stands + shortTurn(stands, heading)

/** The whole degrees to tell of [heading]: still those last [told] while it is near them, so the number does not flicker. */
internal fun steadyDegrees(
    told: Int?,
    heading: Float,
): Int = told?.takeIf { abs(shortTurn(it.toFloat(), heading)) < STEADY } ?: heading.roundToInt()

/** The degrees from one direction to another by the short way, clockwise above 0. */
private fun shortTurn(
    from: Float,
    to: Float,
): Float = (to - from + HALF_CIRCLE).mod(2 * HALF_CIRCLE) - HALF_CIRCLE

private const val HALF_CIRCLE = (FULL_CIRCLE / 2).toFloat()

/** Up to how many degrees off something is still ahead: narrow, as a screen reader's user has only this to go by. */
private const val AHEAD = 10f
private const val BEHIND = 157.5f

/** Past the half degree at which a number would turn. */
private const val STEADY = 0.75f
