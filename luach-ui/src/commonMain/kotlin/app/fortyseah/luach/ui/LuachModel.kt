package app.fortyseah.luach.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.fortyseah.calendar.ui.model.CalendarView
import app.fortyseah.calendar.ui.model.MonthGrid
import app.fortyseah.calendar.ui.model.calendarView
import app.fortyseah.calendar.ui.model.spanGrid
import app.fortyseah.design.model.Progress
import app.fortyseah.design.parts.FrameTab
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.luach.ui.model.STARTING_RULES
import app.fortyseah.luach.ui.model.STARTING_SHITOS
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.tab_luach
import app.fortyseah.luach.ui.res.tab_siddur
import app.fortyseah.places.Place
import app.fortyseah.shell.BackStack
import app.fortyseah.shell.WhatsNew
import app.fortyseah.shell.release
import app.fortyseah.shell.res.tab_settings
import app.fortyseah.shell.updateSince
import app.fortyseah.store.PhoneSetting
import app.fortyseah.store.Store
import app.fortyseah.store.StoredSettings
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.ui.model.ZmanimDay
import app.fortyseah.zmanim.ui.model.zmanimDay
import app.fortyseah.zmanim.ui.place.LocationKeeper
import app.fortyseah.zmanim.ui.place.LocationRules
import app.fortyseah.zmanim.ui.place.LocationSource
import app.fortyseah.zmanim.ui.res.tab_zmanim
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonPrimitive
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Clock
import kotlin.time.Instant
import app.fortyseah.shell.res.Res as ShellRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The app's tabs, in their order. */
enum class LuachTab(
    override val label: StringResource,
    override val icon: LineIcon,
) : FrameTab {
    ZMANIM(ZmanimRes.string.tab_zmanim, LineIcon.CLOCK),
    LUACH(Res.string.tab_luach, LineIcon.CALENDAR),
    SIDDUR(Res.string.tab_siddur, LineIcon.BOOK),
    SETTINGS(ShellRes.string.tab_settings, LineIcon.SETTINGS),
}

/** A page of the app's back stack: a tab, or a [Card] over it. */
sealed interface LuachPage {
    data class Home(
        val tab: LuachTab,
    ) : LuachPage

    enum class Card : LuachPage {
        PLACE,
        CALENDAR,
        LANGUAGE,
        ABOUT,
        REPORT,
    }
}

/** The first run's questions, in order; [ANOTHER_CITY] opens over [PLACE] to answer it again. */
enum class SetupStep {
    LANGUAGE,
    PLACE,
    ANOTHER_CITY,
}

/** What this app keeps on the phone of its own. A released key never changes, or what he chose is lost. */
enum class LuachSetting(
    override val key: String,
) : PhoneSetting {
    SETUP_DONE("setup-done"),
    WHATS_NEW_SEEN("whats-new-seen"),
    SAVED_PLACES("saved-places"),
    CALENDAR_STRIP_HINTED("calendar-strip-hinted"),
}

/** The one object the phone holds behind the app's screens. All calls come from the main thread. */
class LuachModel(
    private val store: Store,
    private val clock: Clock = Clock.System,
) {
    private val settings = StoredSettings(store, STARTING_SHITOS)

    /** The activity sets it, and restores [NoPhone] when destroyed. */
    var phone: LuachPhone = NoPhone

    /** Raised each time the store saves anything, so that screens read again. */
    var revision: Int by mutableIntStateOf(0)
        private set

    init {
        store.onSaved = { revision++ }
    }

    fun now(): Instant = clock.now()

    /** The app is on screen: when nothing shows, nothing needs to keep time. */
    var inFront: Boolean by mutableStateOf(true)
        private set

    /** When the app last came to the front, or else started. */
    var returnedAt: Instant by mutableStateOf(now())
        private set

    fun returnToApp() {
        locations.onReturn()
        returnedAt = now()
        phone.onReturn()
        inFront = true
    }

    fun leaveApp() {
        inFront = false
    }

    val locations = LocationKeeper(store, settings, clock, PlaceRules()) { phone }

    private inner class PlaceRules : LocationRules {
        override val mayAsk: Boolean get() = inFront && !settingUp
        override val tellsOfMoves: Boolean get() = false
        override val keepsPicked: Boolean get() = true

        override fun cautions(
            from: Place,
            to: Place,
        ) = false

        override fun arrivedLate(place: Place) = Unit
    }

    /** The cities he picked, to switch between in one tap. */
    fun savedPlaces(): List<Place> = settings.places(LuachSetting.SAVED_PLACES)

    /** Goes by [place] from now on. A city is saved too; where the phone is needs no saving. */
    fun pickPlace(place: Place) {
        locations.chooseDefaultPlace(place)
        val saved = savedPlaces()
        if (locations.location?.source == LocationSource.CHOSEN && place !in saved) {
            settings.putPlaces(LuachSetting.SAVED_PLACES, saved + place)
        }
    }

    fun removePlace(place: Place) = settings.putPlaces(LuachSetting.SAVED_PLACES, savedPlaces() - place)

    /** What is open: the Zmanim tab at the root, the page on screen last. */
    val pages = BackStack<LuachPage>(LuachPage.Home(LuachTab.ZMANIM))

    /** The tab under whatever is open over it. */
    val tab: LuachTab
        get() =
            pages.pages
                .filterIsInstance<LuachPage.Home>()
                .last()
                .tab

    fun selectTab(tab: LuachTab) = pages.backToRoot(LuachPage.Home(tab))

    fun back() = pages.closeOnTop(pages.pages.last())

    /** The day whose card is open on the Luach tab, if any. */
    var luachDay: LocalDate? by mutableStateOf(null)

    /** The first run is not over, and its [steps] show in place of the tabs. */
    var settingUp: Boolean by mutableStateOf(!settings.isOn(LuachSetting.SETUP_DONE))
        private set

    /** The first run's pages. Made when first shown, once the [phone] can say whether its language can be chosen. */
    val steps by lazy { BackStack(if (phone.canChooseLanguage) SetupStep.LANGUAGE else SetupStep.PLACE) }

    /** Where [step] is among the questions, for its bar; null where only one is asked. */
    fun progress(step: SetupStep): Progress? =
        Progress(if (step == SetupStep.LANGUAGE) 1 else 2, 2).takeIf { steps.pages.first() == SetupStep.LANGUAGE }

    /** The way back from [step]; null on the first. */
    fun stepBack(step: SetupStep): (() -> Unit)? =
        if (step == steps.pages.first()) null else ({ steps.closeOnTop(step) })

    fun endSetup() {
        store.transaction {
            settings.put(LuachSetting.SETUP_DONE, JsonPrimitive(true))
            // A new phone has nothing new to see.
            sawWhatsNew()
        }
        settingUp = false
    }

    /** What to show once after an update; null until the next one. */
    fun whatsNew(): WhatsNew? = updateSince(settings.text(LuachSetting.WHATS_NEW_SEEN), phone.release)

    fun sawWhatsNew() = settings.put(LuachSetting.WHATS_NEW_SEEN, JsonPrimitive(phone.release))

    /** Whether the calendar still has to show once that its options pull down. */
    fun hintsCalendarStrip(): Boolean = !settings.isOn(LuachSetting.CALENDAR_STRIP_HINTED)

    fun sawCalendarStrip() = settings.put(LuachSetting.CALENDAR_STRIP_HINTED, JsonPrimitive(true))

    fun calendarView(): CalendarView = settings.calendarView

    fun changeCalendarView(change: (CalendarView) -> CalendarView) {
        settings.calendarView = change(settings.calendarView)
    }

    private val halachicClock = HalachicClock(STARTING_RULES)

    /** The times of [date] at [place], by what the sun does there that day. */
    fun zmanim(
        date: LocalDate,
        place: Place,
    ): ZmanimDay = zmanimDay(date, place, halachicClock, settings.shitos(), halachicClock.sunDay(date, place))

    /** The month running over [days] at [place]. */
    fun month(
        days: ClosedRange<LocalDate>,
        today: LocalDate,
        place: Place,
    ): MonthGrid<Unit> =
        spanGrid(
            days,
            today,
            calendarDay = { halachicClock.calendarDay(it, place) },
            restTime = { halachicClock.restTimeOn(it, place) },
            own = {},
        )
}
