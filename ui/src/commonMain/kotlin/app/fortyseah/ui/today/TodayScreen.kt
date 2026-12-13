package app.fortyseah.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.ui.JustSaved
import app.fortyseah.ui.TodayState
import app.fortyseah.ui.model.Action
import app.fortyseah.ui.model.Ring
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.date_line
import app.fortyseah.ui.res.deleted_line
import app.fortyseah.ui.res.location_allow
import app.fortyseah.ui.res.location_needed
import app.fortyseah.ui.res.open_shailah
import app.fortyseah.ui.res.record_action
import app.fortyseah.ui.res.saved_line
import app.fortyseah.ui.res.undo
import app.fortyseah.ui.text.hebrewDateText
import app.fortyseah.ui.text.statusText
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.text.typeName
import app.fortyseah.ui.text.weekdayText
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.color
import org.jetbrains.compose.resources.stringResource

/**
 * The Today screen: a small date line, the round button with its status ring, and at most two lines of status.
 * [state] is null when there is no place yet to work out times for; the button still records a sighting.
 */
@Composable
fun TodayScreen(
    state: TodayState?,
    onPress: (Action) -> Unit,
    canRequestLocation: Boolean,
    onRequestLocation: () -> Unit,
    justSaved: JustSaved?,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Text(
                state?.let {
                    stringResource(Res.string.date_line, weekdayText(it.weekday), hebrewDateText(it.hebrewDate))
                } ?: "",
                style = MaterialTheme.typography.bodyMedium,
                color = color(p.textMuted),
                modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 28.dp).heightIn(min = 20.dp),
            )
            Column(
                Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterVertically),
            ) {
                val action = state?.view?.action ?: Action.SIGHTING
                val label = actionLabel(action)
                RoundButton(
                    action = action,
                    label = label,
                    description =
                        if (action == Action.SHAILAH) {
                            stringResource(Res.string.open_shailah)
                        } else {
                            stringResource(Res.string.record_action, label)
                        },
                    ring = state?.view?.ring ?: Ring.Countdown(1f),
                    onClick = { onPress(action) },
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 28.dp).heightIn(min = 48.dp),
                ) {
                    if (state == null) {
                        Text(
                            stringResource(Res.string.location_needed),
                            style = MaterialTheme.typography.bodySmall,
                            color = color(p.textMuted),
                            textAlign = TextAlign.Center,
                        )
                        if (canRequestLocation) {
                            TextButton(onClick = onRequestLocation) { Text(stringResource(Res.string.location_allow)) }
                        }
                    } else {
                        val tz = state.place.timeZone
                        state.view.lines.forEachIndexed { i, line ->
                            Text(
                                statusText(line, tz),
                                style =
                                    if (i ==
                                        0
                                    ) {
                                        MaterialTheme.typography.titleMedium
                                    } else {
                                        MaterialTheme.typography.bodySmall
                                    },
                                color = color(if (i == 0) p.text else p.textMuted),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
        if (justSaved != null) {
            UndoBar(justSaved, onUndo, Modifier.align(Alignment.BottomCenter).padding(20.dp))
        }
    }
}

/** The button's quiet label: the name of the entry it records. */
@Composable
fun actionLabel(action: Action): String =
    typeName(
        when (action) {
            Action.SIGHTING -> EntryType.SIGHTING
            Action.HEFSEK -> EntryType.HEFSEK
            Action.MIKVAH -> EntryType.MIKVAH
            Action.SHAILAH -> EntryType.SHAILAH
        },
    )

/** "Sighting · 2:14 PM   Undo", for about 10 seconds after an entry saves. */
@Composable
fun UndoBar(
    saved: JustSaved,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    Surface(
        color = color(p.snackbar),
        contentColor = color(p.onSnackbar),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            Modifier.height(56.dp).padding(start = 18.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(
                    if (saved.deleted) Res.string.deleted_line else Res.string.saved_line,
                    typeName(saved.type),
                    timeText(saved.at, saved.place.timeZone),
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.padding(4.dp))
            TextButton(onClick = onUndo) {
                Text(
                    stringResource(Res.string.undo),
                    color = color(p.snackbarAction),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
