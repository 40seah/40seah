package app.fortyseah.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import app.fortyseah.engine.time.plusDays
import app.fortyseah.ui.calendar.CalendarScreen
import app.fortyseah.ui.calendar.DayCard
import app.fortyseah.ui.entry.EntryScreen
import app.fortyseah.ui.entry.ShailahCard
import app.fortyseah.ui.entry.ShailahListScreen
import app.fortyseah.ui.model.TickState
import app.fortyseah.ui.parts.Explained
import app.fortyseah.ui.parts.TabFrame
import app.fortyseah.ui.parts.TermPage
import app.fortyseah.ui.parts.UndoBar
import app.fortyseah.ui.settings.LockScreen
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.SettingsScreen
import app.fortyseah.ui.setup.FirstRun
import app.fortyseah.ui.text.LocalUses24HourClock
import app.fortyseah.ui.text.Term
import app.fortyseah.ui.text.recentNotifications
import app.fortyseah.ui.theme.FortySeahTheme
import app.fortyseah.ui.theme.LocalReduceMotion
import app.fortyseah.ui.today.BedikahWeekScreen
import app.fortyseah.ui.today.TodayScreen
import app.fortyseah.ui.zmanim.ZmanimScreen
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Root of the shared screens, used by the Android, iOS and desktop apps. The language follows the phone's, and
 * the platform lays Hebrew and Yiddish out right to left (ADR 0014).
 */
@Composable
fun App(
    model: AppModel,
    dark: Boolean? = null,
) {
    // The phone's clock setting can change while another app is in front, so it is read again on the way back.
    val uses24HourClock = remember(model.inFront) { model.platform.uses24HourClock }
    CompositionLocalProvider(
        LocalReduceMotion provides model.platform.reduceMotion,
        LocalUses24HourClock provides uses24HourClock,
    ) {
        FortySeahTheme(dark ?: isSystemInDarkTheme()) {
            Explained(
                Term.glossary,
                model.rememberHint(Flag.TERMS_HINTED) ?: {},
            ) { Screens(model, model.platform) }
        }
    }
}

@Composable
private fun Screens(
    model: AppModel,
    platform: Platform,
) {
    // The time moves on while the app is open; once a minute is enough for the Today screen. In the background
    // nothing shows, so the clock stops, and catches up as soon as the app is back.
    var now by remember { mutableStateOf(model.now()) }
    LaunchedEffect(model.inFront) {
        if (!model.inFront) return@LaunchedEffect
        now = model.now()
        while (true) {
            delay(MINUTE_MS - now.toEpochMilliseconds() % MINUTE_MS)
            now = model.now()
        }
    }
    // An entry is saved at the moment it was made, often after the last tick. Without a fresh now, the screens
    // would be worked out from before it, and the button would still ask for the entry just saved.
    LaunchedEffect(model.revision) { now = model.now() }

    var zmanimDay by rememberSaveable { mutableStateOf<Long?>(null) }

    // The Undo bar's time runs from the save, also while another tab or the open-shailos list is open.
    val pendingUndo = model.justSaved
    if (pendingUndo != null) {
        LaunchedEffect(pendingUndo) {
            delay(model.undoLeft())
            model.expireUndo()
        }
    }
    // The pages keep their saved state while the lock or the first run is drawn instead (ADR 0065).
    val pages = rememberSaveableStateHolder()
    when {
        model.locked -> {
            LockScreen(platform, model::unlock)
        }

        model.setup != null -> {
            // The first run's steps are a back stack of their own; on Welcome alone, Back is the phone's.
            NavDisplay(model.setupSteps, onBack = { model.stepBack?.invoke() }) { step ->
                NavEntry(step) { FirstRun(step, model, platform) }
            }
        }

        else -> {
            pages.SaveableStateProvider(PAGES) {
                TabFrame(
                    Tab.entries,
                    model.tab,
                    model::selectTab,
                    showTabs = model.pages.last() is Page.Home,
                ) { modifier ->
                    val lessMotion = LocalReduceMotion.current
                    NavDisplay(model.pages, Modifier.fillMaxSize(), onBack = model::back) { page ->
                        NavEntry(page, metadata = motionOf(page, lessMotion)) {
                            TermPage { PageContent(page, model, platform, now, modifier, zmanimDay) { zmanimDay = it } }
                        }
                    }
                }
            }
        }
    }
}

/** [page] on the back stack: a tab's in the frame's room ([modifier]); any other over the whole window. */
@Composable
private fun PageContent(
    page: Page,
    model: AppModel,
    platform: Platform,
    now: Instant,
    modifier: Modifier,
    zmanimDay: Long?,
    onZmanimDay: (Long) -> Unit,
) {
    when (page) {
        is Page.Home -> {
            TabPage(page.tab, model, platform, now, modifier, zmanimDay, onZmanimDay)
        }

        is Page.Setting -> {
            SettingCard(page.card, model, platform)
        }

        Page.Entry -> {
            lastOf(model.entry.draft)?.let { draft ->
                EntryScreen(
                    draft = draft,
                    now = now,
                    currentPlace = model.currentPlace,
                    recentPlaces = remember(model.revision) { model.recentPlaces() },
                    sunset = model::sunset,
                    entryDay = model::entryDay,
                    actions = model,
                    countdown = model.entry,
                    preview = model::previewDraft,
                    shailahOpen = remember(model.revision) { model.openShailahs().isNotEmpty() },
                )
            }
        }

        Page.Answer -> {
            lastOf(model.answer.draft)?.let { answering ->
                val (previous, next) = remember(answering.shailah.id, model.revision) { model.answerNeighbours() }
                ShailahCard(
                    draft = answering,
                    hasPrevious = previous,
                    hasNext = next,
                    preview = { model.previewAnswer(answering.shailah.id, it) },
                    actions = model,
                    countdown = model.answer,
                )
            }
        }

        Page.ShailahList -> {
            ShailahListScreen(
                shailahs = remember(model.revision) { model.openShailahs() },
                preview = model::previewAnswer,
                onOpen = { model.openAnswer(it, fromList = true) },
                onAnswer = model::answerNow,
                onClose = model::closeShailahList,
                justSaved = model.justSaved,
                onUndo = model::undo,
            )
        }

        Page.BedikahWeek -> {
            BedikahWeekScreen(
                days = remember(model.revision, now) { model.bedikahDays(now) },
                onTick = { date, tick -> model.tapBedikah(tick, date) },
                onAsk = model::askAboutBedikah,
                onClose = model::closeBedikahWeek,
                justSaved = model.justSaved,
                onUndo = model::undo,
            )
        }
    }
}

/** The page of [tab], in the frame's room ([modifier]); [zmanimDay] is kept above the pages, as tabs switch. */
@Composable
private fun TabPage(
    tab: Tab,
    model: AppModel,
    platform: Platform,
    now: Instant,
    modifier: Modifier,
    zmanimDay: Long?,
    onZmanimDay: (Long) -> Unit,
) {
    when (tab) {
        Tab.Today -> {
            val state = remember(model.revision, now, model.currentPlace) { model.today(now) }
            val saved = model.justSaved
            val clock24 = LocalUses24HourClock.current
            TodayScreen(
                state = state,
                onPress = model::press,
                canRequestLocation = platform.canRequestLocation,
                onRequestLocation = platform::requestLocation,
                justSaved = saved,
                onUndo = model::undo,
                onShowDay = model::showDay,
                modifier = modifier,
                openShailahs = remember(model.revision) { model.openShailahs().size },
                onOpenShailahs = model::openShailahList,
                onTick = { model.tapBedikah(it) },
                onWeek = model::openBedikahWeek,
                // Read again whenever an entry is saved or restored, which all bump the revision.
                pastPeriodsOffer = remember(model.revision) { model.pastPeriodsOffer() },
                onAddPastPeriods = { model.open(Card(CardKind.PAST_PERIODS)) },
                onDismissOffer = model::dismissPastPeriodsOffer,
                termsHint = !model.rememberFlag(Flag.TERMS_HINTED),
                today = { state?.let { model.day(it.date, now) } },
                notifications = { recentNotifications(model, clock24) },
            )
        }

        Tab.Calendar -> {
            val today =
                remember(now, model.revision, model.currentPlace) {
                    model.place()?.let { now.toLocalDateTime(it.timeZone).date }
                }
            if (today == null) {
                NoPlaceYet(model, platform, modifier)
            } else {
                val hebrew = model.rememberFlag(Flag.HEBREW_CALENDAR)
                CalendarScreen(
                    today = today,
                    selected = model.calendarDay,
                    // The time too: today's square and the shading up to now move on with it.
                    revision = Triple(model.revision, model.currentPlace, now),
                    month = { model.month(it, hebrew, now) },
                    onSelect = { model.calendarDay = it },
                    modifier = modifier,
                    hebrew = hebrew,
                    otherDates = model.rememberFlag(Flag.OTHER_DATES),
                    onTapCalendar = model::tapCalendar,
                    onStripHinted = model.rememberHint(Flag.CALENDAR_STRIP_HINTED),
                )
            }
            val shown = model.calendarDay
            if (shown != null) {
                val state =
                    remember(shown, model.revision, now, model.currentPlace) { model.day(shown, now) }
                if (state != null) {
                    DayCard(
                        day = state,
                        onMove = { model.calendarDay = shown.plusDays(it) },
                        onPress = { model.pressOn(shown, it) },
                        onClose = model::closeDay,
                        onOpenEntry = {
                            model.calendarDay = null
                            model.openEntry(it)
                        },
                        onOpenShailah = {
                            model.calendarDay = null
                            model.openAnswer(it)
                        },
                        onTick = { tick ->
                            // An entry behind the tick opens over the calendar, as from the list above.
                            if (tick.state != TickState.OPEN) model.calendarDay = null
                            model.tapBedikah(tick, shown)
                        },
                    )
                }
            }
            // After a delete or a check-off from the day card, Undo shows over the calendar.
            model.justSaved?.takeIf { it.deleted || it.checkedOff }?.let { saved ->
                Box(modifier) {
                    UndoBar(saved, model::undo)
                }
            }
        }

        Tab.Zmanim -> {
            val place = model.zmanimPlace ?: model.rememberPlace()
            val full = model.rememberFlag(Flag.ZMANIM_ALL)
            if (place == null) {
                NoPlaceYet(model, platform, modifier)
            } else {
                ZmanimScreen(
                    place = place,
                    shownDay = zmanimDay?.let(LocalDate::fromEpochDays),
                    revision = model.revision,
                    day = { model.zmanim(it, place, full) },
                    now = now,
                    full = full,
                    otherCity = model.zmanimPlace != null,
                    onDayShown = { onZmanimDay(it.toEpochDays()) },
                    onToggleFull = { model.setFlag(Flag.ZMANIM_ALL, !full) },
                    onOtherCity = { model.open(Card(CardKind.ZMANIM_CITY)) },
                    onBackHere = { model.zmanimPlace = null },
                    onSettings = { model.open(Card(CardKind.ZMANIM)) },
                    modifier = modifier,
                    onStripHinted = model.rememberHint(Flag.ZMANIM_STRIP_HINTED),
                )
            }
        }

        Tab.Settings -> {
            SettingsScreen(model, platform, modifier)
        }
    }
}

/** [value], or once it is gone the last it was, so a closing page keeps its content while it slides away. */
@Composable
private fun <T : Any> lastOf(value: T?): T? {
    // Not state: the page recomposes when the draft changes anyway.
    val last =
        remember {
            object {
                var value: T? = null
            }
        }
    if (value != null) last.value = value
    return last.value
}

/** A tab with no place yet to work out times for: the Today screen's request for a location, and its button. */
@Composable
private fun NoPlaceYet(
    model: AppModel,
    platform: Platform,
    modifier: Modifier,
) = TodayScreen(null, model::press, platform.canRequestLocation, platform::requestLocation, null, {}, modifier)

private val MINUTE_MS = 1.minutes.inWholeMilliseconds

/** The key the pages' saved state is kept under while the lock or the first run is drawn instead. */
private const val PAGES = "pages"

private val NO_MOTION = EnterTransition.None togetherWith ExitTransition.None

/** Navigation 3's motion turned off for a page, which then comes and goes at once. */
internal val AT_ONCE =
    NavDisplay.transitionSpec { NO_MOTION } +
        NavDisplay.popTransitionSpec { NO_MOTION } +
        NavDisplay.predictivePopTransitionSpec { NO_MOTION }

/**
 * How [page] comes and goes: a tab's at once, as tabs switch on both phones, and every page at once with [lessMotion];
 * otherwise it slides as Navigation 3 has it (ADR 0065).
 */
internal fun motionOf(
    page: Page,
    lessMotion: Boolean,
): Map<String, Any> = if (page is Page.Home || lessMotion) AT_ONCE else emptyMap()
