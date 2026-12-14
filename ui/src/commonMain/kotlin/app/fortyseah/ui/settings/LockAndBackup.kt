package app.fortyseah.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Flag
import app.fortyseah.ui.Platform
import app.fortyseah.ui.model.BackupRecord
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.OutlineButton
import app.fortyseah.ui.parts.SwitchCard
import app.fortyseah.ui.rememberFlag
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.app_lock_explain
import app.fortyseah.ui.res.app_lock_on
import app.fortyseah.ui.res.app_lock_unavailable
import app.fortyseah.ui.res.backup_explain
import app.fortyseah.ui.res.backup_last
import app.fortyseah.ui.res.backup_not_yet
import app.fortyseah.ui.res.backup_on
import app.fortyseah.ui.res.backup_open
import app.fortyseah.ui.res.backup_overdue
import app.fortyseah.ui.res.backup_phone_choices
import app.fortyseah.ui.res.lock_unlock
import app.fortyseah.ui.text.dateTimeText
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.color
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.stringResource

/**
 * The lock screen: nothing but Unlock, so a glance at the phone shows nothing. The phone's prompt opens by itself
 * and again on each tap.
 */
@Composable
fun LockScreen(
    platform: Platform,
    onUnlocked: () -> Unit,
) {
    val p = LocalPalette.current
    val ask = { platform.authenticate { if (it) onUnlocked() } }
    LaunchedEffect(Unit) { ask() }
    Box(Modifier.fillMaxSize().background(color(p.background)), contentAlignment = Alignment.Center) {
        OutlineButton(stringResource(Res.string.lock_unlock), ask)
    }
}

/** The App lock card. Turning it on asks for the lock once, so no one is locked out by mistake. */
@Composable
fun AppLockChoices(
    model: AppModel,
    platform: Platform,
) {
    val on = model.rememberFlag(Flag.APP_LOCK)
    Note(stringResource(Res.string.app_lock_explain))
    if (!platform.canLock && !on) {
        Note(stringResource(Res.string.app_lock_unavailable))
        return
    }
    SwitchCard(stringResource(Res.string.app_lock_on), on, { want ->
        if (want) platform.authenticate { model.setFlag(Flag.APP_LOCK, it) } else model.setFlag(Flag.APP_LOCK, false)
    })
}

/** The Backup card: the phone's own encrypted backup, off until the user turns it on. */
@Composable
fun BackupChoices(
    model: AppModel,
    platform: Platform,
) {
    val name = platform.backupName ?: return
    Note(stringResource(Res.string.backup_explain))
    // A record is kept while backup is on.
    val record = remember(model.revision) { platform.backupRecord() }
    SwitchCard(
        stringResource(Res.string.backup_on, name),
        record != null,
        {
            platform.setBackupOn(it)
            model.platformChanged()
        },
        note = record?.let { backupLastText(it, short = false) },
    ) {
        ListRow(
            stringResource(Res.string.backup_open),
            detail = stringResource(Res.string.backup_phone_choices),
            onClick = platform::openBackupSettings,
        )
    }
    if (record?.overdue(model.now()) == true) Note(stringResource(Res.string.backup_overdue))
}

/** When backup last ran, by date alone ([short]) or with the time; or that it has not run yet. */
@Composable
fun backupLastText(
    record: BackupRecord,
    short: Boolean,
): String {
    val last = record.last ?: return stringResource(Res.string.backup_not_yet)
    val zone = TimeZone.currentSystemDefault()
    return stringResource(Res.string.backup_last, if (short) shortDateText(last, zone) else dateTimeText(last, zone))
}
