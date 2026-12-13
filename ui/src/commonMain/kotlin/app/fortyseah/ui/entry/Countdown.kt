package app.fortyseah.ui.entry

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.ui.model.AutoSave
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.hint_counting
import app.fortyseah.ui.res.hint_paused
import app.fortyseah.ui.res.submit_seconds
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.color
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.TimeSource

/** While [running], reports the time passed to [onTick] about ten times a second, for an auto-save countdown. */
@Composable
internal fun CountdownTicker(
    running: Boolean,
    onTick: (Duration) -> Unit,
) {
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = TimeSource.Monotonic.markNow()
        while (isActive) {
            delay(TICK_MS)
            val mark = TimeSource.Monotonic.markNow()
            onTick(mark - last)
            last = mark
        }
    }
}

/**
 * The hint over the save button and the button itself, whose fill shows the countdown, filled in [type]'s color.
 * [hint] defaults to the countdown's own ("Saving automatically…" or "Paused…", nothing when auto-save is off);
 * [idleLabel] shows on the button when it is not counting. [below] goes under the button (Delete, Not yet).
 */
@Composable
internal fun CountdownArea(
    autoSave: AutoSave,
    type: EntryType,
    enabled: Boolean,
    idleLabel: String,
    onClick: () -> Unit,
    hint: String? = countdownHint(autoSave),
    below: @Composable () -> Unit = {},
) {
    val p = LocalPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            hint.orEmpty(),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
            color = color(p.textMuted),
            textAlign = TextAlign.Center,
            modifier = Modifier.heightIn(min = 18.dp),
        )
        val seconds = autoSave.secondsShown
        val label =
            if (seconds != null && enabled) stringResource(Res.string.submit_seconds, seconds.toString()) else idleLabel
        Box(
            Modifier
                .fillMaxWidth()
                .height(60.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(color(p.fill(type)).copy(alpha = if (enabled) 1f else 0.4f))
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            // The part of the countdown already passed, darker, filling in the reading direction.
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            Box(
                Modifier
                    .align(if (rtl) Alignment.CenterEnd else Alignment.CenterStart)
                    .fillMaxHeight()
                    .fillMaxWidth(autoSave.progress)
                    .background(Color.Black.copy(alpha = 0.22f)),
            )
            Text(
                label,
                color = color(p.onFill(type)),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
        }
        below()
    }
}

/** "Saving automatically · tap anywhere to edit" while counting, "Paused…" after a tap; null when auto-save is off. */
@Composable
internal fun countdownHint(autoSave: AutoSave): String? =
    when {
        autoSave.total == null -> null
        autoSave.running -> stringResource(Res.string.hint_counting)
        else -> stringResource(Res.string.hint_paused)
    }

private const val TICK_MS = 100L
