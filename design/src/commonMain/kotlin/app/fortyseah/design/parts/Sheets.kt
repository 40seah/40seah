package app.fortyseah.design.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import kotlinx.coroutines.launch
import androidx.compose.material3.BottomSheet as MaterialBottomSheet

/**
 * The entry screen's page, a task to finish or cancel: Close and a small title, a scrolling body and a pinned [footer],
 * which may scroll after the body ([footerScrolls]) in less than its [footerRoom]. [onTap] gets taps no control takes.
 */
@Composable
fun SheetPage(
    title: String,
    onClose: () -> Unit,
    onTap: () -> Unit,
    footer: @Composable () -> Unit,
    footerScrolls: Boolean,
    footerRoom: Dp,
    body: @Composable () -> Unit,
) {
    val quiet = remember { MutableInteractionSource() }
    BoxWithConstraints(Modifier.clickable(interactionSource = quiet, indication = null, onClick = onTap).wholePage()) {
        PageFrame(
            top = {
                Box(Modifier.pageSides().padding(top = Space.Page)) { PageHeader(title, onClose, sheet = true) }
            },
            bottom = footer,
            bottomScrolls = footerScrolls && maxHeight < footerRoom * LocalDensity.current.fontScale,
        ) {
            Column(
                Modifier.padding(top = Space.Page),
                verticalArrangement = Arrangement.spacedBy(Space.Section),
            ) { body() }
        }
    }
}

/**
 * A sheet that rises from the foot, such as the day card, sent away by [onClose]; a tapped term opens in its place.
 * With a [title], Close (lowering it as a swipe does) and the title head it, and [content] scrolls in a page's margins.
 */
@Composable
fun BottomSheet(
    onClose: () -> Unit,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) = ExplainingSheet(onClose, null, title, content)

/** A [BottomSheet] that opens on [start] when given: the card of explanations [Explained] shows. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExplainingSheet(
    onClose: () -> Unit,
    start: ExplainPage?,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    val lower: () -> Unit = { scope.launch { state.hide() }.invokeOnCompletion { onClose() } }
    val paper = color(LocalPalette.current.background)
    val sheet: @Composable ColumnScope.() -> Unit = {
        ExplanationHost(start, lower) {
            if (title == null) {
                content()
            } else {
                Box(Modifier.pageSides()) { PageHeader(title, lower, sheet = true) }
                Column(
                    Modifier.scrollingPage(),
                    verticalArrangement = Arrangement.spacedBy(Space.Medium),
                    content = content,
                )
            }
        }
    }
    if (LocalShowcase.current == null) {
        // Kept below the top inset Material pads by: a sheet that rises into it grows while settling, and Material's
        // drag then never stops animating and takes every tap in the sheet.
        ModalBottomSheet(
            onClose,
            Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
            sheetState = state,
            containerColor = paper,
            content = sheet,
        )
    } else {
        // In a picture of the app the sheet rises inside the picture, not in a window over the phone.
        LaunchedEffect(state) { state.show() }
        Box(Modifier.fillMaxSize().background(BottomSheetDefaults.ScrimColor), Alignment.TopCenter) {
            ShowcasedSheet {
                MaterialBottomSheet(
                    state = state,
                    onDismissRequest = onClose,
                    backHandlerEnabled = false,
                    containerColor = paper,
                    content = sheet,
                )
            }
        }
    }
}
