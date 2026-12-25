package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Flag
import app.fortyseah.ui.Platform
import app.fortyseah.ui.model.DAY_SLOTS
import app.fortyseah.ui.model.NotificationPrefs
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.parts.Chip
import app.fortyseah.ui.parts.ChipsBlock
import app.fortyseah.ui.parts.LineField
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.RowFrame
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.parts.SwitchCard
import app.fortyseah.ui.parts.TimeDialog
import app.fortyseah.ui.parts.ToggleRow
import app.fortyseah.ui.rememberFlag
import app.fortyseah.ui.rememberFromPhone
import app.fortyseah.ui.rememberHalachic
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.discreet_explain
import app.fortyseah.ui.res.discreet_on
import app.fortyseah.ui.res.discreet_text
import app.fortyseah.ui.res.lead_15m
import app.fortyseah.ui.res.lead_1h
import app.fortyseah.ui.res.lead_2h
import app.fortyseah.ui.res.lead_30m
import app.fortyseah.ui.res.lead_3h
import app.fortyseah.ui.res.notif_allow
import app.fortyseah.ui.res.notif_bedikos_none
import app.fortyseah.ui.res.notif_keep
import app.fortyseah.ui.res.notif_keep_how
import app.fortyseah.ui.res.notif_locked
import app.fortyseah.ui.res.notif_never_sleeping
import app.fortyseah.ui.res.notif_never_sleeping_added
import app.fortyseah.ui.res.shabbos_explain
import app.fortyseah.ui.text.onOff
import app.fortyseah.ui.text.slotName
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.ui.theme.LineIconView
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.color
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** The Notifications card: each kind of reminder with its switch and how long before. */
@Composable
fun NotificationChoices(
    model: AppModel,
    platform: Platform,
) {
    val prefs = remember(model.revision) { model.notificationPrefs() }
    ReminderPermissions(model, platform)
    // The status before Shabbos and Yom Tov has a card of its own; what only she does is not for another's phone.
    val hers = if (model.viewing) setOf(ReminderKind.HEFSEK, ReminderKind.BEDIKAH) else emptySet()
    (ReminderKind.entries - ReminderKind.REST_STATUS - hers).forEach { kind ->
        if (kind == ReminderKind.BEDIKAH) {
            BedikahSwitch(model, prefs)
        } else {
            ReminderSwitch(kind, prefs, model::setNotificationPrefs)
        }
    }
}

/**
 * What the phone has to allow for reminders to come and keep coming, each line opening the phone's own page until it
 * is done, or until she says so where the app cannot read it; then what a locked phone shows.
 */
@Composable
fun ReminderPermissions(
    model: AppModel,
    platform: Platform,
) {
    Section(null) {
        val allowed = model.rememberNotificationsAllowed(platform)
        PermissionRow(Res.string.notif_allow, allowed, platform::requestNotifications)
        if (allowed) {
            model.rememberFromPhone { platform.pausesWhenUnused }?.let { pauses ->
                PermissionRow(Res.string.notif_keep, !pauses, platform::openPauseSetting, Res.string.notif_keep_how)
            }
            if (platform.hasNeverSleepingList) {
                ListRow(stringResource(Res.string.notif_never_sleeping), onClick = platform::openNeverSleepingList)
                ToggleRow(
                    stringResource(Res.string.notif_never_sleeping_added),
                    model.rememberFlag(Flag.NEVER_SLEEPING),
                    { model.setFlag(Flag.NEVER_SLEEPING, it) },
                )
            }
        }
    }
    Note(stringResource(Res.string.notif_locked))
}

/** Whether the phone lets reminders come. */
@Composable
internal fun AppModel.rememberNotificationsAllowed(platform: Platform): Boolean =
    rememberFromPhone { platform.notificationsAllowed == true }

/** Something for the phone to allow: a tap opens where, told [how]; once [done], a check and no tap. */
@Composable
private fun PermissionRow(
    title: StringResource,
    done: Boolean,
    onOpen: () -> Unit,
    how: StringResource? = null,
) {
    if (!done) return ListRow(stringResource(title), detail = how?.let { stringResource(it) }, onClick = onOpen)
    val on = onOff(true)
    RowFrame(stringResource(title), Modifier.semantics(mergeDescendants = true) { stateDescription = on }) {
        LineIconView(LineIcon.CHECK, color(LocalPalette.current.text))
    }
}

/**
 * The bedikos' reminders: the clock time of the first, and how long before sunset the second of two goes. With one
 * a day there is no lead.
 */
@Composable
private fun BedikahSwitch(
    model: AppModel,
    prefs: NotificationPrefs,
) {
    // With none kept (ADR 0088), say why none comes and where to tick them.
    val note = stringResource(Res.string.notif_bedikos_none).takeIf { model.rememberHalachic().bedikos.keepsNone }
    ReminderSwitch(ReminderKind.BEDIKAH, prefs, model::setNotificationPrefs, note) {
        ChipsBlock(slotName(DAY_SLOTS.first()), choices = false) {
            TimeChip(prefs.bedikahTime) { model.setNotificationPrefs(prefs.copy(bedikahTime = it)) }
        }
    }
}

/** One kind of reminder: its switch and, while on, [atTimes] if any and how long before. */
@Composable
private fun ReminderSwitch(
    kind: ReminderKind,
    prefs: NotificationPrefs,
    set: (NotificationPrefs) -> Unit,
    note: String? = null,
    atTimes: @Composable () -> Unit = {},
) {
    SwitchCard(stringResource(kind.title), prefs.on(kind), { set(prefs.turned(kind, it)) }, note) {
        atTimes()
        ChipsBlock(stringResource(kind.leadTitle)) {
            LEADS.forEach { (lead, name) ->
                Chip(stringResource(name), { set(prefs.withLead(kind, lead)) }, selected = lead == prefs.lead(kind))
            }
        }
    }
}

/** The lead times offered, with their names. */
private val LEADS =
    listOf(
        15.minutes to Res.string.lead_15m,
        30.minutes to Res.string.lead_30m,
        1.hours to Res.string.lead_1h,
        2.hours to Res.string.lead_2h,
        3.hours to Res.string.lead_3h,
    )

/** The Shabbos mode card: nothing during Shabbos and Yom Tov, and the one status notification before. */
@Composable
fun ShabbosChoices(model: AppModel) {
    val prefs = remember(model.revision) { model.notificationPrefs() }
    Note(stringResource(Res.string.shabbos_explain))
    ReminderSwitch(ReminderKind.REST_STATUS, prefs, model::setNotificationPrefs)
}

/** The Hide notification details card: the user's own words, or "Reminder", for every notification, even unlocked. */
@Composable
fun DiscreetChoices(model: AppModel) {
    val prefs = remember(model.revision) { model.notificationPrefs() }
    var text by remember { mutableStateOf(prefs.discreetText) }
    Note(stringResource(Res.string.discreet_explain))
    SwitchCard(stringResource(Res.string.discreet_on), prefs.discreet, {
        model.setNotificationPrefs(prefs.copy(discreet = it, discreetText = text))
    })
    if (prefs.discreet) {
        LineField(text, stringResource(Res.string.discreet_text)) {
            text = it.take(MAX_WORDING)
            model.setNotificationPrefs(prefs.copy(discreetText = text))
        }
    }
}

/** A bedikah time; tapping it opens a time picker. */
@Composable
private fun TimeChip(
    time: LocalTime,
    onPick: (LocalTime) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Chip(timeText(time), { open = true })
    if (open) {
        TimeDialog(time) { picked ->
            if (picked != null) onPick(picked)
            open = false
        }
    }
}

private const val MAX_WORDING = 60
