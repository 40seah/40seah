package app.fortyseah.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.fortyseah.data.LocalStore
import app.fortyseah.data.StoredEntry
import app.fortyseah.places.Place
import app.fortyseah.ui.model.Flag
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.Clock
import kotlin.time.Instant

/** What only the model's parts may call, of the model and of each other: a screen calls what a part offers it. */
@RequiresOptIn("Call the part of the model that does this.", RequiresOptIn.Level.ERROR)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY, AnnotationTarget.PROPERTY_SETTER)
internal annotation class ModelWorkings

/**
 * What every part of the model works through: the [store], the phone, the clock, and the change every screen follows.
 * All calls come from the main thread, so the writes never meet.
 */
@OptIn(ModelWorkings::class)
sealed class ModelCore(
    protected val store: LocalStore,
    /** What the phone supplies: the activity sets it, and restores [NoPlatform] when destroyed. */
    var platform: Platform,
    protected val clock: Clock,
) {
    /** Whether this phone shows another phone's calendar. */
    val viewing: Boolean get() = store.viewing

    /** Whether this phone may change the calendar it holds. */
    val canEdit: Boolean get() = store.canEdit

    /** A tap here would have changed another phone's calendar: a window says so until [sawRefused]. */
    var refused: Boolean by mutableStateOf(false)
        private set

    fun sawRefused() {
        refused = false
    }

    /**
     * Whether a tap may change the calendar here: if not, it is [refused]. Every tap that writes asks this first, and the
     * store itself refuses the rest, as [RecordsModel.importFile].
     */
    @ModelWorkings
    internal fun mayEdit(): Boolean {
        refused = !canEdit
        return canEdit
    }

    /** Raised each time the store saves anything, and by [readAgain], so that screens read again. */
    var revision: Int by mutableIntStateOf(0)
        private set

    init {
        store.onSaved = ::readAgain
    }

    /** Something screens show, but the store does not hold, has changed. */
    @ModelWorkings
    internal fun readAgain() {
        revision++
    }

    val hasEntries: Boolean get() = store.entries.active().isNotEmpty()

    fun flag(flag: Flag): Boolean = store.settings.isOn(flag)

    fun setFlag(
        flag: Flag,
        on: Boolean,
    ) = store.settings.put(flag, JsonPrimitive(on))

    fun now(): Instant = clock.now()

    @ModelWorkings
    internal fun isToday(
        at: Instant,
        place: Place,
    ): Boolean = place.dateOf(at) == place.dateOf(clock.now())

    /** The entry [id], unless it is gone or deleted. */
    @ModelWorkings
    internal fun standing(id: String): StoredEntry? = store.entries.get(id)?.takeUnless { it.deleted }
}
