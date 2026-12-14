package app.fortyseah.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.ShailahKind
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.time.plusDays
import app.fortyseah.ui.calendar.CalendarScreen
import app.fortyseah.ui.calendar.DayCard
import app.fortyseah.ui.entry.AnswerActions
import app.fortyseah.ui.entry.EntryActions
import app.fortyseah.ui.entry.EntryScreen
import app.fortyseah.ui.entry.ShailahCard
import app.fortyseah.ui.entry.ShailahListScreen
import app.fortyseah.ui.extras.LocalReduceMotion
import app.fortyseah.ui.model.TickState
import app.fortyseah.ui.settings.LockScreen
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.SettingsScreen
import app.fortyseah.ui.setup.FirstRun
import app.fortyseah.ui.text.LocalUses24HourClock
import app.fortyseah.ui.text.isRtl
import app.fortyseah.ui.theme.FortySeahTheme
import app.fortyseah.ui.theme.LineIconView
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Sizes
import app.fortyseah.ui.theme.color
import app.fortyseah.ui.today.BedikahWeekScreen
import app.fortyseah.ui.today.TodayScreen
import app.fortyseah.ui.today.UndoBar
import app.fortyseah.ui.zmanim.ZmanimScreen
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration

/**
 * Root of the shared screens, used by the Android, iOS and desktop apps. The language follows the phone's, and
 * Hebrew and Yiddish lay out right to left on every platform.
 */
@Composable
fun App(
    model: AppModel,
    dark: Boolean? = null,
) {
    val direction = if (isRtl()) LayoutDirection.Rtl else LayoutDirection.Ltr
    // The phone's clock setting can change while another app is in front, so it is read again on the way back.
    val uses24HourClock = remember(model.inFront) { model.platform.uses24HourClock }
    CompositionLocalProvider(
        LocalLayoutDirection provides direction,
        LocalReduceMotion provides model.platform.reduceMotion,
        LocalUses24HourClock provides uses24HourClock,
    ) {
        FortySeahTheme(dark ?: isSystemInDarkTheme()) { Screens(model, model.platform) }
    }
}

@Composable
private fun Screens(
    model: AppModel,
    platform: Platform,
) {
    val p = LocalPalette.current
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

    var zmanimOffset by rememberSaveable { mutableIntStateOf(0) }
    var zmanimFull by rememberSaveable { mutableStateOf(false) }

    val draft = model.draft
    val answering = model.answering
    val setup = model.setup
    val card = model.cards.lastOrNull()
    // The Undo bar's time runs from the save, also while another tab or the open-shailos list is open.
    val pendingUndo = model.justSaved
    if (pendingUndo != null) {
        LaunchedEffect(pendingUndo) {
            delay(model.undoLeft())
            model.expireUndo()
        }
    }
    when {
        model.locked -> {
            LockScreen(platform, model::unlock)
        }

        setup != null -> {
            FirstRun(setup, model, platform)
        }

        draft != null -> {
            EntryScreen(
                draft = draft,
                now = now,
                currentPlace = model.currentPlace,
                recentPlaces = remember(model.revision) { model.recentPlaces() },
                sunset = model::sunset,
                entryDay = model::entryDay,
                actions = remember(model) { ModelEntryActions(model) },
                preview = model::previewDraft,
                bedikosPerDay = remember(model.revision) { model.bedikosPerDay() },
                shailahOpen = remember(model.revision) { model.openShailahs().isNotEmpty() },
            )
        }

        answering != null -> {
            val (previous, next) = remember(answering.shailah.id, model.revision) { model.answerNeighbours() }
            ShailahCard(
                draft = answering,
                hasPrevious = previous,
                hasNext = next,
                preview = { model.previewAnswer(answering.shailah.id, it) },
                actions = remember(model) { ModelAnswerActions(model) },
            )
        }

        model.shailahList -> {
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

        model.bedikahWeek -> {
            BedikahWeekScreen(
                days = remember(model.revision, now) { model.bedikahDays(now) },
                perDay = remember(model.revision) { model.bedikosPerDay() },
                onTick = { date, tick -> model.tapBedikah(tick, date) },
                onAsk = model::askAboutBedikah,
                onClose = model::closeBedikahWeek,
                justSaved = model.justSaved,
                onUndo = model::undo,
            )
        }

        card != null -> {
            SettingCard(card, model, platform)
        }

        else -> {
            Scaffold(
                containerColor = color(p.background),
                bottomBar = { BottomBar(model.tab, model::selectTab) },
            ) { padding ->
                val modifier = Modifier.fillMaxSize().padding(padding)
                when (model.tab) {
                    Tab.Today -> {
                        val state = remember(model.revision, now, model.currentPlace) { model.today(now) }
                        val saved = model.justSaved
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
                            val hebrew = remember(model.revision) { model.hebrewCalendar() }
                            CalendarScreen(
                                today = today,
                                selected = model.calendarDay,
                                startMonth =
                                    remember(model.calendarDay, hebrew, model.revision, now) {
                                        model.calendarDay?.let { model.monthsAway(it, hebrew, now) } ?: 0
                                    },
                                revision = model.revision to model.currentPlace,
                                month = { model.month(it, now) },
                                onSelect = { model.calendarDay = it },
                                modifier = modifier,
                                hebrew = hebrew,
                                otherDates = remember(model.revision) { model.otherDates() },
                                hebrewMonth = { model.hebrewMonth(it, now) },
                                onTapCalendar = model::tapCalendar,
                                hintStrip = remember(model.revision) { !model.calendarStripHinted() },
                                onStripHinted = model::setCalendarStripHinted,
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
                        val place = model.zmanimPlace ?: remember(model.revision, model.currentPlace) { model.place() }
                        if (place == null) {
                            NoPlaceYet(model, platform, modifier)
                        } else {
                            val today = now.toLocalDateTime(place.timeZone).date
                            val date = today.plusDays(zmanimOffset)
                            val zmanim =
                                remember(date, place, zmanimFull, model.revision) {
                                    model.zmanim(date, place, zmanimFull)
                                }
                            ZmanimScreen(
                                day = zmanim,
                                now = now,
                                isToday = zmanimOffset == 0,
                                full = zmanimFull,
                                otherCity = model.zmanimPlace != null,
                                onMove = { zmanimOffset += it },
                                onToday = { zmanimOffset = 0 },
                                onToggleFull = { zmanimFull = !zmanimFull },
                                onOtherCity = { model.open(Card(CardKind.ZMANIM_CITY)) },
                                onBackHere = { model.zmanimPlace = null },
                                modifier = modifier,
                            )
                        }
                    }

                    Tab.Settings -> {
                        SettingsScreen(model, platform, modifier)
                    }
                }
            }
        }
    }
}

/** A tab with no place yet to work out times for: the Today screen's request for a location, and its button. */
@Composable
private fun NoPlaceYet(
    model: AppModel,
    platform: Platform,
    modifier: Modifier,
) = TodayScreen(null, model::press, platform.canRequestLocation, platform::requestLocation, null, {}, modifier)

/** Connects the entry screen to the model. */
private class ModelEntryActions(
    private val model: AppModel,
) : EntryActions {
    override fun pause() = model.pause()

    override fun tick(step: Duration) = model.tick(step)

    override fun submit() = model.submit()

    override fun cancel() = model.cancel()

    override fun pickType(type: EntryType) = model.pickType(type)

    override fun showMore() = model.edit { it.copy(showMore = true) }

    override fun pickDate(date: LocalDate) = model.pickDate(date)

    override fun pickClock(time: LocalTime) = model.pickClock(time)

    override fun pickPlace(place: Place) = model.pickPlace(place)

    override fun delete() = model.deleteEditing()

    override fun setCounts(
        forVestos: Boolean,
        forKavua: Boolean,
    ) = model.edit { it.copy(countsForVestos = forVestos, countsForKavua = forKavua) }

    override fun pickKind(kind: ShailahKind) = model.edit { it.copy(kind = kind) }

    override fun pickSlot(slot: BedikahSlot) = model.edit { it.copy(slot = slot) }

    override fun pickAnswer(outcome: ShailahOutcome) = model.edit { it.copy(outcome = outcome) }

    override fun setNote(note: String) = model.edit { it.copy(note = note) }
}

/** Connects the shailah card to the model. */
private class ModelAnswerActions(
    private val model: AppModel,
) : AnswerActions {
    override fun pick(outcome: ShailahOutcome) = model.pickAnswer(outcome)

    override fun note(text: String) = model.editAnswerNote(text)

    override fun pause() = model.pauseAnswer()

    override fun tick(step: Duration) = model.tickAnswer(step)

    override fun submit() = model.submitAnswer()

    override fun notYet() = model.cancel()

    override fun move(step: Int) = model.moveAnswer(step)
}

@Composable
private fun BottomBar(
    selected: Tab,
    onSelect: (Tab) -> Unit,
) {
    val p = LocalPalette.current
    NavigationBar(containerColor = color(p.surface)) {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = { LineIconView(tab.icon, LocalContentColor.current, size = Sizes.ToolbarIcon) },
                label = { Text(stringResource(tab.label), style = MaterialTheme.typography.labelSmall) },
                colors =
                    NavigationBarItemDefaults.colors(
                        selectedIconColor = color(p.text),
                        selectedTextColor = color(p.text),
                        unselectedIconColor = color(p.textMuted),
                        unselectedTextColor = color(p.textMuted),
                        indicatorColor = Color.Transparent,
                    ),
            )
        }
    }
}

private const val MINUTE_MS = 60_000L
