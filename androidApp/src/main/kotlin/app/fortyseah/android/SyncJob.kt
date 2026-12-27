package app.fortyseah.android

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import app.fortyseah.data.sync.SyncPlan
import kotlinx.coroutines.Job
import kotlin.time.Duration.Companion.minutes

/** Syncs when the app may be closed: [SOON] once, for what waits to be sent, and [EVERY] so often while sharing. */
class SyncJob : JobService() {
    private val syncs = mutableMapOf<Int, Job>()

    override fun onStartJob(params: JobParameters): Boolean {
        val model = (application as FortySeahApplication).model
        val sync = model.sync.syncInBackground()
        syncs[params.jobId] = sync
        sync.invokeOnCompletion {
            // After a failure Android waits longer each time.
            jobFinished(params, params.jobId == SOON && model.sharing?.plan()?.soon == true)
        }
        return true
    }

    /** Android needs it to stop, such as when the connection is gone: true has it tried again. */
    override fun onStopJob(params: JobParameters): Boolean {
        syncs[params.jobId]?.cancel()
        return true
    }

    companion object {
        private const val SOON = 1
        private const val EVERY = 2

        /** The app sends by itself as it closes, so this is for when that failed or never ended. */
        private val AFTER_THE_APP = 1.minutes.inWholeMilliseconds

        /** A job that is there already stays as it is: set again, its wait would start over, or it would be stopped. */
        fun plan(
            context: Context,
            plan: SyncPlan,
        ) {
            val jobs = context.getSystemService(JobScheduler::class.java)

            fun set(
                id: Int,
                timing: JobInfo.Builder.() -> Unit,
            ) = jobs.schedule(
                JobInfo
                    .Builder(id, ComponentName(context, SyncJob::class.java))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPersisted(true)
                    .apply(timing)
                    .build(),
            )

            if (!plan.soon) {
                jobs.cancel(SOON)
            } else if (jobs.getPendingJob(SOON) == null) {
                set(SOON) { setMinimumLatency(AFTER_THE_APP) }
            }
            val every = plan.every?.inWholeMilliseconds
            if (every == null) {
                jobs.cancel(EVERY)
            } else if (jobs.getPendingJob(EVERY)?.intervalMillis != every) {
                // In the later half of each period: with none named, the first would run at once.
                set(EVERY) { setPeriodic(every, every / 2) }
            }
        }
    }
}
