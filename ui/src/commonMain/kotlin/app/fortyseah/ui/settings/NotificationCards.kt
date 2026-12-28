package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import app.fortyseah.data.slot
import app.fortyseah.design.parts.Chip
import app.fortyseah.design.parts.ChipsBlock
import app.fortyseah.design.parts.LineField
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.RowFrame
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.SwitchCard
import app.fortyseah.design.parts.ToggleRow
import app.fortyseah.design.res.two_parts
import app.fortyseah.design.text.onOff
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.color
import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.PhoneReminders
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.NotificationPrefs
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.rememberFlag
import app.fortyseah.ui.rememberFromPhone
import app.fortyseah.ui.rememberHalachic
import app.fortyseah.ui.rememberNotificationPrefs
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
import app.fortyseah.ui.res.notif_keep
import app.fortyseah.ui.res.notif_keep_how
import app.fortyseah.ui.res.notif_locked
import app.fortyseah.ui.res.notif_never_sleeping
import app.fortyseah.ui.res.notif_never_sleeping_added
import app.fortyseah.ui.res.notif_onah_note
import app.fortyseah.ui.res.notify_bedikah_after_onah
import app.fortyseah.ui.res.shabbos_explain
import app.fortyseah.ui.text.slotName
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import app.fortyseah.design.res.Res as DesignRes

/** The Notifications card: each kind of reminder with its switch and how long before. */
@Composable
fun NotificationChoices(
    model: AppModel,
    platform: PhoneReminders,
) {
    val prefs = model.rememberNotificationPrefs()
    val rules = model.rememberHalachic().vestos
    ReminderPermissions(model, platform)
    ReminderKind.entries.filter { it.card == CardKind.NOTIFICATIONS && model.offers(it) }.forEach { kind ->
        // The bedikah after an onah is hers, so only her phone reminds of it: in the morning, where that is best.
        val bedikahToo = kind == ReminderKind.ONAH && !model.viewing
        val note = Res.string.notif_onah_note.takeIf { bedikahToo }
        ReminderSwitch(kind, prefs, model.settings::setNotificationPrefs, note) {
            if (bedikahToo && rules.beinonisBedikahDays.bestTheNextDay) {
                val name =
                    stringResource(
                        DesignRes.string.two_parts,
                        stringResource(Res.string.notify_bedikah_after_onah),
                        slotName(BedikahTime.MORNING.slot),
                    )
                MorningBedikahTime(name, prefs, model.settings::setNotificationPrefs)
            }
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
    platform: PhoneReminders,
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
internal fun AppModel.rememberNotificationsAllowed(platform: PhoneReminders): Boolean =
    rememberFromPhone { platform.notificationsAllowed == true }

/** Something for the phone to allow: a tap opens where, told [how]; once [done], a check and no tap. */
@Composable
internal fun PermissionRow(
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

/** One kind of reminder: its switch and, while on, [atTimes] if any and how long before. */
@Composable
internal fun ReminderSwitch(
    kind: ReminderKind,
    prefs: NotificationPrefs,
    set: (NotificationPrefs) -> Unit,
    note: StringResource? = null,
    atTimes: @Composable () -> Unit = {},
) {
    val label = stringResource(kind.title)
    SwitchCard(label, prefs.on(kind), { set(prefs.turned(kind, it)) }, note?.let { stringResource(it) }) {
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
    val prefs = model.rememberNotificationPrefs()
    Note(stringResource(Res.string.shabbos_explain))
    ReminderSwitch(ReminderKind.REST_STATUS, prefs, model.settings::setNotificationPrefs)
}

/** The Hide notification details card: the user's own words, or "Reminder", for every notification, even unlocked. */
@Composable
fun DiscreetChoices(model: AppModel) {
    val prefs = model.rememberNotificationPrefs()
    var text by remember { mutableStateOf(prefs.discreetText) }
    Note(stringResource(Res.string.discreet_explain))
    SwitchCard(stringResource(Res.string.discreet_on), prefs.discreet, {
        model.settings.setNotificationPrefs(prefs.copy(discreet = it, discreetText = text))
    })
    if (prefs.discreet) {
        LineField(text, stringResource(Res.string.discreet_text)) {
            text = it.take(MAX_WORDING)
            model.settings.setNotificationPrefs(prefs.copy(discreetText = text))
        }
    }
}

private const val MAX_WORDING = 60
