package app.fortyseah.ui.entry

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.fortyseah.data.StoredEntry
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.ui.model.TodayView
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.answer_niddah
import app.fortyseah.ui.res.answer_ok
import app.fortyseah.ui.res.answer_waiting
import app.fortyseah.ui.res.cancel
import app.fortyseah.ui.res.save
import app.fortyseah.ui.res.shailah_asked
import app.fortyseah.ui.res.shailah_title
import app.fortyseah.ui.text.shortDateText
import app.fortyseah.ui.text.statusText
import app.fortyseah.ui.text.timeText
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.color
import org.jetbrains.compose.resources.stringResource

/**
 * Records the rav's answer to a pending shailah. Each answer shows what it would change, from the engine's
 * preview, before it is saved. "Still waiting" keeps it pending.
 */
@Composable
fun ShailahScreen(
    shailah: StoredEntry,
    preview: (ShailahOutcome) -> TodayView?,
    onSave: (ShailahOutcome) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPalette.current
    var choice by remember { mutableStateOf(ShailahOutcome.PENDING) }
    val tz = shailah.place.timeZone
    Column(
        modifier
            .fillMaxSize()
            .background(
                color(p.background),
            ).safeDrawingPadding()
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
            val cancel = stringResource(Res.string.cancel)
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(color(p.surfaceMuted))
                    .clickable(role = Role.Button, onClick = onCancel)
                    .semantics { contentDescription = cancel },
                contentAlignment = Alignment.Center,
            ) { Text("✕", color = color(p.text)) }
            Text(
                stringResource(Res.string.shailah_title),
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(44.dp))
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(Res.string.shailah_asked, shortDateText(shailah.at, tz), timeText(shailah.at, tz)),
                style = MaterialTheme.typography.bodyMedium,
                color = color(p.textMuted),
            )
            listOf(
                ShailahOutcome.PENDING to Res.string.answer_waiting,
                ShailahOutcome.CONTINUE to Res.string.answer_ok,
                ShailahOutcome.NIDDAH to Res.string.answer_niddah,
            ).forEach { (outcome, name) ->
                val selected = outcome == choice
                val lines = preview(outcome)?.lines.orEmpty()
                Surface(
                    color = color(p.surface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, color(if (selected) p.shailah else p.border)),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(role = Role.RadioButton) { choice = outcome }
                            .semantics { this.selected = selected },
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(name),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                        lines.forEach { line ->
                            Text(
                                statusText(line, tz),
                                style = MaterialTheme.typography.bodySmall,
                                color = color(p.textMuted),
                            )
                        }
                    }
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(color(p.shailah))
                .clickable(role = Role.Button) { onSave(choice) },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(Res.string.save),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
        }
    }
}
