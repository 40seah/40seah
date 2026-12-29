package app.fortyseah.ui

import app.fortyseah.data.sync.SyncPlan
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Job
import platform.BackgroundTasks.BGAppRefreshTaskRequest
import platform.BackgroundTasks.BGTaskRequest
import platform.BackgroundTasks.BGTaskScheduler
import platform.Foundation.NSDate
import platform.Foundation.dateWithTimeIntervalSinceNow
import platform.Foundation.timeIntervalSinceNow
import platform.UIKit.UIApplication
import platform.UIKit.UIBackgroundTaskInvalid
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.time.Duration.Companion.minutes
import kotlin.time.DurationUnit

/** Syncs while the app is closed. iOS wakes it when it sees fit, once for each request and never before its date. */
internal object IosSync {
    /** As iosApp/project.yml lists it. */
    private const val ID = "app.fortyseah.sync"

    /** The app sends by itself as it closes, so this is for when that failed. */
    private val SOON = 15.minutes

    private val tasks get() = BGTaskScheduler.sharedScheduler

    /** Whether the last request was for [SOON]. A new process does not know, which costs one needless wake at most. */
    private var askedSoon = false

    /** Before launch ends, as iOS demands, on a phone that does not share too. */
    fun register(model: AppModel) {
        tasks.registerForTaskWithIdentifier(ID, dispatch_get_main_queue()) { task ->
            checkNotNull(task)
            // First, so that there is a next one even if iOS ends this one.
            planAhead()
            val sync = model.sync.syncInBackground()
            task.expirationHandler = { sync.cancel() }
            sync.invokeOnCompletion { task.setTaskCompletedWithSuccess(it == null) }
        }
    }

    /** A request that waits already stays if it is still right: sent again, its wait would start over. */
    @OptIn(ExperimentalForeignApi::class)
    suspend fun plan(plan: SyncPlan) {
        val wait = (if (plan.soon) SOON else plan.every)?.toDouble(DurationUnit.SECONDS)
        if (wait == null) {
            tasks.cancelTaskRequestWithIdentifier(ID)
            return
        }
        val waiting =
            suspendCoroutine { found ->
                tasks.getPendingTaskRequestsWithCompletionHandler { found.resume(it.orEmpty()) }
            }
        val early = waiting.any { ((it as BGTaskRequest).earliestBeginDate?.timeIntervalSinceNow ?: 0.0) <= wait }
        // One for what has gone out since is no longer right, early as it is.
        if (early && (plan.soon || !askedSoon)) return
        askedSoon = plan.soon
        val request = BGAppRefreshTaskRequest(ID)
        request.earliestBeginDate = NSDate.dateWithTimeIntervalSinceNow(wait)
        // Refused where background refresh is off, and in the simulator: the app then syncs when it is opened.
        tasks.submitTaskRequest(request, error = null)
    }
}

/** Has iOS let the app run until this is done, should it leave the screen: about half a minute, and no longer. */
internal fun Job.finishedInBackground(): Job {
    val app = UIApplication.sharedApplication
    var task = UIBackgroundTaskInvalid

    // Once, by whichever comes first.
    fun end() {
        if (task == UIBackgroundTaskInvalid) return
        app.endBackgroundTask(task)
        task = UIBackgroundTaskInvalid
    }
    task = app.beginBackgroundTaskWithExpirationHandler { end() }
    invokeOnCompletion { end() }
    return this
}
