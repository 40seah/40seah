package app.fortyseah.engine

import java.lang.management.ManagementFactory
import kotlin.time.Duration
import kotlin.time.Duration.Companion.microseconds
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

/**
 * [budget], scaled to this machine. Budgets were set on one development machine; CI runners differ in speed from one
 * run to the next, so an absolute number fails on a slower runner even when nothing changed. The scale is how much
 * slower this machine runs a fixed reference workload (floating-point math like the zmanim, small objects and
 * hash maps like the engine) than that machine did, and never below 1, so a faster machine keeps the budget as set.
 * A real slowdown of the code under test still fails, since the reference workload does not slow down with it.
 */
fun scaledBudget(budget: Duration): Duration = budget * machineScale

/** How much slower this machine is than the one the budgets were set on; measured once per test run. */
val machineScale: Double by lazy {
    repeat(REFERENCE_WARM_UP) { sink = referenceWorkload() }
    val here = fastestCpuTime(Duration.ZERO, maxRuns = REFERENCE_RUNS) { sink = referenceWorkload() }
    val scale = maxOf(1.0, here / REFERENCE_WHERE_SET)
    println("Reference workload: $here here, $REFERENCE_WHERE_SET where the budgets were set; scale $scale")
    scale
}

/** The fastest CPU time of [referenceWorkload] on the machine the budgets were set on (Dec 2026). */
private val REFERENCE_WHERE_SET: Duration = 6_100.microseconds
private const val REFERENCE_WARM_UP = 20

@Volatile
private var sink = 0.0
private const val REFERENCE_RUNS = 30

/** About 6 ms of the kind of work the engine does. The result is returned so the JIT cannot drop the work. */
fun referenceWorkload(): Double {
    val map = HashMap<Int, DoubleArray>()
    var sum = 0.0
    for (i in 0 until 150_000) {
        val x = i * 0.001
        val v = doubleArrayOf(kotlin.math.sin(x), kotlin.math.cos(x * 1.3), kotlin.math.atan2(x, 1.0 + x))
        map[i % 4_096] = v
        sum += v[0] * v[1] + v[2]
    }
    val list = map.values.map { it[0] + it[1] }.sorted()
    return sum + list[list.size / 2]
}
