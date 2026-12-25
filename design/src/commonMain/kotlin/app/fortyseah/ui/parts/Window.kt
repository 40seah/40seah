package app.fortyseah.ui.parts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawingPadding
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import app.fortyseah.ui.theme.CapFontScale
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.ui.theme.LineIconView
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.LocalReduceMotion
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.color
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** One of an app's tabs in a [TabFrame]: its name and its icon. */
interface FrameTab {
    val label: StringResource
    val icon: LineIcon
}

/**
 * [tabs], unless [showTabs] is off, around [content]: Material's bar along a phone's foot or its side, a rail on a
 * tablet. [content] gets a modifier filling the room left with the page's color, its own content clear of bars and
 * camera, so no page shows through another.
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
                    onClick = { onSelect(tab) },
                    icon = { LineIconView(tab.icon, LocalContentColor.current, size = Sizes.ToolbarIcon) },
                    // A tab has a quarter of a phone's width, so its name grows only so far: past it, a word breaks.
                    label = {
                        CapFontScale(TAB_FONT_SCALE) {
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
        content(Modifier.fillMaxSize().background(color(p.background)).safeDrawingPadding())
    }
}

/** The largest a tab's name grows with the phone's font size, the most four names fit across a phone in each language. */
private const val TAB_FONT_SCALE = 1.3f
