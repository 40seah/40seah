package app.fortyseah.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import app.fortyseah.calendar.ui.CalendarScreen
import app.fortyseah.data.sync.SharingLine
import app.fortyseah.design.parts.CardPage
import app.fortyseah.design.parts.Explained
import app.fortyseah.design.parts.NoticeDialog
import app.fortyseah.design.parts.TabFrame
import app.fortyseah.design.parts.TermPage
import app.fortyseah.design.res.ok
import app.fortyseah.design.text.LocalUses24HourClock
import app.fortyseah.design.theme.FortySeahTheme
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.rules.MissingBedikah
import app.fortyseah.shell.TAPPED_AT_ONCE
import app.fortyseah.shell.WhatsNewSheet
import app.fortyseah.shell.pageMotion
import app.fortyseah.shell.rememberNow
import app.fortyseah.ui.calendar.DayCard
import app.fortyseah.ui.calendar.TintKey
import app.fortyseah.ui.calendar.rememberTints
import app.fortyseah.ui.entry.EntryScreen
import app.fortyseah.ui.entry.SavedDialog
import app.fortyseah.ui.entry.ShailahListScreen
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.askedAbout
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.entry_answer
import app.fortyseah.ui.res.refused_text
import app.fortyseah.ui.res.refused_title
import app.fortyseah.ui.res.show_shailah
import app.fortyseah.ui.settings.LockScreen
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.SettingsScreen
import app.fortyseah.ui.settings.WhereChoices
import app.fortyseah.ui.settings.rememberLocationOff
import app.fortyseah.ui.setup.FirstRun
import app.fortyseah.ui.text.Term
import app.fortyseah.ui.text.recentNotifications
import app.fortyseah.ui.today.BedikahWeekScreen
import app.fortyseah.ui.today.ChangedEntriesCard
import app.fortyseah.ui.today.MissingBedikahDialog
import app.fortyseah.ui.today.OfferCard
import app.fortyseah.ui.today.OldShailahCard
import app.fortyseah.ui.today.TodayScreen
import app.fortyseah.ui.today.TravelCaution
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.ui.ZmanimScreen
import app.fortyseah.zmanim.ui.place.TravelDialog
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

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
    // An entry is saved at the moment it was made, often after the last tick: the revision brings a fresh now, or the
    // button would still ask for the entry just saved.
    val now = rememberNow(model.inFront, model.revision, model::now)

    // With location on, the phone gets time to find her first. A place it reports does not end the wait: it may
    // be old. One reported later is checked as it comes.
    LaunchedEffect(model.returnedAt, model.inFront, model.locked, model.setup.current == null) {
        if (platform.locationAllowed) delay(FIND_TIME)
        snapshotFlow { model.locations.location }.collect { model.locations.checkTravel() }
    }

    var zmanimDay by rememberSaveable { mutableStateOf<Long?>(null) }

    // The pages keep their saved state while the lock, the first run or "Where are you?" is drawn instead (ADR 0065).
    val pages = rememberSaveableStateHolder()
    when {
        model.locked -> {
            LockScreen(platform, model::unlock)
        }

        model.setup.current != null -> {
            // The steps shown are a back stack of their own; what Back does on the first is that step's own.
            val motion = pageMotion(platform.pagesSlide)
            pages.SaveableStateProvider(SETUP) {
                NavDisplay(model.setup.stack, onBack = { model.setup.stepBack()?.invoke() }) { step ->
                    NavEntry(step, metadata = motion) { FirstRun(step, model, platform, now) }
                }
            }
        }

        // No screen is drawn without a place; the page goes as soon as there is one.
        model.placeNeeded -> {
            WhereAreYou(model)
        }

        else -> {
            pages.SaveableStateProvider(PAGES) {
                TabFrame(
                    Tab.entries,
                    model.pages.tab,
                    model.pages::selectTab,
                    showTabs = model.pages.stack.last() is Page.Home,
                ) { modifier ->
                    AppPages(model, platform, now, modifier, zmanimDay, { zmanimDay = it }) { page ->
                        if (page == model.pages.stack.last() && page !in CORRECTING) WaitingWindow(model, now)
                    }
                }
            }
            if (model.refused) RefusedDialog(model::sawRefused)
        }
    }
}

/** Says that a tap changed nothing, as changes are made on the phone whose calendar this one shows. */
@Composable
internal fun RefusedDialog(onClose: () -> Unit) =
    NoticeDialog(stringResource(Res.string.refused_title), stringResource(DesignRes.string.ok), onClose) {
        Text(stringResource(Res.string.refused_text))
    }

/**
 * [model]'s pages over one another, a tab's in the frame's room ([modifier]). [over] is drawn after a page, so it opens
 * over the page's own sheets, such as a day's card. The tour shows its made-up calendar through this too.
 */
@Composable
internal fun AppPages(
    model: AppModel,
    platform: Platform,
    now: Instant,
    modifier: Modifier,
    zmanimDay: Long? = null,
    onZmanimDay: (Long) -> Unit = {},
    over: @Composable (Page) -> Unit = {},
) {
    val motion = pageMotion(platform.pagesSlide)
    // Read as state: NavDisplay keeps a page's entry while the page stays, and with it whatever the entry was given.
    val content by rememberUpdatedState<@Composable (Page) -> Unit> { page ->
        TermPage { PageContent(page, model, platform, now, modifier, zmanimDay, onZmanimDay) }
        over(page)
    }
    // Clipped, so on a wide window a page sliding away does not cross the rail.
    NavDisplay(model.pages.stack, Modifier.fillMaxSize().clipToBounds(), onBack = model.pages::back) { page ->
        NavEntry(page, metadata = if (page is Page.Home) motion + TAPPED_AT_ONCE else motion) { content(page) }
    }
}

/** The entries whose save she has still to confirm, read again whenever anything is saved. */
@Composable
private fun AppModel.rememberConfirming() = remember(revision) { saves.confirming }

/** The one window she has to answer now, if any: where she is after travel, then the first save to be confirmed. */
@Composable
private fun WaitingWindow(
    model: AppModel,
    now: Instant,
) {
    model.locations.travel?.let { travel ->
        return TravelDialog(
            travel,
            caution = { TravelCaution(it) },
            onUpdate = { model.pages.open(CardKind.WHERE) },
            onStayed = model.locations::stayedInPlace,
            onSeen = model.locations::sawTravel,
        )
    }
    val saved = model.rememberConfirming()
    if (saved.isEmpty()) return
    // Each save has a window of its own, so an answer meant for the one before does not reach it.
    key(saved.map { it.id }) {
        SavedDialog(
            saved,
            model.calendar::entryDay,
            model.calendar::mikvahNights,
            forNow = remember(saved, now) { model.saves.confirmingIsForNow },
            locationOff = model.rememberLocationOff(),
            onConfirm = model.saves::confirmed,
            onElsewhere = { model.pages.open(CardKind.ENTRY_PLACE) },
            onEdit = model.entry::editConfirming,
        )
    }
}

/** The pages on which she sets an entry or her place right: the window waits until they close. */
private val CORRECTING =
    setOf(Page.Entry) +
        listOf(CardKind.WHERE, CardKind.ENTRY_PLACE, CardKind.ZMANIM_CITY).map(Page::Setting)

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
                    currentPlace = model.calendar.place(),
                    recentPlaces = remember(model.revision) { model.entry.recentPlaces() },
                    sunset = model.calendar::sunset,
                    entryDay = model.calendar::entryDay,
                    mikvahNights = model.calendar::mikvahNights,
                    actions = model.entry,
                    onSearchPlace = { model.pages.open(CardKind.ENTRY_PLACE) },
                    preview = model.shailahs::previewDraft,
                )
            }
        }

        Page.ShailahList -> {
            val here = model.rememberPlace() ?: return
            ShailahListScreen(
                shailahs = remember(model.revision) { model.shailahs.openShailahs() },
                preview = model.shailahs::previewAnswer,
                onOpen = model.entry::openEntry,
                onAnswer = model.shailahs::answerNow,
                onBack = model.pages::closeShailahList,
                here = here,
            )
        }

        Page.BedikahWeek -> {
            BedikahWeekScreen(
                days = remember(model.revision, now) { model.bedikos.bedikahDays(now) },
                onTick = { date, tick -> model.bedikos.tapBedikah(tick, date) },
                onAsk = model.bedikos::askAboutBedikah,
                onBack = model.pages::closeBedikahWeek,
            )
        }
    }
}

/**
 * The page of [tab], in the frame's room ([modifier]); [zmanimDay] is kept above the pages, as tabs switch. [Screens]
 * draws the tabs only once a place is known, so nothing here shows without one.
 */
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
            val state = remember(model.revision, now, model.locations.location) { model.calendar.today(now) } ?: return
            val clock24 = LocalUses24HourClock.current
            var missing by remember { mutableStateOf<MissingBedikah?>(null) }
            val sharing = remember(model.revision, now) { model.sharing?.status() }
            // Another phone's calendar goes by the city of her entries, not by this phone's.
            val cityMayBeOld = !model.viewing && model.rememberLocationOff()
            TodayScreen(
                state = state,
                onPress = model.entry::press,
                onShowDay = model.pages::showDay,
                onLine = { line -> lineAction(line, model.entry::openEntry) { missing = it } },
                onAskRav = { model.pages.open(CardKind.RAV) },
                modifier = modifier,
                openShailahs = remember(model.revision) { model.shailahs.openShailahs().size },
                onOpenShailahs = model.pages::openShailahList,
                onTick = { model.bedikos.tapBedikah(it) },
                onWeek = model.pages::openBedikahWeek,
                onChangeLocation = { model.pages.open(CardKind.WHERE) }.takeIf { cityMayBeOld },
                card = { TodayCard(model, state, now) },
                termsHint = !model.rememberFlag(Flag.TERMS_HINTED),
                today = { model.calendar.day(state.date, now) },
                notifications = { recentNotifications(model, clock24) },
                syncDot = sharing?.takeIf { it.line != SharingLine.OFF }?.dot,
                onOpenSharing = { model.pages.open(CardKind.SHARING) },
            )
            val whatsNew = remember(model.revision) { model.setup.whatsNew() }
            if (whatsNew != null) WhatsNewSheet(whatsNew, changelogs, model.setup::sawWhatsNew)
            // Whatever waits for her answer comes before a question about settings.
            val waits = whatsNew != null || model.locations.travel != null || model.rememberConfirming().any()
            LaunchedEffect(waits) { if (!waits) model.setup.askNew() }
            missing?.let { m ->
                MissingBedikahDialog(m, model.rememberHalachic().separation) { checked ->
                    missing = null
                    checked?.let { model.bedikos.answerMissingBedikah(m.date, it) }
                }
            }
        }

        Tab.Calendar -> {
            val today =
                remember(model.revision, now, model.locations.location) { model.calendar.today(now)?.date } ?: return
            val view = model.rememberCalendarView()
            CalendarScreen(
                today = today,
                selected = model.pages.calendarDay,
                // The time too: today's square and the shading up to now move on with it.
                revision = Triple(model.revision, model.locations.location, now),
                month = { model.calendar.month(it, now) },
                onSelect = { model.pages.calendarDay = it },
                modifier = modifier,
                view = view,
                onView = model.settings::changeCalendarView,
                onStripHinted = model.rememberHint(Flag.CALENDAR_STRIP_HINTED),
                legend = { TintKey() },
                behind = rememberTints(),
            )
            // Its window is over the whole app, so it is not drawn until the entry opened from it is closed.
            val shown = model.pages.calendarDay.takeIf { model.pages.stack.last() == Page.Home(tab) }
            if (shown != null) {
                val state =
                    remember(shown, model.revision, now, model.locations.location) { model.calendar.day(shown, now) }
                if (state != null) {
                    DayCard(
                        day = state,
                        onMove = { model.pages.calendarDay = shown.plusDays(it) },
                        onPress = { model.entry.pressOn(shown, it) },
                        onClose = model.pages::closeDay,
                        onOpenEntry = model.entry::openEntry,
                        onTick = { model.bedikos.tapBedikah(it, shown) },
                    )
                }
            }
        }

        Tab.Zmanim -> {
            if (model.zmanimPlace == null && model.ownPlaceNeeded) {
                // Only while another phone's calendar is shown: else "Where are you?" is asked before any tab.
                return Box(modifier) { WhereAreYou(model) }
            }
            val place = model.zmanimPlace ?: model.locations.place ?: return
            val full = model.rememberFlag(Flag.ZMANIM_ALL)
            ZmanimScreen(
                place = place,
                shownDay = zmanimDay?.let(LocalDate::fromEpochDays),
                revision = model.revision,
                day = { model.calendar.zmanim(it, place, full) },
                now = now,
                full = full,
                otherCity = model.zmanimPlace != null,
                onDayShown = { onZmanimDay(it.toEpochDays()) },
                onToggleFull = { model.setFlag(Flag.ZMANIM_ALL, !full) },
                onOtherCity = { model.pages.open(CardKind.ZMANIM_CITY) },
                onSettings = { model.pages.open(CardKind.ZMANIM) },
                modifier = modifier,
                onStripHinted = model.rememberHint(Flag.ZMANIM_STRIP_HINTED),
            )
        }

        Tab.Settings -> {
            SettingsScreen(model, platform, modifier)
        }
    }
}

/** Asks for this phone's own place, in place of what needs one. */
@Composable
private fun WhereAreYou(model: AppModel) =
    CardPage(stringResource(CardKind.WHERE.title), onBack = null) {
        WhereChoices(model, onPick = model.locations::chooseDefaultPlace)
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

/** The one card at the top of Today, if any: a shailah that keeps her apart, then what an update changed, then an offer. */
@Composable
private fun TodayCard(
    model: AppModel,
    state: TodayState,
    now: Instant,
) {
    val shailahs = model.shailahs
    val waiting = state.view.standing as? StatusLine.ShailahPending
    val old = remember(model.revision, waiting) { waiting?.let(shailahs::old) }
    val changed = remember(model.revision, now) { model.updateCheck.waiting(now) }
    val offer = model.rememberFromPhone { model.offer() }
    if (waiting != null && old != null) {
        OldShailahCard(
            old,
            waiting.date,
            shailahs::previewAnswer,
            shailahs::answerNow,
            shailahs::stillWaiting,
            state.place,
        )
    } else if (changed.isNotEmpty()) {
        ChangedEntriesCard(
            changed,
            onTop = model.pages.stack.last() == Page.Home(Tab.Today),
            onFix = model.entry::openEntry,
            onLeave = model.updateCheck::leave,
        )
    } else if (offer != null) {
        OfferCard(offer, { model.take(offer) }, { model.dismiss(offer) })
    }
}

/**
 * What a tap on Today's [line] does, with its label for a screen reader: it opens the shailah that waits
 * ([openEntry]), or the question of a missing bedikah ([askedAbout], [ask]).
 */
internal fun lineAction(
    line: StatusLine,
    openEntry: (String) -> Unit,
    ask: (MissingBedikah) -> Unit,
): Pair<StringResource, () -> Unit>? =
    if (line is StatusLine.ShailahPending) {
        Res.string.show_shailah to { openEntry(line.entryId) }
    } else {
        askedAbout(line)?.let { Res.string.entry_answer to { ask(it) } }
    }

/** How long the phone gets to find her place before she is asked about another time zone. */
private val FIND_TIME = 10.seconds

/** The keys the saved state of the pages, and of setup, is kept under while another screen is drawn instead. */
private const val PAGES = "pages"
private const val SETUP = "setup"
