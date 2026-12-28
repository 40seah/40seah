package app.fortyseah.ui.tour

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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventState
import app.fortyseah.design.parts.Explained
import app.fortyseah.design.parts.FillOrScroll
import app.fortyseah.design.parts.IconAction
import app.fortyseah.design.parts.MainButton
import app.fortyseah.design.parts.Showcase
import app.fortyseah.design.parts.ShowcaseState
import app.fortyseah.design.parts.StepPager
import app.fortyseah.design.parts.StepTitle
import app.fortyseah.design.parts.pageSides
import app.fortyseah.design.parts.rememberPastDoubleTap
import app.fortyseah.design.parts.rememberShowcase
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.design.parts.wholePage
import app.fortyseah.design.res.setup_continue
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.motion
import app.fortyseah.engine.facts.Action
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.AppPages
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.record_action
import app.fortyseah.ui.res.setup_done
import app.fortyseah.ui.res.submit
import app.fortyseah.ui.res.tour_again
import app.fortyseah.ui.res.tour_calendar_line
import app.fortyseah.ui.res.tour_calendar_title
import app.fortyseah.ui.res.tour_pause
import app.fortyseah.ui.res.tour_play
import app.fortyseah.ui.res.tour_record_line
import app.fortyseah.ui.res.tour_record_title
import app.fortyseah.ui.res.tour_today_line
import app.fortyseah.ui.res.tour_today_title
import app.fortyseah.ui.res.tour_words_line
import app.fortyseah.ui.res.tour_words_title
import app.fortyseah.ui.res.why
import app.fortyseah.ui.text.Term
import app.fortyseah.ui.text.typeName
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import app.fortyseah.design.res.Res as DesignRes

/** What the finger looks for on a [TourPage], by the names a screen reader says. */
internal class TourNames(
    val hefsek: String,
    val submit: String,
    val why: String,
    /** The calendar's day with the onah, on the pages that show it. */
    val day: String,
)

/**
 * The tour's pages. Each opens on its own calendar as [start] leaves it, then [play]s the app's pages on it by real
 * taps and rests on the last picture.
 */
internal enum class TourPage(
    val title: StringResource,
    val line: StringResource,
    val start: TourCalendar.() -> Unit,
    val play: suspend ShowcaseState.(TourCalendar, TourNames) -> Unit,
    /** It shows a whole month, which needs a phone's height (ADR 0113). */
    val hasMonth: Boolean = false,
) {
    TODAY(
        Res.string.tour_today_title,
        Res.string.tour_today_line,
        start = {
            toHefsekDay()
            record(Action.HEFSEK)
            repeat(3) { nextDay() }
        },
        play = { calendar, names ->
            rest(LOOK)
            closeOn(names.why)
            repeat(4) {
                calendar.nextDay()
                rest(DAY)
            }
            calendar.toMikvahNight()
            rest(LOOK)
            calendar.record(Action.MIKVAH)
            calendar.nextDay()
            rest(LOOK)
            wide()
        },
    ),
    RECORD(
        Res.string.tour_record_title,
        Res.string.tour_record_line,
        start = { toHefsekDay() },
        play = { calendar, names ->
            rest(LOOK)
            if (still) {
                calendar.record(Action.HEFSEK)
            } else {
                tap(names.hefsek)
                coroutineScope {
                    // Given up once the entry is saved, its button gone, even if the look never got there.
                    val look = launch { closeOn(names.submit) }
                    snapshotFlow { calendar.model.entry.draft }.first { it == null }
                    look.cancel()
                }
                rest(LOOK)
                wide()
            }
        },
    ),
    CALENDAR(
        Res.string.tour_calendar_title,
        Res.string.tour_calendar_line,
        start = {
            throughTheMikvah()
            // Not selectTab, which debug mode's log notes as hers.
            onahDay?.let(model.pages::showDay)
            model.pages.calendarDay = null
        },
        play = { calendar, names ->
            rest(LOOK)
            tap(names.day)
            closeOn(names.why, calendar.onahWhy)
            rest(LOOK)
            tap(names.why, calendar.onahWhy)
            // The reason, which larger text can leave below the picture.
            closeOn(Term.ONAH_BEINONIS.key)
            rest(LOOK)
        },
        hasMonth = true,
    ),
    WORDS(
        Res.string.tour_words_title,
        Res.string.tour_words_line,
        start = {
            throughTheMikvah()
            onahDay?.let(model.pages::showDay)
        },
        play = { calendar, names ->
            closeOn(names.why, calendar.onahWhy)
            rest(LOOK)
            tap(names.why, calendar.onahWhy)
            rest(LOOK)
            tap(Term.ONAH_BEINONIS.key)
            wide()
        },
        hasMonth = true,
    ),
}

/** From the sighting to the day after the mikvah, with the next month's onahs ahead. */
private fun TourCalendar.throughTheMikvah() {
    toHefsekDay()
    record(Action.HEFSEK)
    toMikvahNight()
    record(Action.MIKVAH)
    nextDay()
    findOnah()
}

/** Long enough to take in a picture before the next thing happens on it. */
private val LOOK = 1.seconds

/** How long each day of the seven stays before the next. */
private val DAY = 700.milliseconds

/**
 * A few short pages that play the app itself on a made-up calendar, kept by the minhag of [model] and in memory only.
 * [onClose] is Done, Skip, or Back on the first page: the phone's Back too when [ownsBack], where no page is under it.
 */
@Composable
internal fun Tour(
    model: AppModel,
    onClose: () -> Unit,
    first: TourPage = TourPage.TODAY,
    ownsBack: Boolean = false,
) {
    val driver = model.platform.memoryDriver ?: return
    val open =
        remember {
            model.settings.minhagRules().let { rules ->
                { TourCalendar(driver(), rules, model.platform.pagesSlide) }
            }
        }
    // A phone that shows another's calendar records nothing.
    val pages = remember { TourPage.entries.filter { it != TourPage.RECORD || model.canEdit } }
    val pager = rememberPagerState(pages.indexOf(first)) { pages.size }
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
            val picture =
                remember { movableContentOf { PlayedAgain(page, open, resting = pager.settledPage == shown) } }
            // Beside each other on a low page, if larger text still leaves the title a column to read in.
            val forTitle = Sizes.ShowcaseFloor * LocalDensity.current.fontScale
            if (maxWidth > maxHeight && maxWidth >= Sizes.ShowcaseFloor + forTitle) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).scrollingPage()) { title() }
                    FillOrScroll(Sizes.ShowcaseFloor, above = {}, below = {}, Modifier.weight(1f)) { picture() }
                }
            } else {
                FillOrScroll(Sizes.ShowcaseFloor, above = title, below = {}, Modifier.fillMaxSize()) { picture() }
            }
        }
    }
}

/** [page]'s picture, on a new calendar each time it is played. */
@Composable
private fun PlayedAgain(
    page: TourPage,
    open: () -> TourCalendar,
    resting: Boolean,
) {
    var round by remember { mutableIntStateOf(0) }
    // Anew too when the phone begins or stops asking for less motion: what plays was begun for the other.
    key(round, LocalReduceMotion.current) {
        val calendar = remember { open().also(page.start) }
        DisposableEffect(calendar) { onDispose(calendar::close) }
        TourPicture(page, calendar, resting) { round++ }
    }
}

/**
 * The app on [calendar], played as [page] says once she is [resting] on it, with one button over it: Pause, Play, or
 * Play again, which asks for a new one by [onAgain]. A page she has left is let go by the pager, and begins anew.
 */
@Composable
internal fun TourPicture(
    page: TourPage,
    calendar: TourCalendar,
    resting: Boolean,
    onAgain: () -> Unit,
) {
    val state = rememberShowcase()
    val model = calendar.model
    val names =
        TourNames(
            hefsek = stringResource(Res.string.record_action, typeName(Action.HEFSEK.type)),
            submit = stringResource(Res.string.submit),
            why = stringResource(Res.string.why),
            day = calendar.onahDay?.let { shortDateText(it) }.orEmpty(),
        )
    var ended by remember { mutableStateOf(false) }
    LaunchedEffect(resting) {
        if (resting) {
            page.play(state, calendar, names)
            ended = true
        }
    }
    Box(contentAlignment = Alignment.BottomEnd) {
        Showcase(state, phoneTall = page.hasMonth) {
            // The phone's Back is the tour's, never the picture's.
            CompositionLocalProvider(
                LocalNavigationEventDispatcherOwner provides rememberNavigationEventDispatcherOwner(parent = null),
            ) {
                Explained(Term.glossary, {}) { AppPages(model, model.platform, calendar.now, Modifier.wholePage()) }
            }
        }
        if (!state.still) {
            val (icon, name, onPress) =
                when {
                    ended -> {
                        Triple(LineIcon.REPEAT, Res.string.tour_again, onAgain)
                    }

                    state.playing -> {
                        Triple(LineIcon.PAUSE, Res.string.tour_pause) {
                            state.playing = false
                            model.entry.pause()
                        }
                    }

                    else -> {
                        Triple(LineIcon.PLAY, Res.string.tour_play) {
                            state.playing = true
                            // A paused entry waits for its button, as in the app.
                            model.entry.submit()
                        }
                    }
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
