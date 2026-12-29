package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.fortyseah.data.slot
import app.fortyseah.design.parts.CheckGrid
import app.fortyseah.design.parts.Chip
import app.fortyseah.design.parts.ChipsBlock
import app.fortyseah.design.parts.SwitchCard
import app.fortyseah.design.parts.TimeDialog
import app.fortyseah.design.parts.askFirst
import app.fortyseah.design.res.day_number
import app.fortyseah.design.text.timeText
import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.shell.PermissionRow
import app.fortyseah.shell.PhoneReminders
import app.fortyseah.shell.rememberNotificationsAllowed
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.model.NotificationPrefs
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.rememberHalachic
import app.fortyseah.ui.rememberNotificationPrefs
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.bedikos_explain
import app.fortyseah.ui.res.bedikos_keep
import app.fortyseah.ui.res.bedikos_leave_out
import app.fortyseah.ui.res.bedikos_required
import app.fortyseah.ui.res.bedikos_required_note
import app.fortyseah.ui.res.morning_bedikah
import app.fortyseah.ui.res.notif_allow
import app.fortyseah.ui.res.section_reminders
import app.fortyseah.ui.text.slotName
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.design.res.Res as DesignRes

/**
 * The Bedikos card (ADR 0103): whether the app reminds her of the bedikos of the seven days at all, which ones, and
 * whether the phone does too. With the last one unticked, reminders are off.
 */
@Composable
fun BedikosChoices(
    model: AppModel,
    platform: PhoneReminders,
) {
    val plan = model.rememberHalachic().bedikos
    val leaveOut =
        askFirst<BedikahPlan>(
            { stringResource(Res.string.bedikos_required) },
            stringResource(Res.string.bedikos_leave_out),
            { listOf(stringResource(Res.string.bedikos_required_note)) },
            cancel = stringResource(Res.string.bedikos_keep),
            onConfirm = model.settings::remindOfBedikos,
        )
    // Turned off and on again before she leaves the page, by a slip of the finger, her own ticks come back.
    var ticked by remember { mutableStateOf(BedikahPlan.START) }
    val turn = { on: Boolean ->
        if (!on) ticked = plan
        model.settings.remindOfBedikos(if (on) ticked else BedikahPlan.NONE)
    }
    SwitchCard(
        stringResource(Res.string.section_reminders),
        !plan.keepsNone,
        turn,
        stringResource(Res.string.bedikos_explain),
    )
    if (plan.keepsNone) return
    CheckGrid(
        BedikahPlan.DAYS.toList(),
        BedikahTime.entries,
        { stringResource(DesignRes.string.day_number, it.toString()) },
        { slotName(it.slot) },
        { day, time -> time in plan.on(day) },
    ) { day, time, on ->
        val next = plan.keeping(day, time, on)
        if (plan.leavesOutARequiredDay(next)) leaveOut(next) else model.settings.remindOfBedikos(next)
    }
    if (model.offers(ReminderKind.BEDIKAH)) BedikahNotifications(model, platform)
}

/** The phone's reminders of the bedikos: the clock time of the morning one, and how long before sunset the other goes. */
@Composable
private fun BedikahNotifications(
    model: AppModel,
    platform: PhoneReminders,
) {
    val prefs = model.rememberNotificationPrefs()
    val allowed = model.rememberNotificationsAllowed(platform)
    ReminderSwitch(ReminderKind.BEDIKAH, prefs, model.settings::setNotificationPrefs) {
        if (!allowed) {
            PermissionRow(
                stringResource(Res.string.notif_allow),
                done = false,
                platform::requestNotifications,
            )
        }
        MorningBedikahTime(prefs, model.settings::setNotificationPrefs)
    }
}

/** The clock time of the morning bedikah's reminder. */
@Composable
internal fun MorningBedikahTime(
    prefs: NotificationPrefs,
    set: (NotificationPrefs) -> Unit,
) {
    val name = stringResource(Res.string.morning_bedikah)
    ChipsBlock(name, choices = false) { TimeChip(name, prefs.bedikahTime) { set(prefs.copy(bedikahTime = it)) } }
}

/** The time of the bedikah [name]; tapping it opens a time picker. */
@Composable
private fun TimeChip(
    name: String,
    time: LocalTime,
    onPick: (LocalTime) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Chip(timeText(time), { open = true })
    if (open) {
        TimeDialog(name, time) { picked ->
            if (picked != null) onPick(picked)
            open = false
        }
    }
}
