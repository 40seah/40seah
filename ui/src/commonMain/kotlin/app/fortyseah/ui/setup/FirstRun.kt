package app.fortyseah.ui.setup

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.Platform
import app.fortyseah.ui.SetupStep
import app.fortyseah.ui.calendar.DayTimes
import app.fortyseah.ui.parts.AppMark
import app.fortyseah.ui.parts.LinkLine
import app.fortyseah.ui.parts.MainButton
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.PictureIcon
import app.fortyseah.ui.parts.SoftOutline
import app.fortyseah.ui.parts.SoftShape
import app.fortyseah.ui.parts.StepPage
import app.fortyseah.ui.parts.TestingNotice
import app.fortyseah.ui.parts.rememberPastDoubleTap
import app.fortyseah.ui.place.placeLabel
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.app_name
import app.fortyseah.ui.res.change_location
import app.fortyseah.ui.res.moved_plain
import app.fortyseah.ui.res.moved_title
import app.fortyseah.ui.res.notif_about
import app.fortyseah.ui.res.section_reminders
import app.fortyseah.ui.res.setup_continue
import app.fortyseah.ui.res.setup_done
import app.fortyseah.ui.res.setup_later
import app.fortyseah.ui.res.setup_later_in_settings
import app.fortyseah.ui.res.welcome_line
import app.fortyseah.ui.res.welcome_private
import app.fortyseah.ui.res.welcome_start
import app.fortyseah.ui.settings.LanguageChoices
import app.fortyseah.ui.settings.MinhagChoices
import app.fortyseah.ui.settings.ReminderPermissions
import app.fortyseah.ui.settings.WhereChoices
import app.fortyseah.ui.settings.cardTitle
import app.fortyseah.ui.settings.rememberNotificationsAllowed
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.ui.theme.Space
import org.jetbrains.compose.resources.stringResource

/**
 * One question of the first run, or one new since an update. Each after Welcome is drawn from the same card as in
 * Settings, where everything else is set later.
 */
@Composable
fun FirstRun(
    step: SetupStep,
    model: AppModel,
    platform: Platform,
) {
    val back = model.stepBack
    val next = rememberPastDoubleTap()(model::nextStep)
    val progress = model.progress(step)
    val proceed = stringResource(Res.string.setup_continue)
    when (step) {
        SetupStep.WELCOME -> {
            StepPage(
                stringResource(Res.string.app_name),
                stringResource(Res.string.welcome_line),
                onBack = null,
                bottom = { MainButton(stringResource(Res.string.welcome_start), next) },
                picture = { SoftShape(SoftOutline.TWELVE) { AppMark() } },
                centered = true,
            ) {
                Note(stringResource(Res.string.welcome_private), Modifier.fillMaxWidth(), TextAlign.Center)
                TestingNotice(Modifier.padding(top = Space.Large))
            }
        }

        SetupStep.LANGUAGE -> {
            // No Skip: one tap on Continue accepts the phone's language.
            StepPage(
                cardTitle(Card(CardKind.LANGUAGE)),
                stringResource(Res.string.setup_later_in_settings),
                back,
                bottom = { MainButton(proceed, next) },
                picture = { PictureIcon(SoftOutline.NINE, LineIcon.GLOBE) },
                progress = progress,
            ) { LanguageChoices(platform) }
        }

        SetupStep.MINHAG -> {
            // Skip and Continue both keep what is marked, Chassidish until she picks another.
            StepPage(
                cardTitle(Card(CardKind.MINHAG)),
                stringResource(Res.string.setup_later_in_settings),
                back,
                bottom = { MainButton(proceed, next) },
                picture = { PictureIcon(SoftOutline.TWELVE, LineIcon.BOOK) },
                progress = progress,
                onSkip = next,
            ) { MinhagChoices(model) }
        }

        SetupStep.WHERE -> {
            // Another city, picked or found by the phone, ends the choosing.
            var choosing by rememberSaveable(model.place()) { mutableStateOf(model.place() == null) }
            val day = remember(model.revision, model.location) { model.today()?.let { model.day(it.date) } }
            val today = day.takeUnless { choosing }
            val place = today?.let { placeLabel(it.place) }
            StepPage(
                place?.let { stringResource(Res.string.moved_title, it) } ?: cardTitle(Card(CardKind.WHERE)),
                place?.let { stringResource(Res.string.moved_plain, it) },
                back,
                bottom = { MainButton(proceed, next, enabled = day != null) },
                picture = { PictureIcon(SoftOutline.FOUR, if (today == null) LineIcon.PIN else LineIcon.SUNSET) },
                progress = progress,
            ) {
                if (today == null) {
                    WhereChoices(model, platform) {
                        model.chooseDefaultPlace(it)
                        choosing = false
                    }
                } else {
                    DayTimes(today)
                    LinkLine(stringResource(Res.string.change_location), { choosing = true })
                }
            }
        }

        SetupStep.REMINDERS -> {
            val allowed = model.rememberNotificationsAllowed(platform)
            val finish = stringResource(if (allowed) Res.string.setup_done else Res.string.setup_later)
            StepPage(
                stringResource(Res.string.section_reminders),
                stringResource(Res.string.notif_about),
                back,
                bottom = { MainButton(finish, next) },
                picture = { LockedReminder() },
                progress = progress,
            ) {
                ReminderPermissions(model, platform)
                Note(stringResource(Res.string.setup_later_in_settings))
            }
        }
    }
}
