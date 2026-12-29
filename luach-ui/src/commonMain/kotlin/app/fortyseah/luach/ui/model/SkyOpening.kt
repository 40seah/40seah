package app.fortyseah.luach.ui.model

import kotlin.math.pow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * How the sun or the moon comes to its place on the banner, this long [after] it began. Each part of it goes from
 * 0 to 1, and all are over once it [LASTS].
 */
internal class SkyOpening(
    private val after: Duration,
) {
    /** How much of its way it has come, slowing as it arrives; no `Easing`, which cannot say when a share is reached. */
    val way: Float get() = 1 - (1 - part(WAITS, TRAVELS)).pow(SLOWING)

    /** A zman's dot [share] of that way along, which lights as it is passed. */
    fun lit(share: Float): Float {
        val passed = 1 - (1 - share.coerceAtMost(1f)).pow(1 / SLOWING)
        return part(WAITS + TRAVELS * passed.toDouble(), LIGHTS)
    }

    /** Its glow as it arrives. */
    val glow: Float get() = part(GLOWS_AT, GLOWS)

    /** The stars, which come out in turn. */
    fun out(star: Int): Float = part(WAITS + EACH_STAR * star, COMES_OUT)

    /** The few stars that twinkle, once each and in turn, when it has arrived. */
    fun twinkle(star: Int): Float = part(WAITS + TRAVELS + EACH_TWINKLE * star, TWINKLES)

    private fun part(
        from: Duration,
        lasts: Duration,
    ): Float = ((after - from) / lasts).toFloat().coerceIn(0f, 1f)

    companion object {
        val LASTS = 2800.milliseconds

        /** Until the page is seen: it is drawn before the phone has brought the app up. */
        private val WAITS = 300.milliseconds
        private val TRAVELS = 1500.milliseconds
        private const val SLOWING = 2.2f
        private val LIGHTS = 450.milliseconds
        private val GLOWS_AT = 1550.milliseconds
        private val GLOWS = 1100.milliseconds
        private val EACH_STAR = 160.milliseconds
        private val COMES_OUT = 450.milliseconds
        private val EACH_TWINKLE = 200.milliseconds
        private val TWINKLES = 550.milliseconds
    }
}
