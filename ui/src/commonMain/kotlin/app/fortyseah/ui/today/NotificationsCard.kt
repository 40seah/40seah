package app.fortyseah.ui.today

import androidx.compose.runtime.Composable
import app.fortyseah.ui.parts.BottomSheet
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.notifications_next
import app.fortyseah.ui.res.notifications_none
import app.fortyseah.ui.res.notifications_sent
import app.fortyseah.ui.res.settings_notifications
import app.fortyseah.ui.text.CardNotification
import app.fortyseah.ui.text.RecentNotifications
import org.jetbrains.compose.resources.stringResource

/**
 * Today's notifications card: the next notification to come, then those sent that are still about something to come
 * or under way, so one swiped away can be read again. Only in the open app, so in full words.
 */
@Composable
fun NotificationsCard(
    notifications: RecentNotifications,
    onClose: () -> Unit,
) = BottomSheet(onClose, title = stringResource(Res.string.settings_notifications)) { NotificationList(notifications) }

/** What the notifications card shows, apart from the sheet it opens in. */
@Composable
internal fun NotificationList(notifications: RecentNotifications) {
    notifications.next?.let { Section(stringResource(Res.string.notifications_next)) { NotificationRow(it) } }
    if (notifications.shown.isNotEmpty()) {
        Section(stringResource(Res.string.notifications_sent)) { notifications.shown.forEach { NotificationRow(it) } }
    }
    // With every kind turned off in Settings.
    if (notifications.next == null && notifications.shown.isEmpty()) Note(stringResource(Res.string.notifications_none))
}

@Composable
private fun NotificationRow(notification: CardNotification) =
    ListRow(
        notification.text.title,
        detail = notification.text.body.ifEmpty { null },
        value = notification.time,
        opens = false,
    )
