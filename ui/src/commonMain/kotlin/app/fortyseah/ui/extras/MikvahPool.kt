package app.fortyseah.ui.extras

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.linkOpener
import app.fortyseah.design.parts.sayChanges
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.motion
import app.fortyseah.shell.WhatsNew
import app.fortyseah.shell.WhatsNewSheet
import app.fortyseah.shell.release
import app.fortyseah.shell.res.whats_new
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.Platform
import app.fortyseah.ui.REPOSITORY
import app.fortyseah.ui.changelogs
import app.fortyseah.ui.model.status
import app.fortyseah.ui.repositoryFile
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.about_license
import app.fortyseah.ui.res.about_privacy
import app.fortyseah.ui.res.about_source
import app.fortyseah.ui.res.about_version
import app.fortyseah.ui.res.pool_count
import app.fortyseah.ui.res.pool_full
import app.fortyseah.ui.settings.CardRow
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.shell.res.Res as ShellRes

/** The seah of water a mikvah needs, and the taps on the version that fill the pool. */
const val SEAH = 40

private val LINKS =
    listOf(
        Res.string.about_source to REPOSITORY,
        Res.string.about_privacy to repositoryFile("PRIVACY.md"),
    )

/**
 * About, whose [onReport] opens Report a problem. Each tap on the version pours one seah into a small pool; at [SEAH] it
 * ripples. Nothing is kept.
 */
@Composable
fun AboutChoices(
    platform: Platform,
    onReport: () -> Unit,
) {
    var seah by remember { mutableIntStateOf(0) }
    var whatsNew by remember { mutableStateOf(false) }
    val open = linkOpener()
    Section(null) {
        ListRow(
            stringResource(Res.string.about_version),
            value = platform.appVersion,
            onClick = { if (seah < SEAH) seah++ },
            opens = false,
        )
        if (platform.release.isNotEmpty()) {
            ListRow(stringResource(ShellRes.string.whats_new), onClick = {
                whatsNew =
                    true
            })
        }
        CardRow(CardKind.REPORT, onClick = onReport)
        LINKS.forEach { (title, url) -> ListRow(stringResource(title), onClick = { val _ = open(url) }) }
    }
    Note(stringResource(Res.string.about_license))
    if (seah > 0) MikvahPool(seah)
    if (whatsNew) WhatsNewSheet(WhatsNew(platform.release), changelogs) { whatsNew = false }
}

/** A pool [seah] fortieths full, with its count below, or a ripple and the full line at [SEAH]. */
@Composable
fun MikvahPool(seah: Int) {
    val p = LocalPalette.current
    val still = LocalReduceMotion.current
    val full = seah >= SEAH
    val level by animateFloatAsState(
        seah.coerceAtMost(SEAH) / SEAH.toFloat(),
        motion(MaterialTheme.motionScheme.fastSpatialSpec()),
    )
    val ripple = remember { Animatable(0f) }
    LaunchedEffect(full) {
        if (full && !still) {
            repeat(RIPPLES) {
                ripple.snapTo(0f)
                ripple.animateTo(1f, tween(900, easing = LinearEasing))
            }
        }
    }
    val water = color(p.status.mikvah)
    val edge = color(p.border)
    Column(
        Modifier.fillMaxWidth().padding(top = Space.Section),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.Medium),
    ) {
        Canvas(Modifier.size(width = 180.dp, height = 100.dp)) {
            val wall = 3.dp.toPx()
            val corner = CornerRadius(12.dp.toPx())
            val inner = Size(size.width - 2 * wall, size.height - 2 * wall)
            val top = wall + inner.height * (1f - level)
            clipRect(top = top) {
                drawRoundRect(water, Offset(wall, wall), inner, corner)
            }
            drawRoundRect(
                edge,
                Offset(wall / 2, wall / 2),
                Size(size.width - wall, size.height - wall),
                corner,
                Stroke(wall),
            )
            if (full) {
                // Rings spreading out from the middle of the surface; with motion off, one ring that stays.
                val t = if (still) 0.5f else ripple.value
                val center = Offset(size.width / 2, size.height / 2)
                val radius = t * inner.width / 2
                drawOval(
                    color(p.surface).copy(alpha = 0.7f * (1f - t)),
                    Offset(center.x - radius, center.y - radius * 0.35f),
                    Size(radius * 2, radius * 0.7f),
                    style = Stroke(2.dp.toPx()),
                )
            }
        }
        Text(
            if (full) stringResource(Res.string.pool_full) else stringResource(Res.string.pool_count, seah.toString()),
            style = MaterialTheme.typography.bodyMedium,
            color = color(if (full) p.text else p.textMuted),
            textAlign = TextAlign.Center,
            modifier = if (full) Modifier.sayChanges() else Modifier,
        )
    }
}

private const val RIPPLES = 3
