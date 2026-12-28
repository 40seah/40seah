package app.fortyseah.design.parts

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.tab_today
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.OneLine
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.motion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Pages counted from a home page, such as this month or today, [reach] pages each way. [go] moves to the page an
 * offset from home: the Today chip, the date picker and a tap on the tab already on show all land through it.
 */
class HomePagerState internal constructor(
    internal val pager: PagerState,
    private val reach: Int,
    private val scope: CoroutineScope,
    private val moving: AnimationSpec<Float>,
) {
    internal fun offsetOf(page: Int) = page - reach

    /** The page on show, counted from home. */
    val shown: Int get() = offsetOf(pager.currentPage)

    /** Moves to the page [offset] from home. */
    fun go(offset: Int) {
        scope.launch { pager.animateScrollToPage(reach + offset.coerceIn(-reach, reach), animationSpec = moving) }
    }

    /** Today's action for the page [offset] from home: back home, or null on the home page itself. */
    fun toToday(offset: Int): (() -> Unit)? = if (offset == 0) null else ({ go(0) })
}

/** A [HomePagerState] that opens [start] pages from home. */
@Composable
fun rememberHomePager(
    start: Int,
    reach: Int,
): HomePagerState {
    val pager = rememberPagerState(initialPage = reach + start.coerceIn(-reach, reach)) { reach * 2 + 1 }
    val scope = rememberCoroutineScope()
    val moving = motion(MaterialTheme.motionScheme.defaultSpatialSpec<Float>())
    return remember(pager, reach, scope, moving) { HomePagerState(pager, reach, scope, moving) }
}

/**
 * The pages of [state] side by side, swiped between, the right way round in either reading direction. [onShown] hears
 * each page it rests on. In a [TabFrame], a tap on the tab already on show goes home (ADR 0141).
 */
@Composable
fun HomePager(
    state: HomePagerState,
    modifier: Modifier = Modifier,
    onShown: (Int) -> Unit = {},
    page: @Composable (offset: Int) -> Unit,
) {
    val shown by rememberUpdatedState(onShown)
    LaunchedEffect(state) { snapshotFlow { state.pager.settledPage }.collect { shown(state.offsetOf(it)) } }
    val tappedAgain = LocalTabTappedAgain.current
    LaunchedEffect(state, tappedAgain) { tappedAgain.collect { state.go(0) } }
    // Only the page on show is built up front, the next as a swipe starts: the pager's prefetch.
    HorizontalPager(state.pager, modifier, verticalAlignment = Alignment.Top) {
        page(state.offsetOf(it))
    }
}

/**
 * The heading of a [HomePager]'s page: [title] over a muted [subtitle], each a [OneLine], with the Today chip beside
 * them when [toToday] is given, in the heading's row, so the page under it moves only if either line wraps.
 */
@Composable
fun PagerHeading(
    title: String,
    subtitle: String,
    toToday: (() -> Unit)?,
    modifier: Modifier = Modifier,
) = PageHeading(title, subtitle, modifier) {
    if (toToday != null) Chip(stringResource(Res.string.tab_today), toToday, filled = true)
}

/** A page's [title] over a muted [subtitle], each a [OneLine], with what is at the [end] of their row. */
@Composable
fun PageHeading(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    end: @Composable RowScope.() -> Unit,
) {
    val p = LocalPalette.current
    Row(
        modifier.fillMaxWidth().heightIn(min = Sizes.Row),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.Medium),
    ) {
        Column(Modifier.weight(1f)) {
            OneLine(title, MaterialTheme.typography.headlineMedium, color(p.text))
            OneLine(subtitle, MaterialTheme.typography.bodyMedium, color(p.textMuted))
        }
        end()
    }
}
