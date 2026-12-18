package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import app.fortyseah.data.LocalStore
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.testing.History
import app.fortyseah.ui.entry.AnswerActions
import app.fortyseah.ui.entry.CountdownActions
import app.fortyseah.ui.entry.EntryActions
import app.fortyseah.ui.today.TodayScreen
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Duration

// 40seah's own fixtures for its screen tests; the drawing support they share with the zmanim app is in :screenkit.

/** [this] model with the first run finished, so the app shows its tabs. */
fun AppModel.pastFirstRun() = apply { while (setup != null) nextStep() }

/** Draws the app for [model] and presses the phone's Back once: true when the app left it to the phone. */
fun pressBack(model: AppModel): Boolean {
    var toThePhone = false
    val back = DirectNavigationEventInput()
    val phone =
        object : NavigationEventDispatcherOwner {
            override val navigationEventDispatcher =
                NavigationEventDispatcher(onBackCompletedFallback = { toThePhone = true }).apply { addInput(back) }
        }
    whileComposed(content = {
        CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides phone) { App(model) }
    }) { back.backCompleted() }
    return toThePhone
}

fun LocalStore.add(history: History) =
    history.entries.forEach {
        require(it.countsForVestos && !it.aboutBedikah) { "add() saves only the type, time, place and outcome" }
        entries.add(it.type, it.at, it.place, outcome = it.outcome)
    }

/** Today as drawn in a test: nothing happens on a tap. */
@Composable
fun TodayShot(
    state: TodayState,
    openShailahs: Int = 0,
    pastPeriodsOffer: Boolean = false,
) = TodayScreen(state, {}, false, {}, null, {}, openShailahs = openShailahs, pastPeriodsOffer = pastPeriodsOffer)

/** A countdown that does nothing, for drawing the screens that have one. */
object NoCountdownActions : CountdownActions {
    override fun pause() {}

    override fun tick(step: Duration) {}

    override fun submit() {}
}

/** An entry screen that does nothing, for drawing it. */
object NoEntryActions : EntryActions {
    override fun cancel() {}

    override fun pickType(type: EntryType) {}

    override fun showMore() {}

    override fun pickDate(date: LocalDate) {}

    override fun pickClock(time: LocalTime) {}

    override fun pickPlace(to: Place) {}

    override fun deleteEditing() {}
}

/** A shailah card that does nothing, for drawing it. */
object NoAnswerActions : AnswerActions {
    override fun pickAnswer(outcome: ShailahOutcome) {}

    override fun editAnswerNote(note: String) {}

    override fun cancel() {}

    override fun moveAnswer(step: Int) {}
}
