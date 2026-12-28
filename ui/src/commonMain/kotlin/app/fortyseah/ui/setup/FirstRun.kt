package app.fortyseah.ui.setup

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.design.parts.LinkLine
import app.fortyseah.design.parts.MainButton
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.PictureIcon
import app.fortyseah.design.parts.QuietButton
import app.fortyseah.design.parts.SoftOutline
import app.fortyseah.design.parts.SoftShape
import app.fortyseah.design.parts.StepPage
import app.fortyseah.design.parts.rememberPastDoubleTap
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.Space
import app.fortyseah.shell.LanguageChoices
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.Platform
import app.fortyseah.ui.SetupStep
import app.fortyseah.ui.calendar.DayTimes
import app.fortyseah.ui.parts.AppMark
import app.fortyseah.ui.parts.TestingNotice
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.app_name
import app.fortyseah.ui.res.change_location
import app.fortyseah.ui.res.notif_about
import app.fortyseah.ui.res.offer_dismiss
import app.fortyseah.ui.res.section_reminders
import app.fortyseah.ui.res.setup_continue
import app.fortyseah.ui.res.setup_later
import app.fortyseah.ui.res.setup_later_in_settings
import app.fortyseah.ui.res.sharing_ended
import app.fortyseah.ui.res.tour_offer_line
import app.fortyseah.ui.res.tour_offer_title
import app.fortyseah.ui.res.tour_show
import app.fortyseah.ui.res.welcome_line
import app.fortyseah.ui.res.welcome_other_phone
import app.fortyseah.ui.res.welcome_private
import app.fortyseah.ui.res.welcome_start
import app.fortyseah.ui.settings.CodeToScan
import app.fortyseah.ui.settings.MinhagChoices
import app.fortyseah.ui.settings.ReminderPermissions
import app.fortyseah.ui.settings.WhereChoices
import app.fortyseah.ui.settings.rememberNotificationsAllowed
import app.fortyseah.ui.tour.Tour
import app.fortyseah.zmanim.ui.place.placeName
import app.fortyseah.zmanim.ui.res.moved_plain
import app.fortyseah.zmanim.ui.res.moved_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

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
            // No Skip: one tap on Continue accepts the phone's language.
            Question(
                step,
                model,
                stringResource(CardKind.LANGUAGE.title),
                stringResource(Res.string.setup_later_in_settings),
                picture = { CardPicture(SoftOutline.NINE, CardKind.LANGUAGE) },
            ) { LanguageChoices(platform) }
        }

        SetupStep.MINHAG -> {
            // Skip and Continue both keep what is marked, but only Continue makes it her pick.
            Question(
                step,
                model,
                stringResource(CardKind.MINHAG.title),
                stringResource(Res.string.setup_later_in_settings),
                // Without one, both groups show on a phone, so she sees that there is more than the first.
                picture = null,
                skippable = true,
                onContinue = model.settings::pickMarkedPreset,
            ) { MinhagChoices(model) }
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
                // A place no city is near has no name to greet, and is called what its times call it.
                val city = today.place.label
                Question(
                    step,
                    model,
                    city?.let { stringResource(ZmanimRes.string.moved_title, it) } ?: placeName(today.place),
                    city?.let { stringResource(ZmanimRes.string.moved_plain, it) },
                    picture = { PictureIcon(SoftOutline.FOUR, LineIcon.SUNSET) },
                ) {
                    DayTimes(today)
                    LinkLine(
                        stringResource(Res.string.change_location),
                        rememberPastDoubleTap()(model.setup::changeCity),
                    )
                }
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

        SetupStep.REMINDERS -> {
            val allowed = model.rememberNotificationsAllowed(platform)
            Question(
                step,
                model,
                stringResource(Res.string.section_reminders),
                stringResource(Res.string.notif_about),
                picture = { LockedReminder() },
                button = if (allowed) Res.string.setup_continue else Res.string.setup_later,
            ) {
                ReminderPermissions(model, platform)
                Note(stringResource(Res.string.setup_later_in_settings))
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

/** The icon [kind] has in Settings, as a step's picture. */
@Composable
private fun CardPicture(
    outline: SoftOutline,
    kind: CardKind,
) = PictureIcon(outline, kind.icon!!)

/** The page that asks where she is. A city picked while it is on screen is kept, and closes a search over one. */
@Composable
private fun CitySearch(
    step: SetupStep,
    model: AppModel,
) = Question(
    step,
    model,
    stringResource(CardKind.WHERE.title),
    line = null,
    picture = { CardPicture(SoftOutline.FOUR, CardKind.WHERE) },
    enabled = false,
) {
    WhereChoices(model) {
        if (model.setup.current == step) {
            model.locations.chooseDefaultPlace(it)
            if (step.over != null) model.setup.stepBack(step)?.invoke()
        }
    }
}

/**
 * The page of [step]: its bar and Back, its [button] at the foot, on once [enabled], and Skip if [skippable]. [instead]
 * is over the button, and leaves out what follows.
 */
@Composable
private fun Question(
    step: SetupStep,
    model: AppModel,
    title: String,
    line: String?,
    picture: (@Composable () -> Unit)?,
    button: StringResource? = Res.string.setup_continue,
    enabled: Boolean = true,
    skippable: Boolean = false,
    centered: Boolean = false,
    instead: StringResource? = null,
    onContinue: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val pastDoubleTap = rememberPastDoubleTap()
    val next = { model.setup.nextStep(step) }
    StepPage(
        title,
        line,
        model.setup.stepBack(step)?.let(pastDoubleTap),
        bottom =
            button?.let { onward ->
                {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        instead?.let { QuietButton(stringResource(it), pastDoubleTap { model.setup.endSetup(step) }) }
                        val onClick =
                            pastDoubleTap {
                                onContinue()
                                next()
                            }
                        MainButton(stringResource(onward), onClick, enabled = enabled)
                    }
                }
            },
        picture = picture,
        progress = model.setup.progress(step),
        onSkip = if (skippable) pastDoubleTap(next) else null,
        centered = centered,
        content = content,
    )
}
