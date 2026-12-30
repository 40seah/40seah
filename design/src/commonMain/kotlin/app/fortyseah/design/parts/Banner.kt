package app.fortyseah.design.parts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.step_of
import app.fortyseah.design.theme.CapFontScale
import app.fortyseah.design.theme.Corner
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.design.theme.OneLine
import app.fortyseah.design.theme.SHARED_ROW_FONT_SCALE
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.fadingColor
import app.fortyseah.design.theme.layoutIsRtl
import app.fortyseah.design.theme.motion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** What a showcase's finger finds a [Banner] by, to swipe it on. */
const val BANNER = "banner"

/** A card of a [Banner]. */
class BannerPage(
    /** Names it, so that it keeps its place as others come and go. */
    val key: String,
    /** What the hint and a screen reader call it. */
    val name: String,
    /** It was not shown yet, so the hint names it. */
    val isNew: Boolean,
    /** What a tap opens, by its name; null where it opens nothing. */
    val onTap: Pair<String, () -> Unit>?,
)

/**
 * Cards of one height on one [ground], one showing. Each time it is [opened] it shows [opensOn], then slides a little
 * to name what is new. [onShown] gets each card seen or named. A [card] is told if a name shows now at its foot.
 */
@Composable
fun Banner(
    pages: List<BannerPage>,
    opensOn: Int,
    opened: Any?,
    ground: List<Color>,
    ink: Color,
    onShown: (String) -> Unit,
    card: @Composable BoxScope.(page: Int, isNaming: Boolean) -> Unit,
) = CapFontScale(SHARED_ROW_FONT_SCALE) {
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(opensOn) { pages.size }
    val hint = rememberHint(pages, pager, opened, onShown)
    val moving = motion(MaterialTheme.motionScheme.defaultSpatialSpec<Float>())

    fun go(page: Int) = scope.launch { pager.animateScrollToPage(page, animationSpec = moving) }
    LaunchedEffect(opened) { pager.scrollToPage(opensOn) }
    Box(
        Modifier
            .fillMaxWidth()
            .height(Sizes.Banner * LocalDensity.current.fontScale.coerceAtLeast(1f))
            .showcased(BANNER) { go(pager.currentPage + 1) }
            .clip(RoundedCornerShape(Corner.Banner))
            .background(Brush.verticalGradient(ground.map { fadingColor(it) })),
    ) {
        HorizontalPager(pager, Modifier.fillMaxSize().graphicsLayer { translationX = hint.nudge.value }, key = {
            pages[it].key
        }) { at ->
            val others = pages.indices.filter { it != at }.map { pages[it].name to { go(it).let {} } }
            Box(
                Modifier
                    .fillMaxSize()
                    .press(pages[at].onTap?.second, label = pages[at].onTap?.first)
                    .semantics(mergeDescendants = true) {}
                    .namedActions(*others.toTypedArray()),
            ) { card(at, hint.named.isNotEmpty()) }
        }
        if (pages.size > 1) {
            val shown = pager.currentPage.coerceAtMost(pages.lastIndex)
            val (before, after) = hint.named.partition { it < shown }
            Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(BannerPadding),
                Arrangement.spacedBy(Space.Small),
                Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f), Alignment.CenterEnd) {
                    before.lastOrNull()?.let { HintedName(pages[it].name, ink, before = true) { go(it) } }
                }
                Dots(pages.size, shown, ink)
                Box(Modifier.weight(1f), Alignment.CenterStart) {
                    after.firstOrNull()?.let { HintedName(pages[it].name, ink, before = false) { go(it) } }
                }
            }
        }
    }
}

/** What the hint does now: how far the cards are slid, in pixels, and which of them it names. */
private class BannerHint(
    val nudge: Animatable<Float, AnimationVector1D>,
    val named: List<Int>,
)

@Composable
private fun rememberHint(
    pages: List<BannerPage>,
    pager: PagerState,
    opened: Any?,
    onShown: (String) -> Unit,
): BannerHint {
    val still = LocalReduceMotion.current
    val sliding = motion(MaterialTheme.motionScheme.slowSpatialSpec<Float>())
    val nudge = remember { Animatable(0f) }
    // Toward the end of the line, whichever side that is.
    val step = with(LocalDensity.current) { Sizes.Nudge.toPx() } * if (layoutIsRtl()) 1 else -1
    val shown = remember { mutableSetOf<String>() }
    var named by remember { mutableStateOf(emptyList<String>()) }
    val row by rememberUpdatedState(pages)
    val tell by rememberUpdatedState(onShown)

    fun show(key: String) {
        if (shown.add(key)) tell(key)
    }
    LaunchedEffect(pager) {
        snapshotFlow { row.getOrNull(pager.settledPage)?.key }.filterNotNull().collect(::show)
    }
    LaunchedEffect(opened, pages.map { it.key }) {
        delay(if (still) STILL_HINT_AFTER else HINT_AFTER)
        snapshotFlow { pager.isScrollInProgress }.first { !it }
        val here = pager.settledPage

        fun BannerPage.isToBeNamed() = isNew && key !in shown
        val sides =
            listOfNotNull(
                pages.take(here).lastOrNull { it.isToBeNamed() },
                pages.drop(here + 1).firstOrNull { it.isToBeNamed() },
            )
        if (sides.isEmpty()) return@LaunchedEffect
        named = sides.map { it.key }
        named.forEach(::show)
        try {
            val slides =
                launch {
                    if (still) return@launch
                    listOfNotNull((-step).takeIf { here > 0 }, step.takeIf { here < pages.lastIndex }).forEach {
                        nudge.animateTo(it, sliding)
                        nudge.animateTo(0f, sliding)
                    }
                }
            delay(HINT_LASTS)
            slides.join()
        } finally {
            named = emptyList()
        }
    }
    return BannerHint(nudge, pages.indices.filter { pages[it].key in named })
}

/** The dots of [count] cards, the one [shown] long. */
@Composable
private fun Dots(
    count: Int,
    shown: Int,
    ink: Color,
) {
    val place = stringResource(Res.string.step_of, (shown + 1).toString(), count.toString())
    Row(
        Modifier.clearAndSetSemantics { contentDescription = place },
        Arrangement.spacedBy(Space.Tight),
    ) {
        repeat(count) {
            Box(
                Modifier
                    .size(if (it == shown) Sizes.PageDotOnShow else Sizes.PageDot)
                    .background(if (it == shown) ink else ink.copy(alpha = OTHER_DOT), CircleShape),
            )
        }
    }
}

/** The name of a new card beside the dots, on its side, which pulses; a tap goes to it. */
@Composable
private fun HintedName(
    name: String,
    ink: Color,
    before: Boolean,
    onClick: () -> Unit,
) {
    val pulse = remember { Animatable(1f) }
    val beat = MaterialTheme.motionScheme.slowEffectsSpec<Float>()
    val still = LocalReduceMotion.current
    LaunchedEffect(Unit) {
        if (still) return@LaunchedEffect
        repeat(PULSES) {
            pulse.animateTo(PULSED, beat)
            pulse.animateTo(1f, beat)
        }
    }

    @Composable
    fun Arrow() = LineIconView(LineIcon.FORWARD, ink, Modifier.scale(if (before) -1f else 1f, 1f), Sizes.InlineIcon)
    Row(
        Modifier.scale(pulse.value).press(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (before) Arrow()
        // Two of them share a line with the dots, over the card's picture.
        CapFontScale(1f) { OneLine(name, MaterialTheme.typography.labelMedium, ink, Modifier.weight(1f, fill = false)) }
        if (!before) Arrow()
    }
}

/** How much of a stretch of time has [passed], from 0 to 1. */
@Composable
fun PassedBar(
    passed: Float,
    ink: Color,
    modifier: Modifier = Modifier,
) = LinearProgressIndicator(
    { passed },
    modifier.fillMaxWidth().height(Sizes.PassedBar),
    ink,
    ink.copy(alpha = STILL_TO_PASS),
    drawStopIndicator = {},
)

/** The margins of a banner's card. */
val BannerPadding = Space.Large

/** Once what opens on the cards, such as the sun on its way, has come to rest. */
private const val HINT_AFTER = 3500L
private const val STILL_HINT_AFTER = 400L
private const val HINT_LASTS = 3800L

private const val PULSES = 3
private const val PULSED = 1.08f

private const val OTHER_DOT = 0.4f
private const val STILL_TO_PASS = 0.25f
