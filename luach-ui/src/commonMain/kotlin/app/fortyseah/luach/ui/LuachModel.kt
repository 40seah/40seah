package app.fortyseah.luach.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.fortyseah.calendar.ui.model.CalendarView
import app.fortyseah.calendar.ui.model.MonthGrid
import app.fortyseah.calendar.ui.model.calendarView
import app.fortyseah.calendar.ui.model.spanGrid
import app.fortyseah.design.model.Progress
import app.fortyseah.design.parts.FrameTab
import app.fortyseah.design.res.tab_today
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.luach.ui.model.BannerPlace
import app.fortyseah.luach.ui.model.ZmanChoice
import app.fortyseah.luach.ui.model.chanukahRow
import app.fortyseah.luach.ui.model.pageFrom
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.alert_edit
import app.fortyseah.luach.ui.res.alert_new
import app.fortyseah.luach.ui.res.tab_luach
import app.fortyseah.places.Place
import app.fortyseah.shell.AppState
import app.fortyseah.shell.BackStack
import app.fortyseah.shell.DAYS_SET_AHEAD
import app.fortyseah.shell.WhatsNew
import app.fortyseah.shell.release
import app.fortyseah.shell.res.tab_settings
import app.fortyseah.shell.updateSince
import app.fortyseah.store.PhoneSetting
import app.fortyseah.store.Store
import app.fortyseah.zmanim.Alert
import app.fortyseah.zmanim.AlertOf
import app.fortyseah.zmanim.AtAGlance
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.DayZman
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.PlaceHeight
import app.fortyseah.zmanim.Ring
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.Today
import app.fortyseah.zmanim.TodayChoices
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ZmanFact
import app.fortyseah.zmanim.ZmanSheet
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.atAGlance
import app.fortyseah.zmanim.mayGoByHeight
import app.fortyseah.zmanim.rings
import app.fortyseah.zmanim.today
import app.fortyseah.zmanim.ui.model.ZmanimDay
import app.fortyseah.zmanim.ui.model.zmanimDay
import app.fortyseah.zmanim.ui.place.BundledPlaces
import app.fortyseah.zmanim.ui.place.LocationKeeper
import app.fortyseah.zmanim.ui.place.LocationRules
import app.fortyseah.zmanim.ui.place.LocationSource
import app.fortyseah.zmanim.ui.res.tab_zmanim
import app.fortyseah.zmanim.zmanFacts
import app.fortyseah.zmanim.zmanSheet
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonPrimitive
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlin.uuid.Uuid
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.shell.res.Res as ShellRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The app's tabs, in their order. */
enum class LuachTab(
    override val label: StringResource,
    override val icon: LineIcon,
) : FrameTab {
    TODAY(DesignRes.string.tab_today, LineIcon.TODAY),
    ZMANIM(ZmanimRes.string.tab_zmanim, LineIcon.CLOCK),
    LUACH(Res.string.tab_luach, LineIcon.CALENDAR),
    SETTINGS(ShellRes.string.tab_settings, LineIcon.SETTINGS),
}

/** A page of the app's back stack: a tab, or a [Card] over it. */
sealed interface LuachPage {
    data class Home(
        val tab: LuachTab,
    ) : LuachPage

    enum class Card : LuachPage {
        ZMANIM,
        ALERTS,
        PLACE,
        CHANUKAH,
        NETZ_AND_SHKIAH,
        COMPASS,
        HOME_PAGE,
        CALENDAR,
        LANGUAGE,
        TOUR,
        HELP,
        ABOUT,
        ADVANCED,
        REPORT,
    }

    /** The page of the zman whose row in the zmanim table has this [key]. */
    data class OfZman(
        val key: String,
    ) : LuachPage

    /** The page of an alert to change, or of one still to be saved. */
    data class OfAlert(
        val alert: Alert,
        val isNew: Boolean,
    ) : LuachPage {
        val title: StringResource get() = if (isNew) Res.string.alert_new else Res.string.alert_edit
    }

    data class Help(
        val topic: HelpTopic,
    ) : LuachPage
}

/** The page that sets how this zman is found, that of netz and shkiah where he can pick a height; null where none does. */
internal val DayZman.setting: LuachPage?
    get() =
        when (this) {
            Zman.SUNRISE, Zman.SUNSET -> LuachPage.Card.NETZ_AND_SHKIAH

            // It is at tzeis, or at its own 8.5 degrees if those are later, as that page says.
            Zman.HAVDALAH -> Zman.NIGHTFALL.setting

            is Zman -> CalendarTime.of(this)?.let { LuachPage.OfZman(it.key) }

            is LuachZman -> LuachPage.OfZman(ZmanimTable.key(this)).takeIf { only == null }
        }

/** The first run's pages, in order; [ANOTHER_CITY] opens over [PLACE] to answer it again. */
enum class SetupStep(
    /** Whether it is a question of its own, and so a part of the bar. */
    val asks: Boolean = true,
) {
    LANGUAGE,
    PLACE,
    ANOTHER_CITY(asks = false),
    PRESET,

    /** The end of the questions, which offers the tour. */
    FINISH(asks = false),
    TOUR(asks = false),
}

/** What this app keeps on the phone of its own. A released key never changes, or what he chose is lost. */
internal enum class LuachSetting(
    override val key: String,
) : PhoneSetting {
    SETUP_DONE("setup-done"),
    WHATS_NEW_SEEN("whats-new-seen"),
    SAVED_PLACES("saved-places"),
    CALENDAR_STRIP_HINTED("calendar-strip-hinted"),
    ZMANIM_STRIP_HINTED("zmanim-strip-hinted"),
    TODAY_STRIP_HINTED("today-strip-hinted"),
    PRESET("zmanim-preset"),
    CHANUKAH_LIGHTING("chanukah-lighting"),
    TILES("today-tiles"),
    PINNED_TILES("today-tiles-pinned"),
    TILE_SIZE("today-tile-size"),
    TILE_SHOWS("today-tile-shows"),
    TILES_FADE("today-tiles-fade"),
    TILES_LIFT("today-tiles-lift"),
    TILES_REARRANGE("today-tiles-rearrange"),
    MAY_LEAD("today-may-lead"),
    SEEN_CARDS("today-seen-cards"),
    ALERTS("alerts"),
    NOTIFICATIONS_ASKED("alerts-asked"),
    ON_NEVER_SLEEPING_LIST("alerts-never-sleeping"),
    BY_HEIGHT("netz-by-height"),
    PLACE_OF_HEIGHT("place-of-height"),
    HEIGHT("height"),
    FACING_LINE("compass-line"),
    FACING_LARGE("compass-large"),
    TOUR_WAITS("tour-waits"),
}

/** The one object the phone holds behind the app's screens. All calls come from the main thread. */
class LuachModel(
    private val store: Store,
    clock: Clock = Clock.System,
    /** Whatever he saves may change when his alerts ring. */
    onSaved: () -> Unit = {},
) : AppState(clock) {
    val shitos = ShitosKeeper(store)

    private val settings = shitos.settings

    /** His tiles, and what else Today goes by. */
    val todays = TodayKeeper(store, settings)

    val alerts = AlertsKeeper(store, settings)

    /** The activity sets it, and restores [NoPhone] when destroyed. */
    var phone: LuachPhone = NoPhone

    init {
        store.onSaved = {
            changed()
            onSaved()
        }
    }

    override fun returnToApp() {
        locations.onReturn()
        returnedAt = now()
        phone.onReturn()
        inFront = true
    }

    override fun leaveApp() {
        inFront = false
    }

    val locations = LocationKeeper(store, settings, clock, PlaceRules()) { phone }

    private inner class PlaceRules : LocationRules {
        override val mayAsk: Boolean get() = inFront && !settingUp
        override val tellsOfMoves: Boolean get() = false
        override val keepsPicked: Boolean get() = true

        override fun moved(
            from: Place,
            to: Place,
        ) = Unit

        override fun arrivedLate(place: Place) = Unit
    }

    /** The cities he picked, to switch between. */
    fun savedPlaces(): List<Place> = settings.places(LuachSetting.SAVED_PLACES)

    /** Goes by the city [place] from now on, and saves it. */
    fun pickPlace(place: Place) {
        locations.chooseDefaultPlace(place)
        val saved = savedPlaces()
        if (place !in saved) settings.putPlaces(LuachSetting.SAVED_PLACES, saved + place)
    }

    /** Goes by wherever the phone is from now on, [place] at the moment. It needs no saving. */
    fun followPhone(place: Place) = locations.chooseDefaultPlace(place, LocationSource.PHONE)

    /**
     * Reads the height of [place] from the city list, for netz and shkiah as they are seen there, unless it is kept
     * already or no height is gone by there.
     */
    suspend fun learnHeight(place: Place) {
        if (!place.mayGoByHeight || shitos.height?.place == place) return
        val meters = BundledPlaces.service().heightAt(place.latitude, place.longitude) ?: return
        shitos.keepHeight(PlaceHeight(place, meters))
    }

    fun removePlace(place: Place) = settings.putPlaces(LuachSetting.SAVED_PLACES, savedPlaces() - place)

    /** What is open: Today at the root, the page on screen last. */
    val pages = BackStack<LuachPage>(LuachPage.Home(LuachTab.TODAY))

    /** The tab under whatever is open over it. */
    val tab: LuachTab
        get() = pages.last<LuachPage.Home>().tab

    fun selectTab(tab: LuachTab) {
        val page = LuachPage.Home(tab)
        // Today itself answers a tap on its tab while it is on show.
        if (tab == LuachTab.TODAY && pages.pages.last() != page) openToday() else pages.backToRoot(page)
    }

    /** Shows Today as it first opens, whatever is open and wherever he was on it. */
    fun openToday() {
        bannerPlace = null
        todayOpening = Uuid.random()
        pages.backToRoot(LuachPage.Home(LuachTab.TODAY))
    }

    /** Another each time Today is to show as it first does; never one that the phone kept what he left under. */
    internal var todayOpening: Uuid by mutableStateOf(Uuid.random())
        private set

    /** Where he is on Today's banner; null until it is shown. */
    internal var bannerPlace: BannerPlace? = null

    fun back() = pages.closeOnTop(pages.pages.last())

    /** The day whose card is open on the Luach tab, if any. */
    var luachDay: LocalDate? by mutableStateOf(null)

    /** The zman whose sheet is open, and the civil date it is of. A page opened from it goes back to it. */
    var openZman: Pair<DayZman, LocalDate>? by mutableStateOf(null)

    /** The questions are answered, but the tour was neither seen to its end nor turned down. */
    private var tourWaits: Boolean by settings.switch(LuachSetting.TOUR_WAITS, atFirst = false)

    /** The first run is not over, and its [steps] show in place of the tabs. */
    var settingUp: Boolean by mutableStateOf(!settings.isOn(LuachSetting.SETUP_DONE) || tourWaits)
        private set

    /** The first run's pages. Made when first shown, once the [phone] can say whether its language can be chosen. */
    val steps by lazy { BackStack(if (tourWaits) SetupStep.FINISH else asked.first()) }

    /** The questions this phone's first run asks. */
    private val asked get() =
        SetupStep.entries.filter { it.asks && (it != SetupStep.LANGUAGE || phone.canChooseLanguage) }

    /** Where [step] is among the questions, for its bar. */
    fun progress(step: SetupStep) = Progress(asked.count { it <= step }, asked.size)

    /** The way back from [step]; null on the first. */
    fun stepBack(step: SetupStep): (() -> Unit)? =
        if (step == steps.pages.first()) null else ({ steps.closeOnTop(step) })

    /** The questions are answered. What is left of the first run is the tour, where the phone can play it. */
    fun endQuestions() {
        store.transaction {
            settings.put(LuachSetting.SETUP_DONE, JsonPrimitive(true))
            // A new phone has nothing new to see.
            sawWhatsNew()
            tourWaits = hasTour
        }
        if (hasTour) steps.startOver(SetupStep.FINISH) else settingUp = false
    }

    /** Ends the first run with its tour, seen or turned down. */
    fun endTour() {
        tourWaits = false
        settingUp = false
    }

    val hasTour: Boolean get() = phone.memoryDriver != null

    /** What to show once after an update; null until the next one. */
    fun whatsNew(): WhatsNew? = updateSince(settings.text(LuachSetting.WHATS_NEW_SEEN), phone.release)

    fun sawWhatsNew() = settings.put(LuachSetting.WHATS_NEW_SEEN, JsonPrimitive(phone.release))

    internal fun hint(shown: LuachSetting): (() -> Unit)? = settings.hint(shown)

    fun calendarView(): CalendarView = settings.calendarView

    fun changeCalendarView(change: (CalendarView) -> CalendarView) {
        settings.calendarView = change(settings.calendarView)
    }

    /** The times of [date] at [place], by what the sun does there that day. */
    fun zmanim(
        date: LocalDate,
        place: Place,
    ): ZmanimDay {
        val clock = shitos.clock
        val candles = chanukahRow(clock, date, place, shitos.chanukah)
        return zmanimDay(date, place, clock, shitos.shitos, clock.sunDay(date, place), listOfNotNull(candles))
    }

    /** Everything Today shows at [now] in [place], to him who was shown the cards in [seen]. */
    fun today(
        now: Instant,
        place: Place,
        seen: Set<String>,
    ): Today = shitos.clock.today(now, place, choices(seen))

    /** The cards he was shown before, but for one that goes once it was seen, while he stays on it. */
    internal fun seenBefore(
        now: Instant,
        place: Place,
    ): Set<String> {
        val seen = todays.seen
        val his = bannerPlace?.card
        if (his == null || today(now, place, seen).cards.any { it.coming == his }) return seen
        val stays = today(now, place, seen - his).run { cards[pageFrom(bannerPlace)].coming == his }
        return if (stays) seen - his else seen
    }

    /** What the home screen widgets show at [now] in [place]. */
    fun atAGlance(
        now: Instant,
        place: Place,
    ): AtAGlance = shitos.clock.atAGlance(now, place, choices(todays.seen))

    private fun choices(seen: Set<String>) =
        TodayChoices(shitos.shitos, shitos.chanukah, todays.mayLead, todays.tiles, seen)

    /** Where any zman of a civil date stands at [now] in [place]. */
    fun zmanFacts(
        place: Place,
        now: Instant,
    ): (DayZman, LocalDate) -> ZmanFact = shitos.clock.zmanFacts(place, now, shitos.shitos)

    /** The sheet of [zman] on [date] at [place], as it stands at [now]. */
    fun zmanSheet(
        zman: DayZman,
        date: LocalDate,
        place: Place,
        now: Instant,
    ): ZmanSheet = shitos.clock.zmanSheet(zman, date, place, now, shitos.shitos)

    /**
     * Goes by [shita] in the zman of [choice], whose times he sees on [date] at [place]. Kiddush Levana can then be on
     * another day, and its open sheet goes there with it, or closes if that month has none.
     */
    internal fun choose(
        choice: ZmanChoice,
        shita: Shita,
        date: LocalDate,
        place: Place,
    ) {
        if (openZman != null && choice.zman.isOccasional) {
            val at = shitos.times(choice, listOf(shita), date, place)[shita]
            openZman = at?.let { choice.zman to place.dateOf(it) }
        }
        shitos.choose(choice, shita)
    }

    /** Whether the phone was asked to let the alerts show, and whether he put the app on a list that no app can read. */
    var notificationsAsked: Boolean by settings.switch(LuachSetting.NOTIFICATIONS_ASKED, atFirst = false)
    var onNeverSleepingList: Boolean by settings.switch(LuachSetting.ON_NEVER_SLEEPING_LIST, atFirst = false)

    /** An alert to start a new one from: [of] what it is, and not saved yet. */
    fun newAlert(of: AlertOf = AlertOf.OfZman(LuachZman.LATEST_SHEMA)) =
        Alert(Uuid.random().toString(), of, Alert.firstMinutes(of))

    /** Saves [alert], which is then on. The first time, it asks the phone to let them show. */
    fun setAlert(alert: Alert) {
        alerts.save(alert.copy(isOn = true))
        if (notificationsAsked || phone.notificationsAllowed == true) return
        phone.requestNotifications()
        notificationsAsked = true
    }

    /** The next [count] times [alert] rings, by the city and the shitos he has now; none before he chose a city. */
    fun nextRings(
        alert: Alert,
        count: Int,
    ): List<Ring> {
        val place = locations.place ?: return emptyList()
        return shitos.clock
            .rings(alert, now(), place, shitos.shitos)
            .take(count)
            .toList()
    }

    /** Every time his alerts ring in the days that the phone is set ahead, with any now due that is not over. */
    fun ringsAhead(): List<Ring> {
        val place = locations.place ?: return emptyList()
        return shitos.clock.rings(alerts.alerts, now(), now() + DAYS_SET_AHEAD.days, place, shitos.shitos)
    }

    /** The month running over [days] at [place]. */
    fun month(
        days: ClosedRange<LocalDate>,
        today: LocalDate,
        place: Place,
    ): MonthGrid<Unit> {
        val clock = shitos.clock
        return spanGrid(
            days,
            today,
            calendarDay = { clock.calendarDay(it, place) },
            // By what the sun does, as the day's own card.
            restTime = { clock.restTimeOn(it, place, clock.sunDay(it, place).times) },
            own = {},
        )
    }
}
