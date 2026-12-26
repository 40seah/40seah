package app.fortyseah.ui.today

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import app.fortyseah.design.parts.BottomSheet
import app.fortyseah.design.parts.IconAction
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.Section
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.notifications_earlier
import app.fortyseah.ui.res.notifications_next
import app.fortyseah.ui.res.notifications_nothing
import app.fortyseah.ui.res.notifications_off
import app.fortyseah.ui.text.CardNotification
import app.fortyseah.ui.text.RecentNotifications
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * The bell on Today and the notifications card it opens: the next notification to come, then those already due that
 * still matter, so one swiped away can be read again. [load] works them out on the tap, rather than every minute.
 */
@Composable
fun NotificationsBell(load: suspend () -> RecentNotifications) {
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf<RecentNotifications?>(null) }
    val kind = CardKind.NOTIFICATIONS
    val title = stringResource(kind.title!!)
    IconAction(kind.icon!!, title, { scope.launch { open = load() } })
    open?.let { BottomSheet({ open = null }, title) { NotificationList(it) } }
}

/** What the notifications card shows, apart from its sheet: only in the open app, so in full words. */
@Composable
internal fun NotificationList(notifications: RecentNotifications) {
    notifications.next?.let { Section(stringResource(Res.string.notifications_next)) { NotificationRow(it) } }
    if (notifications.earlier.isNotEmpty()) {
        Section(stringResource(Res.string.notifications_earlier)) {
            notifications.earlier.forEach { NotificationRow(it) }
        }
    }
    when {
        notifications.allOff -> {
            Note(stringResource(Res.string.notifications_off))
        }

        notifications.next == null && notifications.earlier.isEmpty() -> {
            Note(
                stringResource(Res.string.notifications_nothing),
            )
        }
    }
}

@Composable
private fun NotificationRow(notification: CardNotification) =
    ListRow(
        notification.text.title,
        detail = notification.text.body.ifEmpty { null },
        value = notification.time,
    )
