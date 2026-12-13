package app.fortyseah.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Platform
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.app_lock_explain
import app.fortyseah.ui.res.app_lock_on
import app.fortyseah.ui.res.app_lock_unavailable
import app.fortyseah.ui.res.backup_explain
import app.fortyseah.ui.res.backup_last
import app.fortyseah.ui.res.backup_not_yet
import app.fortyseah.ui.res.backup_on
import app.fortyseah.ui.res.backup_overdue
import app.fortyseah.ui.res.lock_unlock
import app.fortyseah.ui.text.dateTimeText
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
        OutlinedButton(onClick = ask) { Text(stringResource(Res.string.lock_unlock), color = color(p.text)) }
    }
}

/** The App lock card. Turning it on asks for the lock once, so no one is locked out by mistake. */
@Composable
fun AppLockChoices(
    model: AppModel,
    platform: Platform,
) {
    val on = remember(model.revision) { model.appLock() }
    Note(stringResource(Res.string.app_lock_explain))
    if (!platform.canLock && !on) {
        Note(stringResource(Res.string.app_lock_unavailable))
        return
    }
    Section(null) {
        ToggleRow(stringResource(Res.string.app_lock_on), on, { want ->
            if (want) {
                platform.authenticate { if (it) model.setAppLock(true) }
            } else {
                model.setAppLock(false)
            }
        })
    }
}

/** The Backup card: the phone's own encrypted backup, off until the user turns it on. */
@Composable
fun BackupChoices(
    model: AppModel,
    platform: Platform,
) {
    val name = platform.backupName ?: return
    val on = remember(model.revision) { platform.backupOn() }
    Note(stringResource(Res.string.backup_explain))
    val record = remember(model.revision) { platform.backupRecord() }
    val last = record?.last
    Section(null) {
        ToggleRow(
            stringResource(Res.string.backup_on, name),
            on,
            {
                platform.setBackupOn(it)
                model.placesChanged()
            },
            note =
                when {
                    record == null -> {
                        null
                    }

                    last != null -> {
                        stringResource(
                            Res.string.backup_last,
                            dateTimeText(last, TimeZone.currentSystemDefault()),
                        )
                    }

                    else -> {
                        stringResource(Res.string.backup_not_yet)
                    }
                },
        )
    }
    if (record?.overdue(model.now()) == true) Note(stringResource(Res.string.backup_overdue))
}
