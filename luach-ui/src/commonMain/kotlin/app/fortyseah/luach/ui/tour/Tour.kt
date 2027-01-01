package app.fortyseah.luach.ui.tour

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.fortyseah.design.parts.BANNER
import app.fortyseah.design.parts.ShowcaseState
import app.fortyseah.design.res.add
import app.fortyseah.design.res.show
import app.fortyseah.design.theme.Sizes
import app.fortyseah.luach.ui.AppPages
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.compass
import app.fortyseah.luach.ui.res.tile_daf_yomi_bavli
import app.fortyseah.luach.ui.res.today_options
import app.fortyseah.luach.ui.res.today_shitos
import app.fortyseah.luach.ui.res.tour_banner_line
import app.fortyseah.luach.ui.res.tour_banner_title
import app.fortyseah.luach.ui.res.tour_pull_line
import app.fortyseah.luach.ui.res.tour_pull_title
import app.fortyseah.luach.ui.res.tour_tiles_line
import app.fortyseah.luach.ui.res.tour_tiles_title
import app.fortyseah.luach.ui.res.tour_widgets_line
import app.fortyseah.luach.ui.res.tour_widgets_title
import app.fortyseah.luach.ui.res.tour_zman_line
import app.fortyseah.luach.ui.res.tour_zman_title
import app.fortyseah.shell.MadeUp
import app.fortyseah.shell.PlayedAgain
import app.fortyseah.shell.PlayedPicture
import app.fortyseah.shell.TourPages
import app.fortyseah.shell.TourText
import app.fortyseah.zmanim.ui.res.shita_gra
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** What a [TourPage] plays: the app [at] a moment, worked by real taps, resting on the last picture. */
internal class Played(
    val at: Instant,
    val play: suspend ShowcaseState.(TourDay) -> Unit,
)

/** The tour's pages. The one of the widgets [plays] nothing: they are not in the app. */
internal enum class TourPage(
    override val title: StringResource,
    override val line: StringResource,
    val plays: Played?,
) : TourText {
    BANNER_OF_TODAY(
        Res.string.tour_banner_title,
        Res.string.tour_banner_line,
        // A night of the Omer when it is time for Kiddush Levana.
        Played(MadeUp.at(LocalDate(2027, 5, 16), LocalTime(21, 40))) {
            rest(LOOK)
            swipe(BANNER)
            rest(LOOK)
        },
    ),
    TILES(
        Res.string.tour_tiles_title,
        Res.string.tour_tiles_line,
        Played(MORNING) {
            rest(GLANCE)
            tap(DesignRes.string.add)
            rest(GLANCE)
            tap(Res.string.tile_daf_yomi_bavli)
            rest(LOOK)
        },
    ),
    ZMAN(
        Res.string.tour_zman_title,
        Res.string.tour_zman_line,
        Played(MORNING) {
            rest(GLANCE)
            tap(Res.string.today_shitos)
            rest(GLANCE)
            tap(DesignRes.string.show)
            rest(LOOK)
            // With less motion only the end is seen, and the page is about the shitos.
            if (still) return@Played
            // His own.
            tap(ZmanimRes.string.shita_gra)
            rest(LOOK)
        },
    ),
    PULL_DOWN(
        Res.string.tour_pull_title,
        Res.string.tour_pull_line,
        Played(MORNING) { day ->
            rest(GLANCE)
            pull(getString(Res.string.today_options))
            rest(GLANCE)
            // With less motion only the end is seen, and the page is about the pull-down.
            if (still) return@Played
            day.compass.turnTo(OFF.toFloat(), isRough = true)
            tap(Res.string.compass)
            rest(LOOK)
            day.compass.turnTo(OFF.toFloat())
            rest(GLANCE)
            (OFF..EAST step 2).forEach {
                day.compass.turnTo(it.toFloat())
                rest(TURN)
            }
            rest(LOOK)
        },
    ),
    WIDGETS(Res.string.tour_widgets_title, Res.string.tour_widgets_line, plays = null) {
        override val floor = Sizes.WidgetPicturesFloor
    },
}

/** Taps the piece a screen reader calls by [name]. */
private suspend fun ShowcaseState.tap(name: StringResource) = tap(getString(name))

/** A weekday when Sof zman Krias Shema is next, which has more than one shita. */
private val MORNING = MadeUp.at(LocalDate(2026, 12, 29), LocalTime(8, 10))

/** Long enough to see what has come up before the finger goes to it. */
private val GLANCE = 800.milliseconds

/** Long enough to take in a picture that the page is about. */
private val LOOK = 2.seconds

/** Which way the phone points at first, in degrees, then turned to the east a little at a time, each for a [TURN]. */
private const val OFF = 60
private const val EAST = 90
private val TURN = 20.milliseconds

/**
 * A few short pages that play the app itself on a made-up day, in memory only, and one of the home screen widgets on a
 * phone that has pictures of them. [onClose] and [ownsBack] are those of [TourPages].
 */
@Composable
internal fun Tour(
    model: LuachModel,
    onClose: () -> Unit,
    ownsBack: Boolean = false,
) {
    val pages = remember { TourPage.entries.filter { it.plays != null || model.phone.widgetPictures.isNotEmpty() } }
    TourPages(pages, ownsBack, onClose) { page, resting -> PictureOf(page, model, resting) }
}

/** What [page] shows: the app on a day of the page's own, or the widgets of the [model]'s phone. */
@Composable
internal fun PictureOf(
    page: TourPage,
    model: LuachModel,
    resting: Boolean,
) {
    val played = page.plays ?: return WidgetPictures(model.phone.widgetPictures)
    val driver = model.phone.memoryDriver ?: return
    PlayedAgain(open = { TourDay(driver(), played.at) }) { day, onAgain ->
        TourPicture(played, day, resting, onAgain)
    }
}

/** The app on [day], played as [played] says once he is [resting] on its page. */
@Composable
internal fun TourPicture(
    played: Played,
    day: TourDay,
    resting: Boolean,
    onAgain: () -> Unit,
) = PlayedPicture(resting, onAgain, phoneTall = true, play = { played.play(this, day) }) {
    AppPages(day.model, day.now)
}
