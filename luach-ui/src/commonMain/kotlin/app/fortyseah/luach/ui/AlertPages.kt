package app.fortyseah.luach.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.fortyseah.design.parts.BottomSheet
import app.fortyseah.design.parts.ChoiceRow
import app.fortyseah.design.parts.ChoiceSection
import app.fortyseah.design.parts.Choices
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.MainButton
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.OpenToggleRow
import app.fortyseah.design.parts.OutlineButton
import app.fortyseah.design.parts.QuietButton
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.WordsStepper
import app.fortyseah.design.parts.askFirst
import app.fortyseah.design.res.delete
import app.fortyseah.design.res.save
import app.fortyseah.design.res.two_parts
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.onOff
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.wordsText
import app.fortyseah.design.text.zmanName
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.alert_allow
import app.fortyseah.luach.ui.res.alert_another_shita
import app.fortyseah.luach.ui.res.alert_another_shita_note
import app.fortyseah.luach.ui.res.alert_delete
import app.fortyseah.luach.ui.res.alert_exact
import app.fortyseah.luach.ui.res.alert_exact_note
import app.fortyseah.luach.ui.res.alert_for_zman
import app.fortyseah.luach.ui.res.alert_how_long_omer
import app.fortyseah.luach.ui.res.alert_is_off
import app.fortyseah.luach.ui.res.alert_new
import app.fortyseah.luach.ui.res.alert_next
import app.fortyseah.luach.ui.res.alert_none_coming
import app.fortyseah.luach.ui.res.alert_not_allowed
import app.fortyseah.luach.ui.res.alert_pick_shita
import app.fortyseah.luach.ui.res.alert_shita
import app.fortyseah.luach.ui.res.alert_will_ring
import app.fortyseah.luach.ui.res.alert_your_shita
import app.fortyseah.luach.ui.res.alert_your_shita_note
import app.fortyseah.luach.ui.res.alert_zman
import app.fortyseah.luach.ui.res.alert_zman_off
import app.fortyseah.luach.ui.res.alerts_silent
import app.fortyseah.luach.ui.text.before
import app.fortyseah.luach.ui.text.how
import app.fortyseah.luach.ui.text.ringDayText
import app.fortyseah.luach.ui.text.title
import app.fortyseah.places.Place
import app.fortyseah.shell.PermissionRow
import app.fortyseah.shell.ReminderPermissions
import app.fortyseah.shell.rememberFromPhone
import app.fortyseah.shell.rememberNotificationsAllowed
import app.fortyseah.shell.res.how_long_before
import app.fortyseah.zmanim.Alert
import app.fortyseah.zmanim.AlertOf
import app.fortyseah.zmanim.DayZman
import app.fortyseah.zmanim.Ring
import app.fortyseah.zmanim.allShitos
import app.fortyseah.zmanim.ui.text.minutesText
import app.fortyseah.zmanim.ui.text.shitaText
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.shell.res.Res as ShellRes

/** His alerts, each with its switch and when it rings next, and what the phone has to allow for them. */
@Composable
internal fun AlertsPage(
    model: LuachModel,
    place: Place,
    now: Instant,
) {
    val alerts = remember(model.revision) { model.alerts.alerts }
    val isExact = model.rememberFromPhone { model.phone.exactAlarmsAllowed }
    val isHeldBack = !model.rememberNotificationsAllowed(model.phone) || !isExact
    Note(stringResource(Res.string.alerts_silent))
    if (alerts.isNotEmpty() && isHeldBack) Permissions(model, isExact)
    if (alerts.isNotEmpty()) Section(null) { alerts.forEach { AlertRow(model, it, place, now) } }
    OutlineButton(
        stringResource(Res.string.alert_new),
        { model.pages.push(LuachPage.OfAlert(model.newAlert(), isNew = true)) },
        Modifier.fillMaxWidth().padding(top = Space.Large),
    )
    if (alerts.isNotEmpty() && !isHeldBack) Permissions(model, isExact)
    HelpRow(model, HelpTopic.ALERTS)
}

@Composable
private fun Permissions(
    model: LuachModel,
    isExact: Boolean,
) = model.ReminderPermissions(
    model.phone,
    allow = stringResource(Res.string.alert_allow),
    isOnList = remember(model.revision) { model.onNeverSleepingList },
    setOnList = { model.onNeverSleepingList = it },
    why = stringResource(Res.string.alert_not_allowed),
) {
    if (!isExact) {
        PermissionRow(
            stringResource(Res.string.alert_exact),
            done = false,
            model.phone::openExactAlarmSetting,
            stringResource(Res.string.alert_exact_note),
        )
    }
}

@Composable
private fun AlertRow(
    model: LuachModel,
    alert: Alert,
    place: Place,
    now: Instant,
) {
    val name = zmanName(alert.of.title)
    val how = wordsText(alert.how)
    val next = rememberRings(model, alert, now, count = 1).firstOrNull()
    val isOff = remember(alert, model.revision) { model.shitos.isOff(alert.of) }
    val rings =
        when {
            !alert.isOn -> {
                onOff(false)
            }

            isOff -> {
                stringResource(Res.string.alert_zman_off)
            }

            next == null -> {
                stringResource(Res.string.alert_none_coming)
            }

            else -> {
                val time = timeText(next.at, place.timeZone)
                val at = stringResource(DesignRes.string.two_parts, ringDayText(next, place, now), time)
                stringResource(Res.string.alert_next, at)
            }
        }
    OpenToggleRow(
        name,
        note = "$how\n$rings",
        alert.isOn,
        onChange = { model.alerts.save(alert.copy(isOn = it)) },
        switchName = stringResource(DesignRes.string.two_parts, name, how),
        onClick = { model.pages.push(LuachPage.OfAlert(alert, isNew = false)) },
    )
}

/** The row on the sheet of [zman] that opens a new alert for it, or the one he has; of several it opens the list. */
@Composable
internal fun AlertsOfZman(
    model: LuachModel,
    zman: DayZman,
) {
    val his = remember(zman, model.revision) { model.alerts.of(zman) }
    val set = his.map { dateLineText(listOfNotNull(wordsText(it.how), if (it.isOn) null else onOff(false))) }
    ListRow(
        stringResource(Res.string.alert_for_zman),
        detail = set.joinToString("\n").ifEmpty { null },
        onClick = {
            model.openZman = null
            model.pages.push(
                when (his.size) {
                    0 -> LuachPage.OfAlert(model.newAlert(AlertOf.OfZman(zman)), isNew = true)
                    1 -> LuachPage.OfAlert(his.single(), isNew = false)
                    else -> LuachPage.Card.ALERTS
                },
            )
        },
    )
}

/** The next [count] times [alert] rings. */
@Composable
private fun rememberRings(
    model: LuachModel,
    alert: Alert,
    now: Instant,
    count: Int,
): List<Ring> = remember(alert, model.revision, now) { model.nextRings(alert, count) }

/** The alert of [page], to set and save, or to delete. */
@Composable
internal fun AlertPage(
    model: LuachModel,
    page: LuachPage.OfAlert,
    place: Place,
    now: Instant,
) {
    var alert by remember(page) { mutableStateOf(page.alert) }
    var isPicking by remember { mutableStateOf(false) }
    // How long before is the app's own number until he saves or changes it, and each zman starts with its own.
    var isAsItStarts by remember(page) { mutableStateOf(page.isNew) }
    val of = alert.of as? AlertOf.OfZman
    val choice =
        remember(of?.zman, model.revision) {
            of?.let { model.shitos.choice(it.zman) }?.takeIf { it.zman.allShitos.size > 1 }
        }
    var isByAnother by remember(page, of?.zman) {
        mutableStateOf(choice != null && (of?.shita != null || choice.chosen == null))
    }
    val isReady = !isByAnother || of?.shita != null
    if (!page.alert.isOn) Note(stringResource(Res.string.alert_is_off))
    if (model.shitos.isOff(alert.of)) {
        Note(stringResource(if (choice == null) Res.string.alert_zman_off else Res.string.alert_pick_shita))
    }
    Section(null) {
        ListRow(
            stringResource(Res.string.alert_zman),
            detail = zmanName(alert.of.title),
            onClick = { isPicking = true },
        )
    }
    if (choice != null) {
        choice.chosen?.let { his ->
            ChoiceSection(stringResource(Res.string.alert_shita)) {
                ChoiceRow(
                    stringResource(Res.string.alert_your_shita),
                    selected = !isByAnother,
                    onClick = {
                        isByAnother = false
                        alert = alert.copy(of = AlertOf.OfZman(choice.zman))
                    },
                    note = stringResource(Res.string.alert_your_shita_note, shitaText(his)),
                )
                ChoiceRow(
                    stringResource(Res.string.alert_another_shita),
                    selected = isByAnother,
                    onClick = { isByAnother = true },
                    note = stringResource(Res.string.alert_another_shita_note),
                )
            }
        }
        if (isByAnother) {
            // The question stands over the shitos themselves where he has none of his own to keep to.
            ChoiceSection(stringResource(Res.string.alert_shita).takeIf { choice.chosen == null }) {
                ShitaRows(model, choice, of?.shita, place, place.dateOf(now)) {
                    alert = alert.copy(of = AlertOf.OfZman(choice.zman, it))
                }
            }
        }
    }
    Section(stringResource(if (of == null) Res.string.alert_how_long_omer else ShellRes.string.how_long_before)) {
        val minutes = alert.minutes

        fun move(by: Int) {
            isAsItStarts = false
            alert = alert.copy(minutes = minutes + by)
        }
        WordsStepper(
            value = if (minutes == 0) wordsText(alert.before) else minutesText(minutes),
            canDown = minutes > Alert.MINUTES.first,
            canUp = minutes < Alert.MINUTES.last,
            onDown = { move(-Alert.MINUTES.step) },
            onUp = { move(Alert.MINUTES.step) },
        )
    }
    if (isReady) NextRings(model, alert, place, now)
    MainButton(
        stringResource(DesignRes.string.save),
        {
            model.setAlert(alert)
            model.pages.closeOnTop(page)
            // Also from a zman's sheet: it says when the alert rings next, and what the phone does not allow.
            model.pages.push(LuachPage.Card.ALERTS)
        },
        enabled = isReady,
        afterFields = true,
    )
    if (!page.isNew) {
        val delete =
            askFirst<Alert>(
                { stringResource(Res.string.alert_delete) },
                stringResource(DesignRes.string.delete),
                lines = { listOf(zmanName(it.of.title), wordsText(it.how)) },
            ) {
                model.alerts.remove(it)
                model.pages.closeOnTop(page)
            }
        QuietButton(
            stringResource(DesignRes.string.delete),
            { delete(page.alert) },
            Modifier.fillMaxWidth(),
            tint = color(LocalPalette.current.textMuted),
        )
    }
    if (isPicking) {
        PickWhat(alert.of, onClose = { isPicking = false }) {
            alert = alert.copy(of = it, minutes = if (isAsItStarts) Alert.firstMinutes(it) else alert.minutes)
        }
    }
}

@Composable
private fun NextRings(
    model: LuachModel,
    alert: Alert,
    place: Place,
    now: Instant,
) = Section(stringResource(Res.string.alert_will_ring)) {
    val rings = rememberRings(model, alert, now, SHOWN_AHEAD)
    if (rings.isEmpty()) {
        // As before havdalah, unless it is that the zman is off, which the page says above.
        val why = Res.string.alerts_silent.takeUnless { model.shitos.isOff(alert.of) }
        ListRow(stringResource(Res.string.alert_none_coming), detail = why?.let { stringResource(it) })
    }
    rings.forEach {
        ListRow(ringDayText(it, place, now), value = timeText(it.at, place.timeZone), valueAtEnd = true)
    }
}

private const val SHOWN_AHEAD = 5

/** Every zman and the Omer, for an alert that is [of] one of them. */
@Composable
private fun PickWhat(
    of: AlertOf,
    onClose: () -> Unit,
    onPick: (AlertOf) -> Unit,
) = BottomSheet(onClose, stringResource(Res.string.alert_zman)) {
    val picked = if (of is AlertOf.OfZman) AlertOf.OfZman(of.zman) else of
    Choices(AlertOf.ZMANIM.map { AlertOf.OfZman(it) } + AlertOf.OfOmer, picked, { zmanName(it.title) }) {
        if (it != picked) onPick(it)
        onClose()
    }
}
