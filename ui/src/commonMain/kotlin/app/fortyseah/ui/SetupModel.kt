package app.fortyseah.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.fortyseah.data.sync.Sharing
import app.fortyseah.design.model.Progress
import app.fortyseah.places.Place
import app.fortyseah.ui.model.Flag
import app.fortyseah.ui.model.PhoneValue
import app.fortyseah.ui.model.WhatsNew
import app.fortyseah.ui.model.release
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * What the first run shows, in order. After an update a phone is shown once each whose [number] is above the last it
 * was asked ([SetupModel.askNew]), so numbers never go down: a new one goes last, or shares the number of the one after.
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
    WHERE(1),
    ANOTHER_CITY(1, over = WHERE),

    /** The code that brings another phone's calendar, for a phone whose user asked for one on [WELCOME]. */
    CODE(1),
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
class SetupModel(
    private val core: ModelCore,
    private val settings: SettingsModel,
    private val sharing: Sharing?,
    /** Whether this phone can open a card ([AppModel.offers]): a step that leads to one is shown only then. */
    private val offers: (CardKind) -> Boolean,
    /** Where the calendar's times are worked out for, which "Where are you?" waits for. */
    private val place: () -> Place?,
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
    internal fun asked(): Int =
        SetupStep.LATEST.takeIf { core.viewing }
            ?: core.store.settings[PhoneValue.ASKED]
                ?.jsonPrimitive
                ?.intOrNull
            ?: if (neverSetUp && !core.hasEntries) 0 else 1

    /** Shows the first run from its beginning, or nothing once it was gone through. */
    internal fun startFirstRun() {
        current = null
        if (asked() == 0) startSetup()
    }

    /** No setup was finished on this phone: a new one, or one whose entries came from a backup. */
    internal val neverSetUp: Boolean get() = core.store.settings[PhoneValue.SETUP_DONE] == null

    /** Shows what this phone was not yet asked, if anything. */
    private fun startSetup() {
        askedBefore = asked()
        newBefore = neverSetUp
        current = shown.firstOrNull()
    }

    /** What this run of setup shows. Not kept: the phone's [ModelCore.platform] is set only after a first run begins. */
    private val shown: List<SetupStep> get() = SetupStep.entries.filter { it.number > askedBefore && applies(it) }

    private fun applies(step: SetupStep): Boolean =
        when (step) {
            SetupStep.WELCOME, SetupStep.WHERE -> true

            SetupStep.LANGUAGE -> offers(CardKind.LANGUAGE)

            SetupStep.MINHAG -> !fromAnotherPhone

            // Never a step of its own: [changeCity] opens it.
            SetupStep.ANOTHER_CITY -> false

            SetupStep.CODE -> fromAnotherPhone

            SetupStep.REMINDERS -> !fromAnotherPhone && (newBefore || remindersMayStop())

            SetupStep.FINISH -> askedBefore == 0 && offers(CardKind.TOUR)

            SetupStep.TOUR -> offers(CardKind.TOUR)
        }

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
        if (step != current || (step == SetupStep.WHERE && place() == null)) return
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
        core.store.transaction {
            val firstRun = asked() == 0
            // Setup before the numbers always asked for notifications and kept no word of it: no prompt may show again.
            if (!neverSetUp &&
                core.store.settings[PhoneValue.ASKED] == null
            ) {
                core.setFlag(Flag.NOTIFICATIONS_ASKED, true)
            }
            core.put(PhoneValue.SETUP_DONE, JsonPrimitive(true))
            core.put(PhoneValue.ASKED, JsonPrimitive(number))
            if (firstRun) {
                core.setFlag(Flag.PAST_PERIODS_OFFER, true)
                // A new phone has nothing new to see: What's new waits for the next update.
                sawWhatsNew()
            }
        }

    /** What Today shows once after an update, past the first run and the lock; null until the next update. */
    fun whatsNew(): WhatsNew? {
        val seen = core.store.settings.text(PhoneValue.WHATS_NEW_SEEN)
        val running = core.platform.release
        return WhatsNew(
            running,
            seen,
        ).takeIf { running.isNotEmpty() && running != seen && current == null && !locked() }
    }

    /** What's new was closed, or had nothing to show for this version. */
    fun sawWhatsNew() = core.put(PhoneValue.WHATS_NEW_SEEN, JsonPrimitive(core.platform.release))
}
