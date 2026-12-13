package app.fortyseah.ui.setup

import androidx.compose.runtime.Composable
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.Platform
import app.fortyseah.ui.SetupStep
import app.fortyseah.ui.parts.MainButton
import app.fortyseah.ui.parts.MainButtonOrSkip
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.setup_continue
import app.fortyseah.ui.res.setup_places_title
import app.fortyseah.ui.res.setup_ready
import app.fortyseah.ui.res.setup_start
import app.fortyseah.ui.settings.CardPage
import app.fortyseah.ui.settings.HomeChoices
import app.fortyseah.ui.settings.HomeRow
import app.fortyseah.ui.settings.LanguageChoices
import app.fortyseah.ui.settings.LanguageRow
import app.fortyseah.ui.settings.PastPeriodsCard
import app.fortyseah.ui.settings.PastPeriodsRow
import app.fortyseah.ui.settings.PlaceLookupChoices
import app.fortyseah.ui.settings.PresetRow
import app.fortyseah.ui.settings.cardTitle
import org.jetbrains.compose.resources.stringResource

/**
 * The first run: language, places, home location and past periods, then a Ready summary. Each step is the same
 * card as in Settings; everything else keeps its default and is set later in Settings.
 */
@Composable
fun FirstRun(
    step: SetupStep,
    model: AppModel,
    platform: Platform,
) {
    val back: (() -> Unit)? = if (model.hasOverlay) model::back else null
    val next = model::nextStep
    val proceed = stringResource(Res.string.setup_continue)
    when (step) {
        SetupStep.LANGUAGE -> {
            // No Skip: one tap on Continue accepts the phone's language.
            CardPage(cardTitle(Card(CardKind.LANGUAGE)), back, bottom = { MainButton(proceed, next) }) {
                LanguageChoices(platform)
            }
        }

        SetupStep.PLACES -> {
            CardPage(
                stringResource(Res.string.setup_places_title),
                back,
                bottom = { MainButtonOrSkip(proceed, next, onSkip = next) },
            ) { PlaceLookupChoices(model, platform) }
        }

        SetupStep.HOME -> {
            CardPage(
                cardTitle(Card(CardKind.HOME)),
                back,
                bottom = { MainButtonOrSkip(proceed, next, onSkip = next) },
            ) {
                HomeChoices(model, platform, onDone = {})
            }
        }

        SetupStep.PAST_PERIODS -> {
            PastPeriodsCard(model, onBack = back, onDone = next, onSkip = next)
        }

        SetupStep.READY -> {
            Ready(model, platform, back)
        }
    }
}

@Composable
private fun Ready(
    model: AppModel,
    platform: Platform,
    back: (() -> Unit)?,
) {
    CardPage(
        stringResource(Res.string.setup_ready),
        back,
        bottom = { MainButton(stringResource(Res.string.setup_start), model::nextStep) },
    ) {
        Section(null) {
            LanguageRow(platform) { model.goToStep(SetupStep.LANGUAGE) }
            HomeRow(model) { model.goToStep(SetupStep.HOME) }
            // The rules are only seen here; they are changed later, in Settings.
            PresetRow(model, onClick = null)
            PastPeriodsRow(model) { model.goToStep(SetupStep.PAST_PERIODS) }
        }
    }
}
