package app.fortyseah.ui.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * The entry screen's auto-save countdown (spec, "Entry screen"). Submit counts down and saves at zero; a tap
 * anywhere else pauses it for good, after which only Submit saves; leaving the app while it runs saves at once.
 * The effective time never moves: it stays the time of the original press unless the user edits it.
 *
 * Immutable and driven by elapsed time, so tests need no clock. [total] is null when auto-save is off.
 */
data class AutoSave(
    val total: Duration?,
    val elapsed: Duration = Duration.ZERO,
    val paused: Boolean = total == null,
    val saved: Boolean = false,
) {
    /** Counting down now. */
    val running: Boolean get() = total != null && !paused && !saved

    /** Time left, or null when not counting. */
    val remaining: Duration? get() = if (running) (total!! - elapsed).coerceAtLeast(Duration.ZERO) else null

    /** Share of the countdown already passed, 0 to 1, for the Submit button's fill. */
    val progress: Float
        get() {
            val t = total ?: return 0f
            if (!running || t <= Duration.ZERO) return 0f
            return (elapsed / t).toFloat().coerceIn(0f, 1f)
        }

    /** Whole seconds shown on Submit, rounded up, or null when not counting. */
    val secondsShown: Int? get() = remaining?.let { r -> ((r.inWholeMilliseconds + 999) / 1000).toInt() }

    /** [step] more time has passed. Saves when the countdown reaches zero. */
    fun advance(step: Duration): AutoSave {
        if (!running) return this
        val next = elapsed + step
        return if (next >= total!!) copy(elapsed = total, saved = true) else copy(elapsed = next)
    }

    /** A tap anywhere but Submit. */
    fun pause(): AutoSave = if (saved) this else copy(paused = true)

    /** Submit saves at once, counting or not. */
    fun submit(): AutoSave = copy(saved = true)

    /** The app went to the background or the phone locked: save at once, but only while counting down. */
    fun leaveApp(): AutoSave = if (running) copy(saved = true) else this

    companion object {
        /** The spec's default, before the accessibility scaling. */
        val DEFAULT: Duration = 10.seconds

        /** The choices on the auto-save card; 0 means off. */
        val CHOICES_SECONDS: List<Int> = listOf(5, 10, 20, 30, 0)

        /** The settings key: whole seconds, 0 for off. A per-phone setting. */
        const val SETTING_KEY: String = "auto-save-seconds"

        /**
         * The countdown for a setting of [seconds] (null when never set, 0 when off), scaled by the platform's
         * accessibility timeout ([scale] takes and returns milliseconds), which is never shorter than the setting.
         */
        fun durationFor(
            seconds: Int?,
            scale: (Long) -> Long = { it },
        ): Duration? {
            val base = seconds?.let { if (it <= 0) return null else it.seconds } ?: DEFAULT
            val scaled = scale(base.inWholeMilliseconds).milliseconds
            return maxOf(base, scaled)
        }
    }
}
