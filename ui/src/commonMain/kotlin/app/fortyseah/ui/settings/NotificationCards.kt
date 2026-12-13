package app.fortyseah.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Platform
import app.fortyseah.ui.model.NotificationPrefs
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.cancel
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
import app.fortyseah.ui.res.submit
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** The Notifications card: each kind of reminder with its switch and how long before. */
@Composable
fun NotificationChoices(
    model: AppModel,
    platform: Platform,
) {
    val p = LocalPalette.current
    val prefs = remember(model.revision) { model.notificationPrefs() }
    val set: (NotificationPrefs) -> Unit = model::setNotificationPrefs
    if (!platform.notificationsAllowed) {
        OutlinedButton(
            onClick = platform::requestNotifications,
            modifier = Modifier.fillMaxWidth().padding(vertical = Space.Small),
        ) {
            Text(stringResource(Res.string.notif_allow), color = color(p.text))
        }
    }
    Note(stringResource(Res.string.notif_locked))

    Section(null) {
        ToggleRow(stringResource(Res.string.notif_hefsek), prefs.hefsek, { set(prefs.copy(hefsek = it)) })
        if (prefs.hefsek) {
            LeadChoices(stringResource(Res.string.notif_lead), prefs.hefsekLead) { set(prefs.copy(hefsekLead = it)) }
        }
    }
    Section(null) {
        ToggleRow(stringResource(Res.string.notif_onah), prefs.onah, { set(prefs.copy(onah = it)) })
        if (prefs.onah) {
            LeadChoices(stringResource(Res.string.notif_lead), prefs.onahLead) { set(prefs.copy(onahLead = it)) }
        }
    }
    Section(null) {
        ToggleRow(stringResource(Res.string.notif_bedikos), prefs.bedikos, { set(prefs.copy(bedikos = it)) })
        if (prefs.bedikos) {
            val perDay = remember(model.revision) { model.halachic().separation.bedikosPerDay }
            ChipsBlock(stringResource(Res.string.notif_bedikah_times)) {
                prefs.bedikahTimes.take(perDay).forEachIndexed { index, time ->
                    TimeChip(time) { picked ->
                        set(prefs.copy(bedikahTimes = prefs.bedikahTimes.toMutableList().also { it[index] = picked }))
                    }
                }
            }
        }
    }
    Section(null) {
        ToggleRow(stringResource(Res.string.notif_mikvah), prefs.mikvah, { set(prefs.copy(mikvah = it)) })
        if (prefs.mikvah) {
            LeadChoices(stringResource(Res.string.notif_mikvah_lead), prefs.mikvahLead) {
                set(prefs.copy(mikvahLead = it))
            }
        }
    }
}

/** The Shabbos mode card: nothing during Shabbos and Yom Tov, and the one status notification before. */
@Composable
fun ShabbosChoices(model: AppModel) {
    val prefs = remember(model.revision) { model.notificationPrefs() }
    Note(stringResource(Res.string.shabbos_explain))
    Section(null) {
        ToggleRow(stringResource(Res.string.shabbos_status), prefs.restStatus, {
            model.setNotificationPrefs(prefs.copy(restStatus = it))
        })
        if (prefs.restStatus) {
            LeadChoices(stringResource(Res.string.shabbos_lead), prefs.restLead) {
                model.setNotificationPrefs(prefs.copy(restLead = it))
            }
        }
    }
}

/** The Discreet wording card: the user's own words for every notification, even unlocked. */
@Composable
fun DiscreetChoices(model: AppModel) {
    val prefs = remember(model.revision) { model.notificationPrefs() }
    var text by remember { mutableStateOf(prefs.discreetText) }
    Note(stringResource(Res.string.discreet_explain))
    Section(null) {
        ToggleRow(stringResource(Res.string.discreet_on), prefs.discreet, {
            model.setNotificationPrefs(prefs.copy(discreet = it, discreetText = text))
        })
    }
    if (prefs.discreet) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it.take(MAX_WORDING)
                model.setNotificationPrefs(prefs.copy(discreetText = text))
            },
            singleLine = true,
            label = { Text(stringResource(Res.string.discreet_text)) },
            modifier = Modifier.fillMaxWidth().padding(vertical = Space.Small),
        )
    }
}

/** How long before, as chips under the switch it belongs to. */
@Composable
private fun LeadChoices(
    title: String,
    current: Duration,
    onPick: (Duration) -> Unit,
) = ChipsBlock(title) {
    NotificationPrefs.LEAD_CHOICES.forEach { lead ->
        FilterChip(selected = lead == current, onClick = { onPick(lead) }, label = { Text(leadText(lead)) })
    }
}

/** A row of chips in a section, under a muted [title]. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipsBlock(
    title: String,
    chips: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(start = Space.Large, end = Space.Large, bottom = Space.Small)) {
        Text(title, style = MaterialTheme.typography.bodySmall, color = color(LocalPalette.current.textMuted))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.Small)) { chips() }
    }
}

@Composable
private fun leadText(lead: Duration): String =
    stringResource(
        when (lead) {
            15.minutes -> Res.string.lead_15m
            30.minutes -> Res.string.lead_30m
            1.hours -> Res.string.lead_1h
            2.hours -> Res.string.lead_2h
            else -> Res.string.lead_3h
        },
    )

/** A bedikah time; tapping it opens a time picker. */
@Composable
private fun TimeChip(
    time: LocalTime,
    onPick: (LocalTime) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    FilterChip(selected = false, onClick = { open = true }, label = { Text(timeText(time)) })
    if (open) {
        TimeDialog(time) { picked ->
            if (picked != null) onPick(picked)
            open = false
        }
    }
}

private const val MAX_WORDING = 60
