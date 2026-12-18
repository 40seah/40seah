package app.fortyseah.ui.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color

/**
 * [footer] is pinned clear of the system bars and cutout. [onTap] gets taps no control takes (to pause a
 * countdown).
 */
@Composable
fun SheetPage(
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
        PageHeader(title, onClose, sheet = true)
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

/**
 * A sheet that rises from the foot of the screen, such as the day card; [onClose] runs when it is sent away. A term
 * tapped in it opens in its place, as a second sheet cannot rise over it.
 */
@Composable
fun BottomSheet(
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) = ExplainingSheet(onClose, null, content)

/** A [BottomSheet] that opens on [start] when given: the card of explanations [Explained] shows. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExplainingSheet(
    onClose: () -> Unit,
    start: ExplainPage?,
    content: @Composable ColumnScope.() -> Unit,
) = ModalBottomSheet(onClose, containerColor = color(LocalPalette.current.background)) {
    ExplanationHost(start, onClose) { content() }
}
