package app.fortyseah.shell

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.RowFrame
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.ToggleRow
import app.fortyseah.design.text.onOff
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.color
import app.fortyseah.shell.res.Res
import app.fortyseah.shell.res.notif_keep
import app.fortyseah.shell.res.notif_keep_how
import app.fortyseah.shell.res.notif_never_sleeping
import app.fortyseah.shell.res.notif_never_sleeping_added
import org.jetbrains.compose.resources.stringResource

/**
 * What the phone has to allow for reminders to keep coming, each line opening its page there until it is done, or the
 * user says so ([isOnList]) where no app can read it. [allow] and [why] are the first's words, [more] this app's own lines.
 */
@Composable
fun AppState.ReminderPermissions(
    phone: PhoneReminders,
    allow: String,
    isOnList: Boolean,
    setOnList: (Boolean) -> Unit,
    why: String? = null,
    more: @Composable () -> Unit = {},
) = Section(null) {
    val allowed = rememberNotificationsAllowed(phone)
    PermissionRow(allow, allowed, phone::requestNotifications, why)
    if (allowed) {
        more()
        rememberFromPhone { phone.pausesWhenUnused }?.let { pauses ->
            val how = stringResource(Res.string.notif_keep_how)
            PermissionRow(stringResource(Res.string.notif_keep), !pauses, phone::openPauseSetting, how)
        }
        if (phone.hasNeverSleepingList) {
            ListRow(stringResource(Res.string.notif_never_sleeping), onClick = phone::openNeverSleepingList)
            ToggleRow(stringResource(Res.string.notif_never_sleeping_added), isOnList, setOnList)
        }
    }
}

/** Whether the phone lets reminders come. */
@Composable
fun AppState.rememberNotificationsAllowed(phone: PhoneReminders): Boolean =
    rememberFromPhone { phone.notificationsAllowed == true }

/** Something for the phone to allow: a tap opens where, told [how]; once [done], a check and no tap. */
@Composable
fun PermissionRow(
    title: String,
    done: Boolean,
    onOpen: () -> Unit,
    how: String? = null,
) {
    if (!done) return ListRow(title, detail = how, onClick = onOpen)
    val on = onOff(true)
    RowFrame(title, Modifier.semantics(mergeDescendants = true) { stateDescription = on }) {
        LineIconView(LineIcon.CHECK, color(LocalPalette.current.text))
    }
}
