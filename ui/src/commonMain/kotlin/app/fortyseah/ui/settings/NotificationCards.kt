package app.fortyseah.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Platform
import app.fortyseah.ui.model.NotificationPrefs
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.parts.Chip
import app.fortyseah.ui.parts.ChipsBlock
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.OutlineButton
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
import app.fortyseah.ui.res.notif_bedikah_times
import app.fortyseah.ui.res.notif_bedikos
import app.fortyseah.ui.res.notif_hefsek
import app.fortyseah.ui.res.notif_lead
import app.fortyseah.ui.res.notif_locked
import app.fortyseah.ui.res.notif_mikvah
import app.fortyseah.ui.res.notif_mikvah_lead
import app.fortyseah.ui.res.notif_onah
import app.fortyseah.ui.res.shabbos_explain
import app.fortyseah.ui.res.shabbos_lead
import app.fortyseah.ui.res.shabbos_status
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.theme.Space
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
    if (!platform.notificationsAllowed) {
        OutlineButton(
            stringResource(Res.string.notif_allow),
            platform::requestNotifications,
            Modifier.fillMaxWidth().padding(vertical = Space.Small),
        )
    }
    Note(stringResource(Res.string.notif_locked))
    // The status before Shabbos and Yom Tov has a card of its own.
    (ReminderKind.entries - ReminderKind.REST_STATUS).forEach { kind ->
        ReminderSwitch(kind, prefs, model::setNotificationPrefs) {
            val perDay = remember(model.revision) { model.halachic().separation.bedikosPerDay }
            ChipsBlock(stringResource(Res.string.notif_bedikah_times), choices = false) {
                prefs.bedikahTimes.take(perDay).forEachIndexed { index, time ->
                    TimeChip(time) { picked ->
                        model.setNotificationPrefs(
                            prefs.copy(bedikahTimes = prefs.bedikahTimes.toMutableList().also { it[index] = picked }),
                        )
                    }
                }
            }
        }
    }
}

/**
 * One kind of reminder: its switch and, while on, how long before; [atTimes] stands in for that for the bedikos,
 * which go at clock times.
 */
@Composable
private fun ReminderSwitch(
    kind: ReminderKind,
    prefs: NotificationPrefs,
    set: (NotificationPrefs) -> Unit,
    atTimes: @Composable () -> Unit = {},
) {
    val (title, leadTitle) = reminderTitles(kind)
    SwitchCard(stringResource(title), prefs.on(kind), { set(prefs.with(kind, it)) }) {
        if (leadTitle == null) {
            atTimes()
        } else {
            ChipsBlock(stringResource(leadTitle)) {
                LEADS.forEach { (lead, name) ->
                    Chip(stringResource(name), { set(prefs.withLead(kind, lead)) }, selected = lead == prefs.lead(kind))
                }
            }
        }
    }
}

/** A kind's switch title, and the title over its lead times (none for the bedikos). */
private fun reminderTitles(kind: ReminderKind): Pair<StringResource, StringResource?> =
    when (kind) {
        ReminderKind.HEFSEK -> Res.string.notif_hefsek to Res.string.notif_lead
        ReminderKind.ONAH -> Res.string.notif_onah to Res.string.notif_lead
        ReminderKind.BEDIKAH -> Res.string.notif_bedikos to null
        ReminderKind.MIKVAH -> Res.string.notif_mikvah to Res.string.notif_mikvah_lead
        ReminderKind.REST_STATUS -> Res.string.shabbos_status to Res.string.shabbos_lead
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

/** The Discreet wording card: the user's own words for every notification, even unlocked. */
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
