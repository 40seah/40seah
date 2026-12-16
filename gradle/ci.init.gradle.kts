// CI only (put in init.d by .github/actions/setup): keeps the build cache where the workflow saves it, and lists the
// slowest tasks at the end of the build and in the job summary, so a slow step shows up in the run that caused it.
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.gradle.build.event.BuildEventsListenerRegistry
import org.gradle.kotlin.dsl.support.serviceOf
import org.gradle.tooling.events.FinishEvent
import org.gradle.tooling.events.OperationCompletionListener
import org.gradle.tooling.events.task.TaskFinishEvent
import org.gradle.tooling.events.task.TaskSkippedResult
import org.gradle.tooling.events.task.TaskSuccessResult
import java.util.concurrent.ConcurrentLinkedQueue

abstract class TaskTimes :
    BuildService<BuildServiceParameters.None>,
    OperationCompletionListener,
    AutoCloseable {
    private class Row(
        val path: String,
        val millis: Long,
        val how: String,
    )

    private val rows = ConcurrentLinkedQueue<Row>()

    override fun onFinish(event: FinishEvent) {
        if (event !is TaskFinishEvent) return
        val result = event.result
        val how =
            when {
                result is TaskSuccessResult && result.isFromCache -> "from cache"
                result is TaskSuccessResult && result.isUpToDate -> "up to date"
                result is TaskSuccessResult -> "ran"
                result is TaskSkippedResult -> "skipped"
                else -> "failed"
            }
        rows += Row(event.descriptor.taskPath, result.endTime - result.startTime, how)
    }

    override fun close() {
        if (rows.isEmpty()) return
        val counts = rows.groupingBy { it.how }.eachCount().entries.joinToString { "${it.value} ${it.key}" }
        val slowest = rows.sortedByDescending { it.millis }.take(20)
        val lines = slowest.map { "%6.1f s  %-10s %s".format(it.millis / 1000.0, it.how, it.path) }
        println("\nSlowest tasks (${rows.size} tasks: $counts; tasks overlap, so times add up to more than the build):")
        lines.forEach(::println)
        System.getenv("GITHUB_STEP_SUMMARY")?.let { path ->
            java.io.File(path).appendText(
                "### Slowest Gradle tasks\n\n${rows.size} tasks: $counts.\n\n```\n${lines.joinToString("\n")}\n```\n",
            )
        }
    }
}

settingsEvaluated {
    buildCache.local.directory = java.io.File(gradle.gradleUserHomeDir, "ci-build-cache")
}

rootProject {
    val times = gradle.sharedServices.registerIfAbsent("taskTimes", TaskTimes::class.java) {}
    serviceOf<BuildEventsListenerRegistry>().onTaskCompletion(times)
}
