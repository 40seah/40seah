package app.fortyseah.luach.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.fortyseah.design.parts.Section
import app.fortyseah.luach.ui.tour.Tour
import app.fortyseah.shell.LanguageQuestion
import app.fortyseah.shell.TourOffer
import app.fortyseah.shell.res.tab_settings
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.place.PlaceAnswer
import app.fortyseah.zmanim.ui.place.PlaceQuestion
import kotlin.time.Instant
import app.fortyseah.shell.res.Res as ShellRes

/** The times that show him his place is right: the calendar's own, but for candle lighting, which not every day has. */
private val shownAtFirst = (Zman.entries - Zman.CANDLE_LIGHTING).map { it.title }

/** The first run's [step]: the language, where the phone lets it be chosen, the place, whose shitos, and the tour. */
@Composable
internal fun FirstRun(
    step: SetupStep,
    model: LuachModel,
    now: Instant,
) {
    val place = model.locations.place
    val progress = model.progress(step)
    val back = model.stepBack(step)
    when (step) {
        SetupStep.LANGUAGE -> {
            LanguageQuestion(model.phone, progress, back) { model.steps.push(SetupStep.PLACE) }
        }

        SetupStep.PLACE if place != null -> {
            PlaceAnswer(
                place,
                progress,
                back,
                onNext = { model.steps.push(SetupStep.PRESET) },
                onChange = { model.steps.push(SetupStep.ANOTHER_CITY) },
            ) {
                val day = remember(place, now) { model.zmanim(place.dateOf(now), place) }
                Section(null) { day.rows.filter { it.title in shownAtFirst }.forEach { DayRow(day, it) } }
            }
        }

        SetupStep.PLACE, SetupStep.ANOTHER_CITY -> {
            PlaceQuestion(progress, back) {
                PlaceChoices(model) { model.steps.closeOnTop(SetupStep.ANOTHER_CITY) }
            }
        }

        SetupStep.PRESET -> {
            PresetQuestion(model, progress, back)
        }

        SetupStep.FINISH -> {
            TourOffer(
                ShellRes.string.tab_settings,
                onShow = { model.steps.startOver(SetupStep.TOUR) },
                onDismiss = model::endTour,
            )
        }

        SetupStep.TOUR -> {
            Tour(model, onClose = model::endTour, ownsBack = true)
        }
    }
}
