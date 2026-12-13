package app.fortyseah.ui.entry

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.cancel
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.color
import org.jetbrains.compose.resources.stringResource

/**
 * A full-screen sheet: the header with its close button and [title], a scrolling [body], and a [footer] pinned
 * under it, clear of the status bar, the camera cutout and the navigation bar. [onTap] gets a tap anywhere that no
 * control takes (the entry screen and the shailah card pause their countdown on it).
 */
@Composable
internal fun SheetPage(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null,
    bodyTop: Dp = 28.dp,
    bodySpacing: Dp = 12.dp,
    footer: @Composable () -> Unit = {},
    body: @Composable () -> Unit,
) {
    val p = LocalPalette.current
    val quiet = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxSize()
            .background(color(p.background))
            .then(
                if (onTap !=
                    null
                ) {
                    Modifier.clickable(interactionSource = quiet, indication = null, onClick = onTap)
                } else {
                    Modifier
                },
            ).safeDrawingPadding()
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp),
    ) {
        SheetHeader(title, onClose)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = bodyTop),
            verticalArrangement = Arrangement.spacedBy(bodySpacing),
        ) { body() }
        footer()
    }
}

/** The top of a full-screen sheet: a round close button and the centered [title]. */
@Composable
internal fun SheetHeader(
    title: String,
    onCancel: () -> Unit,
) {
    val p = LocalPalette.current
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
        ) {
            val ink = color(p.text)
            Canvas(Modifier.size(18.dp)) {
                val a = size.width * 0.25f
                val b = size.width * 0.75f
                drawLine(ink, Offset(a, a), Offset(b, b), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(ink, Offset(b, a), Offset(a, b), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Spacer(Modifier.width(44.dp))
    }
}
