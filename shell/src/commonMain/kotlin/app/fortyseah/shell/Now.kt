package app.fortyseah.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The moment by [now], read again each minute while the app is [inFront] and whenever [revision] changes: in the
 * background nothing shows, so the clock stops, and catches up as soon as the app is back.
 */
@Composable
fun rememberNow(
    inFront: Boolean,
    revision: Any?,
    now: () -> Instant,
): Instant {
    var moment by remember { mutableStateOf(now()) }
    LaunchedEffect(inFront) {
        if (!inFront) return@LaunchedEffect
        moment = now()
        while (true) {
            delay(MINUTE_MS - moment.toEpochMilliseconds() % MINUTE_MS)
            moment = now()
        }
    }
    // What changed is often later than the last tick: without a fresh moment the screens would show it from before.
    LaunchedEffect(revision) { moment = now() }
    return moment
}

private val MINUTE_MS = 1.minutes.inWholeMilliseconds
