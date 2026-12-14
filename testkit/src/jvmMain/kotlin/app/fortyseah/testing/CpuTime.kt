package app.fortyseah.testing

import java.lang.management.ManagementFactory
import kotlin.time.Duration
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlin.time.measureTime

/**
 * CPU time, not wall-clock: parallel tasks on a shared CI machine stretch wall-clock time. Falls back to wall-clock
 * where the JVM cannot measure thread CPU time.
 */
inline fun measureCpuTime(block: () -> Unit): Duration {
    val threads = ManagementFactory.getThreadMXBean()
    if (!threads.isCurrentThreadCpuTimeSupported) return measureTime(block)
    val start = threads.currentThreadCpuTime
    block()
    return (threads.currentThreadCpuTime - start).nanoseconds
}

/**
 * A busy machine only makes a run slower, so one run within budget proves the code meets it; too-slow code never
 * has one. Stops after [maxRuns] or [timeBox].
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
 * Budgets were set on one machine. The scale is how much slower this one runs a fixed reference workload, never
 * below 1; a real slowdown in the code still fails.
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
