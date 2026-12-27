package app.fortyseah.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.fortyseah.data.LocalStore
import app.fortyseah.data.sync.Sharing
import app.fortyseah.data.sync.SharingPhone
import app.fortyseah.data.sync.sharingPhone
import app.fortyseah.places.Place
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.NotificationPrefs
import app.fortyseah.ui.model.NotificationPrefsCodec
import app.fortyseah.ui.model.Offer
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.zmanim.ui.place.LocationKeeper
import app.fortyseah.zmanim.ui.place.LocationRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The app's name, never translated: on Welcome, in file names and reports, and as the export file's extension. */
const val APP_NAME = "40seah"

/** The project's code on GitHub, which every link to it starts from. */
const val REPOSITORY = "https://github.com/40seah/40seah"

/** [path] in the repository, as `main` has it. */
fun repositoryFile(path: String) = "$REPOSITORY/blob/main/$path"

/**
 * The one object the phone holds behind 40seah's screens. Each job has a part of its own, and this joins them: what
 * follows another phone's calendar coming or going, the app leaving the screen and returning, and its lock.
 */
@OptIn(ModelWorkings::class)
class AppModel(
    store: LocalStore,
    platform: Platform = NoPlatform,
    clock: Clock = Clock.System,
    phone: SharingPhone? = sharingPhone(),
    /** Where sharing runs, on the main thread, and nothing else: [SyncModel.removeNow] ends all that is in it. */
    sharingScope: CoroutineScope = MainScope(),
    /**
     * The calendar here or how sharing stands may have changed with no tap: the phone sets its reminders and its next
     * syncs again, and gives the job that does. Not the [Platform]'s, which goes with the screens while a sync goes on.
     */
    private val onSynced: () -> Job? = { null },
) : ModelCore(store, platform, clock) {
    /** Shares this phone's calendar or shows another's; null where sharing is not offered. */
    val sharing: Sharing? = phone?.let { Sharing(store, it, clock, ::arrived, ::removed) }

    val settings = SettingsModel(this, store)

    /** Her place: found, chosen, kept and asked about (ADR 0110). What only 40seah's calendar adds is [WhenSheMoves]. */
    val locations = LocationKeeper(store, store.settings, clock, WhenSheMoves()) { this.platform }

    val calendar = CalendarModel(this, store, settings, locations)
    val reminders = RemindersModel(this, store, settings, calendar)
    val pages: PagesModel = PagesModel { entry.cancel() }
    val saves: SavesModel =
        SavesModel(this, store, settings, calendar, locations) { saved, to -> entry.timeIn(saved, to) }
    val shailahs = ShailahsModel(this, store, calendar, saves, pages)
    val entry: EntryModel = EntryModel(this, store, settings, calendar, saves, shailahs, pages) { returnedAt }
    val bedikos = BedikosModel(this, store, calendar, saves, entry)
    val sync = SyncModel(this, sharing, sharingScope, onSynced)
    val setup = SetupModel(this, store, settings, calendar, sharing, ::offers) { locked }
    val records = RecordsModel(this, store, calendar, saves, sharing, sync)

    /** Another phone's calendar came, in the transaction that saves it: this phone is asked nothing more of setup. */
    private fun arrived() {
        store.onceCommitted {
            startOver()
            val _ = onSynced()
        }
        forgetCalendar()
        // As after a first run: What's new waits for the next update.
        if (setup.neverSetUp) setup.sawWhatsNew()
    }

    /** The other phone's calendar goes, in the transaction that removes it: this one is as new, but for its own ways. */
    private fun removed() {
        store.onceCommitted(::startOver)
        forgetCalendar()
        store.settings.remove(PhoneValue.SETUP_DONE)
        store.settings.remove(PhoneValue.ASKED)
    }

    /** Drops what this phone keeps about the calendar on it, as another's comes in its place or goes. */
    private fun forgetCalendar() {
        store.settings.remove(PhoneValue.TO_CONFIRM)
        store.settings.remove(Flag.PAST_PERIODS_OFFER)
        // Another's reminders are off until turned on. What is hidden stays hidden: a choice of privacy, as the lock is.
        val old = settings.notificationPrefs()
        val off = if (viewing) ReminderKind.entries.toSet() else ReminderKind.START_OFF
        val prefs = NotificationPrefs(off, discreet = old.discreet, discreetText = old.discreetText)
        store.settings.put(PhoneValue.NOTIFICATIONS, NotificationPrefsCodec.encode(prefs))
    }

    /** Another calendar is here than before: whatever was open or asked over the last one is dropped. */
    private fun startOver() {
        pages.selectTab(Tab.Today)
        pages.calendarDay = null
        locations.sawTravel()
        sawRefused()
        setup.startFirstRun()
        revision++
    }

    private inner class WhenSheMoves : LocationRules {
        override val mayAsk: Boolean get() = !viewing && inFront && !locked && setup.current == null

        /** Not of another phone's calendar, which does not move with this one, nor as she first says where she is. */
        override val tellsOfMoves: Boolean get() = !viewing && setup.asked() > 0

        /** Whether the seven days end sooner than where the hefsek was made at [to], and not at [from]. */
        override fun cautions(
            from: Place,
            to: Place,
        ): Boolean {
            val now = clock.now()
            val soonerAt = { place: Place -> calendar.snapshotOf(place, now).today.sevenDaysEndSooner }
            return soonerAt(to) && !soonerAt(from)
        }

        override fun arrivedLate(place: Place) = entry.cityArrivedLate(place)
    }

    /** Where this phone is has to be said, and setup, which asks for it, is over. */
    val ownPlaceNeeded: Boolean get() = setup.current == null && locations.needed

    /** As [ownPlaceNeeded], before any screen; another phone's calendar needs only a place, and the Zmanim tab asks. */
    val placeNeeded: Boolean get() = if (viewing) calendar.place() == null else ownPlaceNeeded

    /** The app lock is up: nothing shows until the user unlocks. */
    var locked: Boolean by mutableStateOf(false)
        private set

    private var leftAt: Instant? = null

    /** When the app last came to the front, or else started. */
    var returnedAt: Instant by mutableStateOf(clock.now())
        private set

    /** The app is on screen: false between [leaveApp] and [returnToApp], when nothing needs to keep time. */
    var inFront: Boolean by mutableStateOf(true)
        private set

    /** Another city chosen on the Zmanim tab; null shows the usual place. */
    var zmanimPlace: Place? by mutableStateOf(null)
        private set

    /** Shows [place] on the Zmanim tab: another city, unless it is this phone's own and needs no asking. */
    fun showZmanimAt(place: Place) {
        zmanimPlace = place.takeIf { ownPlaceNeeded || it != locations.place }
    }

    init {
        locked = flag(Flag.APP_LOCK)
        setup.startFirstRun()
        // From before this was kept, or restored: counted from now.
        if (reminders.lastOpened() == null) reminders.keepOpened()
        store.onLogged = sync::sendSoon
    }

    /** What the card at the top of Today offers, if anything. */
    fun offer(): Offer? = Offer.entries.firstOrNull(::applies)

    private fun applies(offer: Offer): Boolean =
        flag(offer.flag) &&
            when (offer) {
                Offer.REMINDERS_OFF -> platform.notificationsAllowed == false && !settings.notificationPrefs().allOff
                Offer.PAST_PERIODS -> !hasEntries
            }

    fun take(offer: Offer) =
        when (offer) {
            Offer.REMINDERS_OFF -> platform.requestNotifications()
            Offer.PAST_PERIODS -> pages.open(Card(CardKind.PAST_PERIODS))
        }

    /** Not now: past periods are not offered again, nor are reminders until they have come again. */
    fun dismiss(offer: Offer) = setFlag(offer.flag, false)

    /** Remembers that the phone lets reminders come, to say so if it stops. */
    private fun noteReminders() {
        if (platform.notificationsAllowed == true && !flag(Flag.REMINDERS_CAME)) setFlag(Flag.REMINDERS_CAME, true)
    }

    /** A platform setting outside the store changed: screens read it again. */
    fun platformChanged() {
        revision++
        noteReminders()
    }

    /**
     * Whether [kind]'s card can be opened on this phone; a row to it is a tap only then. What she deleted stays on her phone, so on
     * another the card would say that nothing was.
     */
    fun offers(kind: CardKind): Boolean =
        when (kind) {
            CardKind.LANGUAGE -> platform.canChooseLanguage

            CardKind.BACKUP -> canEdit && platform.backupName != null

            CardKind.EXPORT -> records.canExport()

            CardKind.DELETED -> canEdit

            CardKind.CUSTOM -> settings.halachic().isEditable

            CardKind.SHARING -> sharing != null

            CardKind.SHARE_AGREE -> !viewing && sharing?.goesOn == false

            CardKind.SHARE_CODE, CardKind.SYNC_SERVER -> sharing?.on == false

            // How often is asked only for a server of one's own.
            CardKind.SYNC_EVERY -> viewing && sharing?.let { it.goesOn && it.server.isNotEmpty() } == true

            CardKind.TOUR -> platform.memoryDriver != null

            else -> true
        }

    /** Whether this phone sends reminders of [kind]: a hefsek and the bedikos are for the one who does them. */
    fun offers(kind: ReminderKind): Boolean =
        when (kind) {
            ReminderKind.HEFSEK -> !viewing
            ReminderKind.BEDIKAH -> !viewing && !settings.halachic().bedikos.keepsNone
            else -> true
        }

    /** The app came to the front: it locks again after [LOCK_GRACE] away. */
    fun returnToApp() {
        reminders.keepOpened()
        locations.onReturn()
        returnedAt = clock.now()
        platform.onReturn()
        noteReminders()
        inFront = true
        val left = leftAt
        if (flag(Flag.APP_LOCK) && (left == null || clock.now() - left >= LOCK_GRACE)) locked = true
        sync.syncNow()
    }

    fun unlock() {
        locked = false
    }

    /** The app went to the background or the phone locked: an entry still counting down saves at once. */
    fun leaveApp() {
        inFront = false
        leftAt = clock.now()
        reminders.keepOpened()
        // Allowed since she opened the app, as in setup.
        noteReminders()
        entry.leaveApp()
        platform.onLeave()
        if (sharing?.plan()?.soon == true) platform.finishAfterLeaving(sync.syncInBackground())
    }

    internal companion object {
        /** How long the app may be away before it locks again: a short grace period. */
        val LOCK_GRACE: Duration = 60.seconds
    }
}
