package app.fortyseah.ui.setup

import androidx.compose.runtime.Composable
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.Platform
import app.fortyseah.ui.SetupStep
import app.fortyseah.ui.parts.CardPage
import app.fortyseah.ui.parts.MainButton
import app.fortyseah.ui.parts.MainButtonOrSkip
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.setup_continue
import app.fortyseah.ui.settings.HomeChoices
import app.fortyseah.ui.settings.LanguageChoices
import app.fortyseah.ui.settings.cardTitle
import org.jetbrains.compose.resources.stringResource

/**
 * The first run: Welcome, the language where the phone offers a choice, then the home location. Each step is the
 * same card as in Settings; everything else keeps its default and is set later in Settings.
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
        SetupStep.WELCOME -> {
            // Placeholder: the Welcome screen replaces it.
            CardPage("", back, bottom = { MainButton(proceed, next) }) {}
        }

        SetupStep.LANGUAGE -> {
            // No Skip: one tap on Continue accepts the phone's language.
            CardPage(cardTitle(Card(CardKind.LANGUAGE)), back, bottom = { MainButton(proceed, next) }) {
                LanguageChoices(platform)
            }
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
    }
}
