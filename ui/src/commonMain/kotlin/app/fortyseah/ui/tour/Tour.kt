package app.fortyseah.ui.tour

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import app.fortyseah.design.parts.Explained
import app.fortyseah.design.parts.ShowcaseState
import app.fortyseah.design.parts.wholePage
import app.fortyseah.design.text.shortDateText
import app.fortyseah.engine.facts.Action
import app.fortyseah.shell.PlayedAgain
import app.fortyseah.shell.PlayedPicture
import app.fortyseah.shell.TourPages
import app.fortyseah.shell.TourText
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.AppPages
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.record_action
import app.fortyseah.ui.res.submit
import app.fortyseah.ui.res.tour_calendar_line
import app.fortyseah.ui.res.tour_calendar_title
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
    override val title: StringResource,
    override val line: StringResource,
    val start: TourCalendar.() -> Unit,
    val play: suspend ShowcaseState.(TourCalendar, TourNames) -> Unit,
    /** It shows a whole month, which needs a phone's height (ADR 0113). */
    val hasMonth: Boolean = false,
) : TourText {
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
 * [onClose] and [ownsBack] are those of [TourPages].
 */
@Composable
internal fun Tour(
    model: AppModel,
    onClose: () -> Unit,
    ownsBack: Boolean = false,
) {
    // A phone that shows another's calendar records nothing.
    val pages = remember { TourPage.entries.filter { it != TourPage.RECORD || model.canEdit } }
    TourPages(pages, ownsBack, onClose) { page, resting -> PictureOf(page, model, resting) }
}

/** What [page] shows: the app on a calendar of the page's own, kept by the minhag of [model]. */
@Composable
internal fun PictureOf(
    page: TourPage,
    model: AppModel,
    resting: Boolean,
) {
    val driver = model.platform.memoryDriver ?: return
    val open =
        remember {
            model.settings.minhagRules().let { rules ->
                { TourCalendar(driver(), rules, model.platform.pagesSlide) }
            }
        }
    PlayedAgain(open = { open().also(page.start) }) { calendar, onAgain ->
        TourPicture(page, calendar, resting, onAgain)
    }
}

/** The app on [calendar], played as [page] says once she is [resting] on it. */
@Composable
internal fun TourPicture(
    page: TourPage,
    calendar: TourCalendar,
    resting: Boolean,
    onAgain: () -> Unit,
) {
    val model = calendar.model
    val names =
        TourNames(
            hefsek = stringResource(Res.string.record_action, typeName(Action.HEFSEK.type)),
            submit = stringResource(Res.string.submit),
            why = stringResource(Res.string.why),
            day = calendar.onahDay?.let { shortDateText(it) }.orEmpty(),
        )
    PlayedPicture(
        resting,
        onAgain,
        phoneTall = page.hasMonth,
        // A paused entry waits for its button, as in the app.
        onPlaying = { playing -> if (playing) model.entry.submit() else model.entry.pause() },
        play = { page.play(this, calendar, names) },
    ) { Explained(Term.glossary, {}) { AppPages(model, model.platform, calendar.now, Modifier.wholePage()) } }
}
