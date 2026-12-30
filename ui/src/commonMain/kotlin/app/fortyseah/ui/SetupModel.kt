package app.fortyseah.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.fortyseah.data.LocalStore
import app.fortyseah.data.sync.Sharing
import app.fortyseah.design.model.Progress
import app.fortyseah.shell.WhatsNew
import app.fortyseah.shell.release
import app.fortyseah.shell.updateSince
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.zmanim.MinhagGroup
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * What the first run shows, in order. After an update a phone is shown once each whose [number] is above the last it
 * was asked ([SetupModel.askNew]), so numbers never go down: a new one goes last, or shares the next one's number.
 */
enum class SetupStep(
    val number: Int,
    /** The question this page opens over, a step only while it is open; null for a question of its own. */
    val over: SetupStep? = null,
    /** Whether it asks something: a part of the bar, with a way back to the one before. */
    val asks: Boolean = true,
) {
    WELCOME(1, asks = false),
    LANGUAGE(1),
    MINHAG(1),

    /** The minhagim of the group she opened ([SetupModel.minhagGroup]). */
    MINHAG_GROUP(1, over = MINHAG),
    WHERE(1),
    ANOTHER_CITY(1, over = WHERE),

    /** The code that brings another phone's calendar, for a phone whose user asked for one on [WELCOME]. */
    CODE(1),

    /** On a new iPhone, which starts on the store's icon (ADR 0167). */
    ICON(2),
    REMINDERS(2),

    /** The end of a first run, which offers the tour. */
    FINISH(3, asks = false),
    TOUR(3, asks = false),
    ;

    companion object {
        /** The highest number: where a phone asked everything stands. */
        val LATEST: Int = entries.maxOf { it.number }
    }
}

/** The first run, and what a phone is asked once after an update: the step on screen, and the way through them. */
@OptIn(ModelWorkings::class)
class SetupModel internal constructor(
    private val core: ModelCore,
    private val store: LocalStore,
    private val settings: SettingsModel,
    private val calendar: CalendarModel,
    private val sharing: Sharing?,
    /** Whether this phone can open a card ([AppModel.offers]): a step that leads to one is shown only then. */
    private val offers: (CardKind) -> Boolean,
    private val locked: () -> Boolean,
) {
    /** The step on screen, of the first run or new since an update; null when none is. */
    var current: SetupStep? by mutableStateOf(null)
        private set

    /** Asked for on Welcome: the calendar comes from another phone, with her minhag, and reminders start off. */
    private var fromAnotherPhone = false

    /** [asked] and [neverSetUp] as [current] began, so a page on its way out keeps its bar and its Back. */
    private var askedBefore = 0
    private var newBefore = false

    /**
     * The highest [SetupStep.number] this phone was asked: 0 before its first run. One set up before the numbers, or
     * with entries restored from a backup, was asked the first ones. One that shows another's calendar is asked none.
     */
    @ModelWorkings
    internal fun asked(): Int =
        SetupStep.LATEST.takeIf { core.viewing }
            ?: store.settings[PhoneValue.ASKED]
                ?.jsonPrimitive
                ?.intOrNull
            ?: if (neverSetUp && !core.hasEntries) 0 else 1

    /** Shows the first run from its beginning, on a new phone's preset, or nothing once it was gone through. */
    @ModelWorkings
    internal fun startFirstRun() {
        current = null
        if (asked() != 0) return
        store.settings.startOnNewPhonesPreset()
        startSetup()
    }

    /** No setup was finished on this phone: a new one, or one whose entries came from a backup. */
    @ModelWorkings
    internal val neverSetUp: Boolean get() = store.settings[PhoneValue.SETUP_DONE] == null

    /** This phone is as one never set up: called in the transaction that removes another phone's calendar. */
    @ModelWorkings
    internal fun forget() {
        store.settings.remove(PhoneValue.SETUP_DONE)
        store.settings.remove(PhoneValue.ASKED)
    }

    /** Shows what this phone was not yet asked, if anything. */
    private fun startSetup() {
        askedBefore = asked()
        newBefore = neverSetUp
        current = shown.firstOrNull()
    }

    /** What this run of setup shows. Not kept: the phone's `platform` is set only after a first run begins. */
    private val shown: List<SetupStep> get() = SetupStep.entries.filter { it.number > askedBefore && applies(it) }

    private fun applies(step: SetupStep): Boolean =
        when (step) {
            SetupStep.LANGUAGE -> offers(CardKind.LANGUAGE)

            SetupStep.MINHAG -> !fromAnotherPhone

            SetupStep.CODE -> fromAnotherPhone

            SetupStep.ICON -> newBefore && !fromAnotherPhone && iconIsForSetup()

            SetupStep.REMINDERS -> !fromAnotherPhone && (newBefore || remindersMayStop())

            SetupStep.FINISH -> askedBefore == 0 && offers(CardKind.TOUR)

            SetupStep.TOUR -> offers(CardKind.TOUR)

            // One over another is never a step of its own: [openMinhagGroup] and [changeCity] open them.
            else -> step.over == null
        }

    /** Not on Android, which starts on a plain icon, and would close the app in the middle of setup. */
    private fun iconIsForSetup(): Boolean = offers(CardKind.APP_ICON) && !core.platform.closesForIcon

    /** Reminders come here now, but not once Android pauses the app. */
    private fun remindersMayStop(): Boolean =
        core.platform.notificationsAllowed == true && core.platform.pausesWhenUnused == true &&
            !settings.notificationPrefs().allOff

    /** The step Back on [step] leads to, if any: from the code to Welcome, for a calendar of his own after all. */
    private fun before(step: SetupStep): SetupStep? =
        step.over
            ?: if (step == SetupStep.CODE) SetupStep.WELCOME else shown.lastOrNull { it < step }?.takeIf { step.asks }

    /** The step on screen and those that Back goes to from it, a back stack of their own; empty when none is shown. */
    val stack: List<SetupStep> get() = generateSequence(current, ::before).toList().asReversed()

    /** Where [step] is among the questions asked here, for its bar; null for what asks nothing or is asked alone. */
    fun progress(step: SetupStep): Progress? {
        val questions = shown.filter { it.asks }
        val at = questions.indexOf(step.over ?: step) + 1
        return Progress(at, questions.size).takeIf { at > 0 && questions.size > 1 }
    }

    /** Back on [step], to the one [before]; null on the first. Does nothing once another step is on screen. */
    fun stepBack(step: SetupStep? = current): (() -> Unit)? {
        val before = step?.let(::before) ?: return null
        return { if (current == step) current = before }
    }

    /** Runs [answer], given on [step], if it is still on screen, and closes a step that is over another. */
    fun answered(
        step: SetupStep,
        answer: () -> Unit,
    ) {
        if (step != current) return
        answer()
        if (step.over != null) stepBack(step)?.invoke()
    }

    /** The group whose minhagim [SetupStep.MINHAG_GROUP] lists. */
    var minhagGroup: MinhagGroup by mutableStateOf(MinhagGroup.entries.first())
        private set

    /** Opens the minhagim of [group] over the minhag question; Back closes them, and so does picking one. */
    fun openMinhagGroup(group: MinhagGroup) {
        if (current != SetupStep.MINHAG) return
        minhagGroup = group
        current = SetupStep.MINHAG_GROUP
    }

    /** Opens the search for another city over "Where are you?"; Back closes it, and so does picking one. */
    fun changeCity() {
        if (current == SetupStep.WHERE) current = SetupStep.ANOTHER_CITY
    }

    /**
     * The step after [step], if it is still on screen, or Today after the last; WHERE waits until a place is known.
     * Welcome goes on to a calendar of this phone's own, or to one [fromAnotherPhone].
     */
    fun nextStep(
        step: SetupStep,
        fromAnotherPhone: Boolean = false,
    ) {
        if (step != current || (step == SetupStep.WHERE && calendar.place() == null)) return
        if (step == SetupStep.WELCOME) {
            this.fromAnotherPhone = fromAnotherPhone
            sharing?.sawEnded()
        }
        val next = shown.firstOrNull { it > step }
        // Past the last question nothing before it is asked again, though what follows is cut short.
        if (next?.asks != true) keepAsked(next?.let { it.number - 1 } ?: SetupStep.LATEST)
        current = next
    }

    /** Leaves out what follows [step], if it is still on screen, for good. */
    fun endSetup(step: SetupStep) {
        if (step != current) return
        keepAsked(SetupStep.LATEST)
        current = null
    }

    /** Asks what is new since this phone was last asked, if anything, once What's new is closed. */
    fun askNew() {
        if (current != null || locked() || asked() >= SetupStep.LATEST || whatsNew() != null) return
        startSetup()
        if (current == null) keepAsked(SetupStep.LATEST)
    }

    /** Every step up to [number] was shown or passed over; after a first run Today also offers past periods. */
    private fun keepAsked(number: Int) =
        store.transaction {
            val firstRun = asked() == 0
            // Setup before the numbers always asked for notifications and kept no word of it: no prompt may show again.
            if (!neverSetUp && store.settings[PhoneValue.ASKED] == null) core.setFlag(Flag.NOTIFICATIONS_ASKED, true)
            store.settings.put(PhoneValue.SETUP_DONE, JsonPrimitive(true))
            store.settings.put(PhoneValue.ASKED, JsonPrimitive(number))
            if (firstRun) {
                core.setFlag(Flag.PAST_PERIODS_OFFER, true)
                // A new phone has nothing new to see: What's new waits for the next update.
                sawWhatsNew()
            }
        }

    /** What Today shows once after an update, past the first run and the lock; null until the next update. */
    fun whatsNew(): WhatsNew? =
        updateSince(store.settings.text(PhoneValue.WHATS_NEW_SEEN), core.platform.release)
            ?.takeIf { current == null && !locked() }

    /** What's new was closed, or had nothing to show for this version. */
    fun sawWhatsNew() = store.settings.put(PhoneValue.WHATS_NEW_SEEN, JsonPrimitive(core.platform.release))
}
