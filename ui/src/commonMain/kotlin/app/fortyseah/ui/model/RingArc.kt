package app.fortyseah.ui.model

import app.fortyseah.engine.facts.Ring

/**
 * One arc of the status ring, in canvas degrees (0 is three o'clock, angles grow clockwise). [filled] arcs take
 * the full status color; the others are the light track behind them.
 */
data class RingArc(
    val startAngle: Float,
    val sweepAngle: Float,
    val filled: Boolean,
)

/**
 * The arcs that draw [ring]. They start at twelve o'clock and run clockwise, or counterclockwise when [rtl], so
 * the ring fills in the reading direction. Filled arcs come after the track, so they draw on top.
 */
fun ringArcs(
    ring: Ring,
    rtl: Boolean,
): List<RingArc> {
    val arcs =
        when (ring) {
            is Ring.Segments -> {
                val n = ring.count.coerceAtLeast(1)
                val step = FULL / n
                val gap = if (n == 1) 0f else SEGMENT_GAP
                (0 until n)
                    .map { i -> RingArc(TOP + i * step + gap / 2, step - gap, filled = i < ring.filled) }
                    .sortedBy { it.filled }
            }

            is Ring.Solid -> {
                listOf(RingArc(TOP, FULL, filled = true))
            }

            is Ring.Countdown -> {
                val left = ring.remaining.coerceIn(0f, 1f)
                buildList {
                    add(RingArc(TOP, FULL, filled = false))
                    if (left > 0f) add(RingArc(TOP, FULL * left, filled = true))
                }
            }
        }
    return if (rtl) arcs.map { it.mirrored() } else arcs
}

/** The same arc reflected across the vertical axis. */
private fun RingArc.mirrored(): RingArc = copy(startAngle = HALF - startAngle - sweepAngle)

private const val TOP = -90f
private const val FULL = 360f
private const val HALF = 180f
private const val SEGMENT_GAP = 8f
