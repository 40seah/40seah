package app.fortyseah.zmanim.ui.place

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.fortyseah.places.ChosenLocationService
import app.fortyseah.places.Place
import app.fortyseah.places.PlaceLookup
import app.fortyseah.places.PlaceMatch
import app.fortyseah.store.Store
import app.fortyseah.store.StoredSettings
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.Clock

/** What an app adds to a [LocationKeeper]: when it may ask and tell her, and what else goes by her place. */
interface LocationRules {
    /** Whether the travel window may ask where she is now. */
    val mayAsk: Boolean

    /** Whether she is told that her place moved. */
    val tellsOfMoves: Boolean

    /** Whether a place she picked stays when the phone finds her elsewhere, until she picks where the phone is. */
    val keepsPicked: Boolean

    /** Whether moving from [from] to [to] calls for a caution, which she is told whatever else the move did. */
    fun cautions(
        from: Place,
        to: Place,
    ): Boolean

    /** She was at [place] since the app came back, and it is only now known. Called in the transaction that keeps it. */
    fun arrivedLate(place: Place)
}

/**
 * The one location an app keeps on the phone: found by the phone or chosen by her, kept in [settings], asked about when
 * the phone's clock says she left it, and searched for. [currentPhone] is what the phone does for it now.
 */
class LocationKeeper(
    private val store: Store,
    private val settings: StoredSettings,
    private val clock: Clock,
    private val rules: LocationRules,
    private val currentPhone: () -> PhoneLocator,
) {
    val phone: PhoneLocator get() = currentPhone()

    /** The one location kept, so the app opens with it and reminders behind it use it. */
    var location: Location? by mutableStateOf(stored(LocationSource.PHONE) ?: stored(LocationSource.CHOSEN))
        private set

    val place: Place? get() = location?.place

    /** The app came to the front with location not allowed, and the phone has found nothing since. */
    private var off: Boolean by mutableStateOf(false)

    /** Where she is has to be said: there is no place, or the phone's is kept with location off. */
    val needed: Boolean get() = location.let { it == null || (it.source == LocationSource.PHONE && off) }

    /** What the travel window shows, if anything. */
    var travel: Travel? by mutableStateOf(null)
        private set

    /** Where she was before a move she has not yet been told of, or has not read about. */
    private var movedFrom: Place? = null

    /** How many times the phone has reported its place, the same one again included. */
    var timesFound: Int by mutableIntStateOf(0)
        private set

    /** The place the phone last reported, even one [foundPlace] did not take. */
    var lastFound: Place? by mutableStateOf(null)
        private set

    /** Asks where she is if the phone's clock is not that of her place, unless she said she is still there. */
    fun checkTravel() {
        if (!rules.mayAsk) return
        val zone = phone.timeZone ?: return
        val place = place ?: return
        val stayedIn = settings.text(PlaceSetting.STAYED_IN_ZONE)
        if (stayedIn != null && stayedIn != zone.id) settings.remove(PlaceSetting.STAYED_IN_ZONE)
        if (stayedIn != zone.id && onAnotherClock(zone, place, clock.now())) {
            travel = Travel.Ask(zone, place)
        } else if (travel !is Travel.Moved) {
            tellMoved(greet = true)
        }
    }

    /** She is still at her place, whatever clock the phone is on: not asked again until it is in another zone. */
    fun stayedInPlace() {
        rememberZone()
        tellMoved(greet = false)
    }

    private fun rememberZone() {
        phone.timeZone?.let { settings.put(PlaceSetting.STAYED_IN_ZONE, JsonPrimitive(it.id)) }
    }

    /** She read that her times moved with her. */
    fun sawTravel() {
        travel = null
        movedFrom = null
    }

    /** She may have moved from [from]: told of once [tellMoved] is called, as from the first place she left. */
    private fun leaving(from: Place?) {
        if (rules.tellsOfMoves) movedFrom = movedFrom ?: from
    }

    /** Tells her what the move from [movedFrom] did: the caution always, another clock only if [greet]. */
    private fun tellMoved(greet: Boolean) {
        val from = movedFrom
        val to = place
        sawTravel()
        if (!rules.tellsOfMoves || from == null || to == null) return
        val cautioned = rules.cautions(from, to)
        if (cautioned || (greet && onAnotherClock(from.timeZone, to, clock.now()))) {
            travel = Travel.Moved(to, cautioned)
            movedFrom = from
        }
    }

    private fun offPhonesClock(place: Place) = phone.timeZone?.let { onAnotherClock(it, place, clock.now()) } == true

    /** Whether the times go by wherever the phone is; null in an app that always goes there once the phone finds her. */
    val followsPhone: Boolean?
        get() = if (rules.keepsPicked) location?.source == LocationSource.PHONE else null

    /**
     * She picked [place], a city or where the phone is, by its [source]: it replaces whatever was kept. The phone's own
     * place stays the phone's while it finds it, unless the app keeps the city she picked. It answers the travel window's
     * question. She is told only of a new caution.
     */
    fun chooseDefaultPlace(
        place: Place,
        source: LocationSource = LocationSource.CHOSEN,
    ) {
        val told = travel
        val from = this.place
        leaving(from)
        store.transaction {
            val stays = source == LocationSource.PHONE || !rules.keepsPicked
            if (stays && phone.locationAllowed && location == Location(place, LocationSource.PHONE)) {
                off = false
            } else {
                keep(Location(place, source))
            }
            if (told is Travel.Ask && place != from) rules.arrivedLate(place)
            if (offPhonesClock(place)) rememberZone()
        }
        // Else the phone found this place while she was picking it, and the window tells her so.
        if ((told as? Travel.Moved)?.place != place) store.onceCommitted { tellMoved(greet = false) }
    }

    /**
     * The phone found [place]: it replaces what was kept, and she is told of a move. One off the phone's own clock may
     * be old: it does not replace a city she picked that is on that clock, and otherwise [checkTravel] asks.
     */
    fun foundPlace(place: Place) {
        timesFound++
        lastFound = place
        off = false
        val found = Location(place, LocationSource.PHONE)
        // The phone reports its place each time the app opens, usually the same one: nothing to redo then.
        if (found == location) return
        val offClock = offPhonesClock(place)
        val picked = location?.takeIf { it.source == LocationSource.CHOSEN }?.place
        if (picked != null && (rules.keepsPicked || (offClock && !offPhonesClock(picked)))) return
        val from = this.place
        leaving(from)
        store.transaction {
            keep(found)
            if (place != from) rules.arrivedLate(place)
            // "Still in ..." was said of where she was.
            if (offClock && from != null && onAnotherClock(from.timeZone, place, clock.now())) {
                settings.remove(PlaceSetting.STAYED_IN_ZONE)
            }
        }
        if (!offClock) {
            tellMoved(greet = true)
            return
        }
        // The question was about where she was, and [checkTravel] asks nothing while she is away.
        val asked = travel is Travel.Ask
        travel = null
        if (asked) checkTravel()
    }

    private fun keep(kept: Location) {
        val other = LocationSource.entries.single { it != kept.source }
        settings.putPlace(kept.source.setting, kept.place, replacing = other.setting)
        store.onceCommitted { location = kept }
    }

    private fun stored(source: LocationSource): Location? = settings.place(source.setting)?.let { Location(it, source) }

    /** The app came to the front, before the phone looks for her again. */
    fun onReturn() {
        // Back on the clock of the place it asks about: no wait for the phone to find her.
        (travel as? Travel.Ask)?.let { if (!offPhonesClock(it.place)) travel = null }
        val allowed = phone.locationAllowed
        off = !allowed
        // A phone from before one location may hold both rows: the phone's stays only while location is allowed.
        val chosen = stored(LocationSource.CHOSEN) ?: return
        val found = stored(LocationSource.PHONE) ?: return
        keep(if (allowed) found else chosen)
    }

    /** Whether the phone's prompt for location was shown before. */
    var askedPhone: Boolean
        get() = settings.isOn(PlaceSetting.LOCATION_ASKED)
        set(asked) = settings.put(PlaceSetting.LOCATION_ASKED, JsonPrimitive(asked))

    private var lookup: PlaceLookup by mutableStateOf(PlaceLookup.of(settings.text(PlaceSetting.PLACE_LOOKUP)))

    /** Which service answers [search]. */
    var placeLookup: PlaceLookup
        get() = lookup
        set(chosen) {
            settings.put(PlaceSetting.PLACE_LOOKUP, JsonPrimitive(chosen.key))
            store.onceCommitted { lookup = chosen }
        }

    /** Searches through [placeLookup], with the city list in the app behind it. */
    suspend fun search(query: String): List<PlaceMatch> {
        if (query.isBlank()) return emptyList()
        val offline = BundledPlaces.service()
        return ChosenLocationService(placeLookup, offline, phone.phoneLookup(offline)).search(query.trim())
    }
}
