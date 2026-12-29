package app.fortyseah.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalWindowInfo
import kotlin.time.Clock
import kotlin.time.Instant

/** What every app's model is built on: its [clock], the change its screens follow, and whether it is on screen. */
abstract class AppState(
    protected val clock: Clock,
) {
    fun now(): Instant = clock.now()

    /** Raised each time the store saves anything, so that screens read again. */
    var revision: Int by mutableIntStateOf(0)
        private set

    /** Something that screens show has changed. */
    protected fun changed() {
        revision++
    }

    /** The app is on screen: when nothing shows, nothing needs to keep time. */
    var inFront: Boolean by mutableStateOf(true)
        protected set

    /** When the app last came to the front, or else started. */
    var returnedAt: Instant by mutableStateOf(clock.now())
        protected set

    /** The app came to the front. */
    abstract fun returnToApp()

    /** The app went to the background or the phone locked. */
    abstract fun leaveApp()
}

/** What [read] asks the phone, asked again on the way back from its prompt or its settings, or once [found] changes. */
@Composable
fun <T> AppState.rememberFromPhone(
    found: Any? = null,
    read: () -> T,
): T {
    val focused = LocalWindowInfo.current.isWindowFocused
    return remember(revision, found, inFront, focused) { read() }
}

/** The "shown" call of a one-time hint that [read] gives, which is null once it has been shown. */
@Composable
fun AppState.rememberHint(read: () -> (() -> Unit)?): (() -> Unit)? = remember(revision) { read() }
