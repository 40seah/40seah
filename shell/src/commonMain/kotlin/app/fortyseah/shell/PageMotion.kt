package app.fortyseah.shell

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.IntOffset
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.design.theme.underFinger

private val NO_MOTION = EnterTransition.None togetherWith ExitTransition.None

/** Added to a tab page's [pageMotion]: a tapped tab shows at once, as on both phones; only a held Back slides it. */
private val TAPPED_AT_ONCE =
    NavDisplay.transitionSpec { NO_MOTION } + NavDisplay.popTransitionSpec { NO_MOTION }

private val AT_ONCE = TAPPED_AT_ONCE + NavDisplay.predictivePopTransitionSpec { NO_MOTION }

/**
 * How a page of a back stack comes and goes (ADR 0099): at once when the phone asks for less motion, by Navigation 3's
 * own slide where the phone has one ([pagesSlide]), else sliding over the page beneath, which fades a little and stays.
 */
@Composable
private fun pageMotion(pagesSlide: Boolean): Map<String, Any> {
    val slide = MaterialTheme.motionScheme.slowEffectsSpec<IntOffset>()
    val fade = MaterialTheme.motionScheme.slowEffectsSpec<Float>()
    return when {
        LocalReduceMotion.current -> AT_ONCE
        pagesSlide -> emptyMap()
        else -> remember(slide, fade) { slidingOver(slide, fade) }
    }
}

/**
 * An app's [pages] over one another, the last on top, each drawn by [content]; a page moves by [pageMotion], but one that
 * [isTab] shows at once when tapped.
 */
@Composable
fun <P : Any> PageStack(
    pages: List<P>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    pagesSlide: Boolean = false,
    isTab: (P) -> Boolean = { false },
    content: @Composable (P) -> Unit,
) {
    val motion = pageMotion(pagesSlide)
    // Read as state: NavDisplay keeps a page's entry while the page stays, and with it whatever the entry was given.
    val drawn by rememberUpdatedState(content)
    // Clipped, so on a wide window a page sliding away does not cross the rail.
    NavDisplay(pages, modifier.fillMaxSize().clipToBounds(), onBack = onBack) { page ->
        NavEntry(page, metadata = if (isTab(page)) motion + TAPPED_AT_ONCE else motion) { drawn(page) }
    }
}

private fun slidingOver(
    slide: FiniteAnimationSpec<IntOffset>,
    fade: FiniteAnimationSpec<Float>,
) = NavDisplay.transitionSpec {
    slideIntoContainer(SlideDirection.Start, slide) togetherWith fadeOut(fade, BENEATH)
} + NavDisplay.popTransitionSpec { slidingAway(SlideDirection.End, slide, fade) } +
    NavDisplay.predictivePopTransitionSpec { edge ->
        val away =
            when (edge) {
                NavigationEvent.EDGE_LEFT -> SlideDirection.Right
                NavigationEvent.EDGE_RIGHT -> SlideDirection.Left
                else -> SlideDirection.End
            }
        slidingAway(away, underFinger(), underFinger())
    }

private fun AnimatedContentTransitionScope<*>.slidingAway(
    towards: SlideDirection,
    slide: FiniteAnimationSpec<IntOffset>,
    fade: FiniteAnimationSpec<Float>,
) = fadeIn(fade, BENEATH) togetherWith slideOutOfContainer(towards, slide)

/** How strongly the page beneath is drawn while another covers it. The page on top never fades, or both would show. */
private const val BENEATH = 0.5f
