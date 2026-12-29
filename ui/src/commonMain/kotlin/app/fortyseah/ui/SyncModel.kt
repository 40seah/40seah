package app.fortyseah.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.fortyseah.data.sync.ShareResult
import app.fortyseah.data.sync.Sharing
import app.fortyseah.data.sync.ShowResult
import app.fortyseah.data.sync.ShownCode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.minutes

/**
 * Every pairing, sync and stop of [sharing] goes through here, so the open screens and the phone's reminders follow
 * what it changed. What it is made with is as [AppModel] says of each.
 */
@OptIn(ModelWorkings::class)
class SyncModel internal constructor(
    private val core: ModelCore,
    private val sharing: Sharing?,
    private val sharingScope: CoroutineScope,
    private val onSynced: () -> Job?,
) {
    /** She read that the other phone never got her calendar. */
    fun sawNotReceived() {
        sharing?.sawNotReceived()
    }

    /** Whether a sync has anything to do: the two phones share, or the relay may not have word that this one stopped. */
    val syncs: Boolean get() = sharing?.plan()?.run { soon || every != null } == true

    /**
     * Runs [step]; however it ended, the open screens and the phone's reminders follow what it changed. The reminders are
     * left as they are when it went to its end and [changed] nothing, by what it gave.
     */
    private suspend fun <T> follow(
        changed: (T) -> Boolean = { true },
        step: suspend Sharing.() -> T,
    ): T {
        var plans = true
        try {
            return checkNotNull(sharing).step().also { plans = changed(it) }
        } finally {
            synced(plans)
        }
    }

    private suspend fun synced(plans: Boolean = true) {
        // A phone too full to save how it went shows it all the same.
        core.readAgain()
        if (plans) onSynced()?.join()
    }

    /** Shares this phone's calendar with the one whose code was [scanned]. */
    suspend fun share(scanned: String): ShareResult =
        follow { share(scanned) }.also {
            // Her page says it now. Had it closed before, the Sharing page would.
            if (it == ShareResult.SOMEONE_ANSWERED) sawNotReceived()
        }

    /** Runs [step] to its end, though the page that asked for it may change or close with something [step] saves. */
    private suspend fun <T> withoutItsPage(step: suspend () -> T): T = sharingScope.async { step() }.await()

    /** One look for the calendar that [code] asks for. */
    suspend fun lookForCalendar(code: ShownCode): ShowResult =
        withoutItsPage {
            checkNotNull(sharing).lookForCalendar(code).also { if (it != ShowResult.NOTHING_YET) synced() }
        }

    /** One look for what the other phone sent, for the open Sharing page. */
    suspend fun lookAgain() = withoutItsPage { sync() }

    /** One sync, if this phone [syncs]; [look] as in [Sharing.sync]. */
    suspend fun sync(look: Boolean = true) {
        // One in the background always plans, so that what it could not send is left to the phone.
        if (syncs) follow(changed = { it || !look }) { sync(look) }
    }

    /** A sync that [syncNow] started is still running. */
    var syncing: Boolean by mutableStateOf(false)
        private set

    fun syncNow() {
        if (syncing || !syncs) return
        syncing = true
        sharingScope.launch {
            try {
                sync()
            } finally {
                syncing = false
            }
        }
    }

    /** The wait of [sendSoon]. */
    private var sending: Job? = null

    /** Sends what changed here [SEND_AFTER] its last change. */
    @ModelWorkings
    internal fun sendSoon() {
        sending?.cancel()
        if (!syncs) return
        // The sync is a job of its own, so that a change made during it does not cancel it.
        sending = sharingScope.launch { delay(SEND_AFTER).also { syncInBackground() } }
    }

    /** One sync that no screen waits for. It is done once [onSynced]'s job is; [removeNow] ends it like any other. */
    fun syncInBackground(): Job {
        sending?.cancel()
        return sharingScope.launch { sync(look = false) }
    }

    /** Stops sharing, from either phone; false when the phone could not save that, and nothing changed. */
    fun stopSharing(): Boolean {
        // What it saves before it asks the server anything shows at once.
        sharingScope.launch(start = CoroutineStart.UNDISPATCHED) { follow { stop() } }
        val sharing = checkNotNull(sharing)
        return if (core.viewing) !sharing.goesOn else !sharing.on
    }

    /** Removes another phone's calendar without telling that phone, once stopping has begun. */
    fun removeNow() {
        // A request with no answer would keep it waiting.
        sharingScope.coroutineContext.cancelChildren()
        sharingScope.launch { follow { removeNow() } }
    }

    private companion object {
        /** How long after the last change her calendar is sent, so that a few made together go out once. */
        val SEND_AFTER = 1.minutes
    }
}
