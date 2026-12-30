package app.fortyseah.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventState
import app.fortyseah.design.parts.FillOrScroll
import app.fortyseah.design.parts.IconAction
import app.fortyseah.design.parts.MainButton
import app.fortyseah.design.parts.PictureIcon
import app.fortyseah.design.parts.QuestionPage
import app.fortyseah.design.parts.Showcase
import app.fortyseah.design.parts.ShowcaseState
import app.fortyseah.design.parts.SoftOutline
import app.fortyseah.design.parts.StepPager
import app.fortyseah.design.parts.StepTitle
import app.fortyseah.design.parts.pageSides
import app.fortyseah.design.parts.rememberPastDoubleTap
import app.fortyseah.design.parts.rememberShowcase
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.design.res.setup_continue
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.motion
import app.fortyseah.shell.res.Res
import app.fortyseah.shell.res.offer_dismiss
import app.fortyseah.shell.res.setup_done
import app.fortyseah.shell.res.tour_again
import app.fortyseah.shell.res.tour_offer_line
import app.fortyseah.shell.res.tour_offer_title
import app.fortyseah.shell.res.tour_pause
import app.fortyseah.shell.res.tour_play
import app.fortyseah.shell.res.tour_show
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.design.res.Res as DesignRes

/** A page of a tour: what it says over its picture. */
interface TourText {
    val title: StringResource
    val line: StringResource

    /** The least height of its picture, which a short page scrolls. */
    val floor: Dp get() = Sizes.ShowcaseFloor
}

/** The end of a first run, which offers the tour, found later in [place]. */
@Composable
fun TourOffer(
    place: StringResource,
    onShow: () -> Unit,
    onDismiss: () -> Unit,
) = QuestionPage(
    stringResource(Res.string.tour_offer_title),
    stringResource(Res.string.tour_offer_line, stringResource(place)),
    picture = { PictureIcon(SoftOutline.NINE, LineIcon.CHECK) },
    progress = null,
    onBack = null,
    onNext = onShow,
    button = Res.string.tour_show,
    centered = true,
    instead = Res.string.offer_dismiss to onDismiss,
) {}

/**
 * The [pages] of an app's tour, each with its [picture], which plays once the page is resting. [onClose] is Done, Skip,
 * or Back on the first page: the phone's Back too when [ownsBack], where no page is under it.
 */
@Composable
fun <P : TourText> TourPages(
    pages: List<P>,
    ownsBack: Boolean,
    onClose: () -> Unit,
    picture: @Composable (page: P, resting: Boolean) -> Unit,
) {
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    // As the app's pages slide: a spring that goes past the page would open the one after it for a moment.
    val moving = motion(MaterialTheme.motionScheme.slowEffectsSpec<Float>())
    val at = pager.currentPage
    val go: (Int) -> Unit = { page -> scope.launch { pager.animateScrollToPage(page, animationSpec = moving) } }
    val back = if (at > 0) ({ go(at - 1) }) else onClose
    val phonesBack = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(phonesBack, at > 0 || ownsBack, onBackCompleted = back)
    // Begun anew on each page, so a double tap on the one before does not pass this one by.
    val pastDoubleTap = key(at) { rememberPastDoubleTap() }
    val last = at == pages.lastIndex
    StepPager(
        pager,
        onBack = pastDoubleTap(back),
        onSkip = pastDoubleTap(onClose).takeUnless { last },
        bottom = {
            MainButton(
                stringResource(if (last) Res.string.setup_done else DesignRes.string.setup_continue),
                pastDoubleTap { if (last) onClose() else go(at + 1) },
            )
        },
    ) { shown ->
        val page = pages[shown]
        BoxWithConstraints(Modifier.fillMaxSize().pageSides()) {
            val title = @Composable { StepTitle(stringResource(page.title), stringResource(page.line)) }
            // Moved, not made again, when the page changes its shape, as when the phone is turned.
            val moved = remember { movableContentOf { picture(page, pager.settledPage == shown) } }
            // Beside each other on a low page, if larger text still leaves the title a column to read in.
            val forTitle = Sizes.ShowcaseFloor * LocalDensity.current.fontScale
            if (maxWidth > maxHeight && maxWidth >= Sizes.ShowcaseFloor + forTitle) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).scrollingPage()) { title() }
                    FillOrScroll(page.floor, above = {}, below = {}, Modifier.weight(1f)) { moved() }
                }
            } else {
                FillOrScroll(page.floor, above = title, below = {}, Modifier.fillMaxSize()) { moved() }
            }
        }
    }
}

/** A [picture] of what [open] gives, opened anew each time it is played, by its `onAgain`, and closed once it is gone. */
@Composable
fun <T : AutoCloseable> PlayedAgain(
    open: () -> T,
    picture: @Composable (of: T, onAgain: () -> Unit) -> Unit,
) {
    var round by remember { mutableIntStateOf(0) }
    // Anew too when the phone begins or stops asking for less motion: what plays was begun for the other.
    key(round, LocalReduceMotion.current) {
        val opened = remember { open() }
        DisposableEffect(opened) { onDispose(opened::close) }
        picture(opened) { round++ }
    }
}

/**
 * An app's own [screen] in a [Showcase], [play]ed once its page is [resting], with one button over it: Pause, Play, or
 * Play again, which asks for a new one by [onAgain]. A page that was left is let go by the pager, and begins anew.
 */
@Composable
fun PlayedPicture(
    resting: Boolean,
    onAgain: () -> Unit,
    phoneTall: Boolean,
    /** Hears of Pause and of Play, for what counts down in the app by itself. */
    onPlaying: (Boolean) -> Unit = {},
    play: suspend ShowcaseState.() -> Unit,
    screen: @Composable () -> Unit,
) {
    val state = rememberShowcase()
    var ended by remember { mutableStateOf(false) }
    LaunchedEffect(resting) {
        if (resting) {
            state.play()
            ended = true
        }
    }
    Box(contentAlignment = Alignment.BottomEnd) {
        Showcase(state, phoneTall) {
            // The phone's Back is the tour's, never the picture's.
            CompositionLocalProvider(
                LocalNavigationEventDispatcherOwner provides rememberNavigationEventDispatcherOwner(parent = null),
                content = screen,
            )
        }
        if (!state.still) {
            val turn = { playing: Boolean ->
                state.playing = playing
                onPlaying(playing)
            }
            val (icon, name, onPress) =
                when {
                    ended -> Triple(LineIcon.REPEAT, Res.string.tour_again, onAgain)
                    state.playing -> Triple(LineIcon.PAUSE, Res.string.tour_pause) { turn(false) }
                    else -> Triple(LineIcon.PLAY, Res.string.tour_play) { turn(true) }
                }
            Box(Modifier.padding(Space.Small)) {
                // Each takes the place of the one before, so a double tap on that one does not press this too.
                key(icon) {
                    IconAction(icon, stringResource(name), rememberPastDoubleTap()(onPress), filled = true)
                }
            }
        }
    }
}
