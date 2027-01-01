package app.fortyseah.design.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldValue.Hidden
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldValue.Visible
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import app.fortyseah.design.theme.CapFontScale
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.design.theme.SHARED_ROW_FONT_SCALE
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.color
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** One of an app's tabs in a [TabFrame]: its name and its icon. */
interface FrameTab {
    val label: StringResource
    val icon: LineIcon
}

/** Each tap in the [TabFrame] on the tab whose page is on show, for that page; Material has no such callback. */
private val LocalTabTappedAgain = staticCompositionLocalOf<Flow<Unit>> { emptyFlow() }

/** Does [act] at each tap in the [TabFrame] on the tab whose page this is on, while it is on show. */
@Composable
fun OnTabTappedAgain(act: suspend () -> Unit) {
    val tappedAgain = LocalTabTappedAgain.current
    val does by rememberUpdatedState(act)
    // Launched, so that a finger that stops what one tap set going does not end the next.
    LaunchedEffect(tappedAgain) { tappedAgain.collect { launch { does() } } }
}

/**
 * [tabs], unless [showTabs] is off, around [content]: Material's bar along a phone's foot or its side, a rail on a
 * tablet. [content] gets [wholePage] for the room left, which it must use, or a page moving over it shows through.
 */
@Composable
fun <T : FrameTab> TabFrame(
    tabs: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    showTabs: Boolean = true,
    content: @Composable (Modifier) -> Unit,
) {
    val p = LocalPalette.current
    val shown = if (showTabs) Visible else Hidden
    val state = rememberNavigationSuiteScaffoldState(shown)
    val tappedAgain = remember { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }
    val lessMotion = LocalReduceMotion.current
    LaunchedEffect(shown) {
        if (lessMotion) {
            state.snapTo(shown)
        } else if (showTabs) {
            state.show()
        } else {
            state.hide()
        }
    }
    // The theme colors the bar and its items. The rail is named: the theme's surface is the page's color. The bar
    // keeps clear of system bars only, so the frame keeps clear of a camera at the side, the page's color under it.
    NavigationSuiteScaffold(
        modifier =
            Modifier
                .background(NavigationSuiteScaffoldDefaults.containerColor)
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
        navigationItems = {
            tabs.forEach { tab ->
                NavigationSuiteItem(
                    selected = tab == selected,
                    onClick = {
                        if (showTabs && tab == selected) {
                            val _ = tappedAgain.tryEmit(Unit)
                        }
                        onSelect(tab)
                    },
                    icon = { LineIconView(tab.icon, LocalContentColor.current, size = Sizes.ToolbarIcon) },
                    // A tab has a quarter of a phone's width, so its name grows only so far: past it, a word breaks.
                    label = {
                        CapFontScale(SHARED_ROW_FONT_SCALE) {
                            Text(stringResource(tab.label), style = MaterialTheme.typography.labelSmall)
                        }
                    },
                )
            }
        },
        navigationSuiteColors =
            NavigationSuiteDefaults.colors(
                wideNavigationRailColors = WideNavigationRailDefaults.colors(containerColor = color(p.surface)),
            ),
        state = state,
    ) {
        CompositionLocalProvider(LocalTabTappedAgain provides tappedAgain) { content(Modifier.wholePage()) }
    }
}
