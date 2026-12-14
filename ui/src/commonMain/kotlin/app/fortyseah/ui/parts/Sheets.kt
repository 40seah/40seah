package app.fortyseah.ui.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.cancel
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import org.jetbrains.compose.resources.stringResource

/**
 * [footer] is pinned clear of the system bars and cutout. [onTap] gets taps no control takes (to pause a
 * countdown).
 */
@Composable
internal fun SheetPage(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null,
    bodySpacing: Dp = Space.Medium,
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
            .padding(start = Space.Large, end = Space.Large, top = Space.Page, bottom = Space.Section),
    ) {
        SheetHeader(title, onClose)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(top = Space.Page),
            verticalArrangement = Arrangement.spacedBy(bodySpacing),
        ) { body() }
        footer()
    }
}

/** The top of a full-screen sheet: a round close button and the centered [title]. */
@Composable
private fun SheetHeader(
    title: String,
    onCancel: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().heightIn(min = Sizes.Touch), verticalAlignment = Alignment.CenterVertically) {
        IconAction(LineIcon.CLOSE, stringResource(Res.string.cancel), onCancel, filled = true)
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Spacer(Modifier.width(Sizes.Touch))
    }
}

/** A sheet that rises from the foot of the screen, such as the day card; [onClose] runs when it is sent away. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheet(
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) = ModalBottomSheet(onClose, containerColor = color(LocalPalette.current.background), content = content)
