package app.fortyseah.luach.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.fortyseah.design.parts.Section
import app.fortyseah.shell.LanguageQuestion
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.place.PlaceAnswer
import app.fortyseah.zmanim.ui.place.PlaceQuestion
import kotlin.time.Instant

/** The times that show him his place is right. */
private val shownAtFirst = listOf(Zman.SUNRISE, Zman.SUNSET, Zman.NIGHTFALL).map { it.title }

/** The first run's [step]: the language, where the phone lets it be chosen, and the place. */
@Composable
internal fun FirstRun(
    step: SetupStep,
    model: LuachModel,
    now: Instant,
) {
    val place = model.locations.place
    val progress = model.progress(step)
    val back = model.stepBack(step)
    if (step == SetupStep.LANGUAGE) {
        LanguageQuestion(model.phone, progress, back) { model.steps.push(SetupStep.PLACE) }
    } else if (step == SetupStep.PLACE && place != null) {
        PlaceAnswer(
            place,
            progress,
            back,
            onNext = model::endSetup,
            onChange = { model.steps.push(SetupStep.ANOTHER_CITY) },
        ) {
            val day = remember(place, now) { model.zmanim(place.dateOf(now), place) }
            Section(null) { day.rows.filter { it.title in shownAtFirst }.forEach { DayRow(day, it) } }
        }
    } else {
        PlaceQuestion(progress, back) {
            PlaceChoices(model) {
                model.pickPlace(it)
                model.steps.closeOnTop(SetupStep.ANOTHER_CITY)
            }
        }
    }
}
