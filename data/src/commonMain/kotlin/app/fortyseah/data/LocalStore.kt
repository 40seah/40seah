package app.fortyseah.data

import app.cash.sqldelight.db.SqlDriver
import app.fortyseah.data.sync.ShareState
import app.fortyseah.data.sync.Showing
import app.fortyseah.store.Store
import app.fortyseah.store.StoreParts
import app.fortyseah.store.recordJson
import app.fortyseah.zmanim.validOrNull
import kotlin.time.Clock

/** 40seah's own store: the shared [Store], with her entries, her minhag and what sharing keeps. */
class LocalStore(
    driver: SqlDriver,
    wallClock: Clock = Clock.System,
) : Store(driver, wallClock) {
    val entries = EntryRepository(this)
    val settings = SettingsRepository(this)

    private val state by kept(::storedState)

    init {
        // A state that cannot be read stops the app as it opens.
        val _ = state
    }

    /** What sharing keeps between runs, one row of `meta`. It never goes among the settings. */
    internal var shareState: ShareState
        get() = state
        set(value) = transaction { db.metaQueries.put(SHARING_KEY, recordJson.encodeToString(value)) }

    private fun storedState(): ShareState {
        val stored = meta(SHARING_KEY) ?: return ShareState()
        // The decoder's own error quotes the state, with its boxes' names.
        return checkNotNull(validOrNull { recordJson.decodeFromString<ShareState>(stored) }) {
            "The sharing state cannot be read"
        }
    }

    /** Whether this phone shows another phone's calendar. */
    val viewing: Boolean get() = state.pairing is Showing

    /** Whether this phone may change the calendar it holds: the one place that decides it. */
    val canEdit: Boolean get() = !viewing

    @StoreParts
    override fun checkCanEdit() = check(canEdit) { "Another phone's calendar is shown here, and only it changes it" }

    internal companion object {
        const val SHARING_KEY = "sharing"
    }
}
