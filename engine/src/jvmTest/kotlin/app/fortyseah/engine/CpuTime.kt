package app.fortyseah.engine

import java.lang.management.ManagementFactory
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds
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
