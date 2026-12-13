package app.fortyseah.ui.setup

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Platform
import app.fortyseah.ui.SetupStep
import app.fortyseah.ui.place.placeName
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.home_none
import app.fortyseah.ui.res.past_count
import app.fortyseah.ui.res.settings_custom
import app.fortyseah.ui.res.settings_home
import app.fortyseah.ui.res.settings_language
import app.fortyseah.ui.res.settings_past_periods
import app.fortyseah.ui.res.setup_continue
import app.fortyseah.ui.res.setup_places_title
import app.fortyseah.ui.res.setup_ready
import app.fortyseah.ui.res.setup_skip
import app.fortyseah.ui.res.setup_start
import app.fortyseah.ui.settings.CardPage
import app.fortyseah.ui.settings.HomeChoices
import app.fortyseah.ui.settings.LanguageChoices
import app.fortyseah.ui.settings.MainButton
import app.fortyseah.ui.settings.PastPeriodsCard
import app.fortyseah.ui.settings.PlaceLookupChoices
import app.fortyseah.ui.settings.QuietButton
import app.fortyseah.ui.settings.SettingRow
import app.fortyseah.ui.settings.languageName
import app.fortyseah.ui.settings.presetName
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
    when (step) {
        SetupStep.LANGUAGE -> {
            // No Skip: one tap on Continue accepts the phone's language.
            CardPage(stringResource(Res.string.settings_language), back, bottom = { Continue(next) }) {
                LanguageChoices(platform)
            }
        }

        SetupStep.PLACES -> {
            CardPage(stringResource(Res.string.setup_places_title), back, bottom = { ContinueOrSkip(next, next) }) {
                PlaceLookupChoices(model, platform)
            }
        }

        SetupStep.HOME -> {
            CardPage(stringResource(Res.string.settings_home), back, bottom = { ContinueOrSkip(next, next) }) {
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
    val revision = model.revision
    CardPage(
        stringResource(Res.string.setup_ready),
        back,
        bottom = { MainButton(stringResource(Res.string.setup_start), model::nextStep) },
    ) {
        if (platform.canChooseLanguage) {
            SettingRow(stringResource(Res.string.settings_language), languageName(platform.language)) {
                model.goToStep(SetupStep.LANGUAGE)
            }
        }
        SettingRow(
            stringResource(Res.string.settings_home),
            remember(revision) { model.homePlace() }?.let { placeName(it) } ?: stringResource(Res.string.home_none),
        ) { model.goToStep(SetupStep.HOME) }
        SettingRow(
            stringResource(Res.string.settings_custom),
            presetName(remember(revision) { model.halachic() }.preset),
            onClick = {},
            enabled = false,
        )
        SettingRow(
            stringResource(Res.string.settings_past_periods),
            stringResource(Res.string.past_count, remember(revision) { model.sightingCount() }.toString()),
        ) { model.goToStep(SetupStep.PAST_PERIODS) }
    }
}

@Composable
private fun Continue(onClick: () -> Unit) {
    MainButton(stringResource(Res.string.setup_continue), onClick)
}

@Composable
private fun ContinueOrSkip(
    onContinue: () -> Unit,
    onSkip: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Continue(onContinue)
        QuietButton(stringResource(Res.string.setup_skip), onSkip, Modifier.fillMaxWidth())
    }
}
