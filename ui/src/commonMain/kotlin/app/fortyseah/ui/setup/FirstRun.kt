package app.fortyseah.ui.setup

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.PictureIcon
import app.fortyseah.design.parts.QuestionPage
import app.fortyseah.design.parts.QuietButton
import app.fortyseah.design.parts.SoftOutline
import app.fortyseah.design.parts.SoftShape
import app.fortyseah.design.parts.rememberPastDoubleTap
import app.fortyseah.design.res.setup_continue
import app.fortyseah.design.res.setup_later_in_settings
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.Space
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.shell.LanguageQuestion
import app.fortyseah.shell.rememberNotificationsAllowed
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.Platform
import app.fortyseah.ui.SetupStep
import app.fortyseah.ui.calendar.DayTimes
import app.fortyseah.ui.model.HomeIcon
import app.fortyseah.ui.parts.AppMark
import app.fortyseah.ui.parts.TestingNotice
import app.fortyseah.ui.rememberHalachic
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.app_name
import app.fortyseah.ui.res.icon_explain
import app.fortyseah.ui.res.notif_about
import app.fortyseah.ui.res.offer_dismiss
import app.fortyseah.ui.res.section_reminders
import app.fortyseah.ui.res.setup_later
import app.fortyseah.ui.res.sharing_ended
import app.fortyseah.ui.res.tour_offer_line
import app.fortyseah.ui.res.tour_offer_title
import app.fortyseah.ui.res.tour_show
import app.fortyseah.ui.res.welcome_line
import app.fortyseah.ui.res.welcome_other_phone
import app.fortyseah.ui.res.welcome_private
import app.fortyseah.ui.res.welcome_start
import app.fortyseah.ui.settings.AppIconChoices
import app.fortyseah.ui.settings.CodeToScan
import app.fortyseah.ui.settings.MinhagChoices
import app.fortyseah.ui.settings.MinhagimOf
import app.fortyseah.ui.settings.ReminderAccess
import app.fortyseah.ui.settings.WhereChoices
import app.fortyseah.ui.tour.Tour
import app.fortyseah.zmanim.ui.place.PlaceAnswer
import app.fortyseah.zmanim.ui.place.PlaceQuestion
import app.fortyseah.zmanim.ui.text.title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/**
 * One step of the first run at [now], or one new since an update. Each question is drawn from the card it has in
 * Settings, where everything else is set later; a city once known is answered with its times.
 */
@Composable
fun FirstRun(
    step: SetupStep,
    model: AppModel,
    platform: Platform,
    now: Instant,
) {
    when (step) {
        SetupStep.WELCOME -> {
            // Kept while the page slides away, once it has been said.
            val ended = remember { model.sharing?.endedThere == true }
            Question(
                step,
                model,
                stringResource(Res.string.app_name),
                stringResource(Res.string.welcome_line),
                picture = { SoftShape(SoftOutline.TWELVE) { AppMark() } },
                button = Res.string.welcome_start,
                centered = true,
            ) {
                if (ended) Note(stringResource(Res.string.sharing_ended), Modifier.fillMaxWidth(), TextAlign.Center)
                Note(stringResource(Res.string.welcome_private), Modifier.fillMaxWidth(), TextAlign.Center)
                TestingNotice(Modifier.padding(top = Space.Large))
                if (model.offers(CardKind.SHARING)) {
                    // Not at the foot: a short window at the largest text has no room there for a second button.
                    QuietButton(
                        stringResource(Res.string.welcome_other_phone),
                        rememberPastDoubleTap()({ model.setup.nextStep(step, fromAnotherPhone = true) }),
                        Modifier.fillMaxWidth().padding(top = Space.Large),
                    )
                }
            }
        }

        SetupStep.LANGUAGE -> {
            LanguageQuestion(platform, model.setup.progress(step), model.setup.stepBack(step)) {
                model.setup.nextStep(step)
            }
        }

        SetupStep.MINHAG -> {
            // Skip and Continue both keep what is marked, but only Continue makes it her pick.
            Question(
                step,
                model,
                stringResource(CardKind.MINHAG.title),
                stringResource(DesignRes.string.setup_later_in_settings),
                // Without one, every group shows on a phone, so she sees that there is more than the first.
                picture = null,
                skippable = true,
                onContinue = model.settings::pickMarkedPreset,
            ) {
                MinhagChoices(model, model.setup::openMinhagGroup) { model.settings.choosePreset(PresetId.CUSTOM) }
            }
        }

        SetupStep.MINHAG_GROUP -> {
            // No button: a pick closes it.
            val group = model.setup.minhagGroup
            Question(step, model, stringResource(group.title), line = null, picture = null, button = null) {
                MinhagimOf(group, model.rememberHalachic().preset) {
                    model.setup.answered(step) { model.settings.choosePreset(it) }
                }
            }
        }

        SetupStep.WHERE -> {
            val today =
                remember(
                    model.revision,
                    model.locations.location,
                    now,
                ) { model.calendar.today(now)?.let { model.calendar.day(it.date, now) } }
            if (today == null) {
                CitySearch(step, model)
            } else {
                PlaceAnswer(
                    today.place,
                    model.setup.progress(step),
                    model.setup.stepBack(step),
                    onNext = { model.setup.nextStep(step) },
                    onChange = model.setup::changeCity,
                ) { DayTimes(today) }
            }
        }

        SetupStep.ANOTHER_CITY -> {
            CitySearch(step, model)
        }

        SetupStep.CODE -> {
            // No button: the calendar ends setup as it comes.
            Question(
                step,
                model,
                stringResource(Res.string.welcome_other_phone),
                line = null,
                picture = null,
                button = null,
            ) { CodeToScan(model) }
        }

        SetupStep.ICON -> {
            Question(
                step,
                model,
                stringResource(CardKind.APP_ICON.title),
                stringResource(Res.string.icon_explain),
                picture = null,
            ) {
                AppIconChoices(model, platform)
                Note(stringResource(DesignRes.string.setup_later_in_settings))
            }
        }

        SetupStep.REMINDERS -> {
            val allowed = model.rememberNotificationsAllowed(platform)
            Question(
                step,
                model,
                stringResource(Res.string.section_reminders),
                stringResource(Res.string.notif_about),
                picture = { LockedReminder(platform.homeIcon ?: HomeIcon.LETTERS) },
                button = if (allowed) DesignRes.string.setup_continue else Res.string.setup_later,
            ) {
                ReminderAccess(model, platform)
                Note(stringResource(DesignRes.string.setup_later_in_settings))
            }
        }

        SetupStep.FINISH -> {
            Question(
                step,
                model,
                stringResource(Res.string.tour_offer_title),
                stringResource(Res.string.tour_offer_line),
                picture = { PictureIcon(SoftOutline.NINE, LineIcon.CHECK) },
                button = Res.string.tour_show,
                centered = true,
                instead = Res.string.offer_dismiss,
            ) {}
        }

        SetupStep.TOUR -> {
            Tour(model, onClose = { model.setup.endSetup(step) }, ownsBack = true)
        }
    }
}

/** The page that asks where she is. A city picked while it is on screen is kept, and closes a search over one. */
@Composable
private fun CitySearch(
    step: SetupStep,
    model: AppModel,
) = PlaceQuestion(model.setup.progress(step), model.setup.stepBack(step)) {
    WhereChoices(model) { model.setup.answered(step) { model.locations.chooseDefaultPlace(it) } }
}

/** The page of [step], with its bar, the ways back and on, and [instead] a button that leaves out what follows. */
@Composable
private fun Question(
    step: SetupStep,
    model: AppModel,
    title: String,
    line: String?,
    picture: (@Composable () -> Unit)?,
    button: StringResource? = DesignRes.string.setup_continue,
    skippable: Boolean = false,
    centered: Boolean = false,
    instead: StringResource? = null,
    onContinue: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) = QuestionPage(
    title,
    line,
    picture,
    model.setup.progress(step),
    model.setup.stepBack(step),
    onNext = {
        onContinue()
        model.setup.nextStep(step)
    },
    button = button,
    onSkip = if (skippable) ({ model.setup.nextStep(step) }) else null,
    centered = centered,
    instead = instead?.let { it to { model.setup.endSetup(step) } },
    content = content,
)
