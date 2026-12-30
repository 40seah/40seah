package app.fortyseah.luach.ui.model

import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** A magnet's field in microteslas, by the phone's own compass: the earth's has nothing to the [east]. */
data class MagneticField(
    val east: Float,
    val north: Float,
    val down: Float,
)

/** Whether a phone's compass may be off, by the [earth]'s field at the place (ADR 0165). */
class CompassCheck(
    private val earth: MagneticField,
) {
    private var isOff: Boolean? = null
    private var sureAt = Duration.ZERO

    /**
     * Whether the compass may be off [at] a time of the phone's own clock, when it feels a field of [felt] and may say
     * itself that it [isUnset]. A change is told once it has lasted [LASTS], so that a quick turn is not told as metal.
     */
    fun isOff(
        felt: MagneticField,
        isUnset: Boolean,
        at: Duration,
    ): Boolean {
        val isOffNow = isUnset || isDisturbed(felt)
        val told = isOff
        if (told != null && isOffNow != told && at - sureAt < LASTS) return told
        isOff = isOffNow
        sureAt = at
        return isOffNow
    }

    /** What is not the earth's is metal or another magnet. Enough of it can turn the compass by [TURNED]. */
    private fun isDisturbed(felt: MagneticField): Boolean {
        val east = felt.east - earth.east
        val north = felt.north - earth.north
        val down = felt.down - earth.down
        return sqrt(east * east + north * north + down * down) > earth.north * sin(TURNED)
    }
}

/** 22.5 degrees in radians, half of the way from north to northeast. */
private const val TURNED = 0.3927f

private val LASTS = 1.seconds
