package app.fortyseah.engine

import java.lang.management.ManagementFactory
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlin.time.measureTime

/**
 * The CPU time this thread spends in [block]. The speed tests use it instead of wall-clock time, because on a
 * shared CI machine other Gradle tasks running in parallel stretch wall-clock time without the code being any
 * slower. Falls back to wall-clock time where the JVM cannot measure thread CPU time.
 */
inline fun measureCpuTime(block: () -> Unit): Duration {
    val threads = ManagementFactory.getThreadMXBean()
    if (!threads.isCurrentThreadCpuTimeSupported) return measureTime(block)
    val start = threads.currentThreadCpuTime
    block()
    return (threads.currentThreadCpuTime - start).nanoseconds
}

/**
 * The fastest CPU time of [block], measured again and again until one run fits in [budget], or until [maxRuns]
 * runs or [timeBox] of wall-clock time are spent. Every speed test measures with this.
 *
 * A busy machine can only make a run slower, never faster: other Gradle tasks compete for the CPU and its caches,
 * and they starve the JIT's compiler threads, so early runs may still be unoptimized. One run within the budget
 * therefore shows the code meets it, while code that is really too slow never has a fast run and still fails.
 * A fixed number of samples, by contrast, fails whenever the machine stays busy for all of them.
 */
inline fun fastestCpuTime(
    budget: Duration,
    maxRuns: Int = 200,
    timeBox: Duration = 30.seconds,
    block: () -> Unit,
): Duration {
    val started = TimeSource.Monotonic.markNow()
    var best = Duration.INFINITE
    var runs = 0
    while (runs < maxRuns && (runs == 0 || started.elapsedNow() < timeBox)) {
        best = minOf(best, measureCpuTime(block))
        runs++
        if (best < budget) break
    }
    return best
}
