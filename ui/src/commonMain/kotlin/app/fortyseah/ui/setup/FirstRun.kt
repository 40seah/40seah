package app.fortyseah.ui.setup

import androidx.compose.foundation.layout.ColumnScope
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
import app.fortyseah.ui.parts.Section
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
import app.fortyseah.ui.settings.LocationRow
import app.fortyseah.ui.settings.MinhagChoices
import app.fortyseah.ui.settings.ReminderPermissions
import app.fortyseah.ui.settings.WhereChoices
import app.fortyseah.ui.settings.cardTitle
import app.fortyseah.ui.settings.rememberNotificationsAllowed
import app.fortyseah.ui.theme.LineIcon
import app.fortyseah.ui.theme.Space
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

/**
 * One question of the first run at [now], or one new since an update. Each after Welcome is drawn from the same card as
 * in Settings, where everything else is set later.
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
            Question(
                step,
                model,
                stringResource(Res.string.app_name),
                stringResource(Res.string.welcome_line),
                picture = { SoftShape(SoftOutline.TWELVE) { AppMark() } },
                button = Res.string.welcome_start,
                centered = true,
            ) {
                Note(stringResource(Res.string.welcome_private), Modifier.fillMaxWidth(), TextAlign.Center)
                TestingNotice(Modifier.padding(top = Space.Large))
            }
        }

        SetupStep.LANGUAGE -> {
            // No Skip: one tap on Continue accepts the phone's language.
            Question(
                step,
                model,
                cardTitle(Card(CardKind.LANGUAGE)),
                stringResource(Res.string.setup_later_in_settings),
                picture = { PictureIcon(SoftOutline.NINE, LineIcon.GLOBE) },
            ) { LanguageChoices(platform) }
        }

        SetupStep.MINHAG -> {
            // Skip and Continue both keep what is marked, Chassidish until she picks another.
            Question(
                step,
                model,
                cardTitle(Card(CardKind.MINHAG)),
                stringResource(Res.string.setup_later_in_settings),
                picture = { PictureIcon(SoftOutline.TWELVE, LineIcon.BOOK) },
                skippable = true,
            ) { MinhagChoices(model) }
        }

        SetupStep.WHERE -> {
            // Another city, picked or found by the phone, ends the choosing.
            var choosing by rememberSaveable(model.place()) { mutableStateOf(model.place() == null) }
            val today =
                remember(model.revision, model.location, now) { model.today(now)?.let { model.day(it.date, now) } }
            // Two pages, so the answer starts at its top however far down the search was scrolled.
            if (choosing || today == null) {
                Question(
                    step,
                    model,
                    cardTitle(Card(CardKind.WHERE)),
                    line = null,
                    picture = { PictureIcon(SoftOutline.FOUR, LineIcon.PIN) },
                    enabled = false,
                ) {
                    // Back to the city kept, if she changes her mind.
                    if (today != null) Section(null) { LocationRow(model) { choosing = false } }
                    WhereChoices(model, platform) {
                        model.chooseDefaultPlace(it)
                        choosing = false
                    }
                }
            } else {
                val place = placeLabel(today.place)
                Question(
                    step,
                    model,
                    stringResource(Res.string.moved_title, place),
                    stringResource(Res.string.moved_plain, place),
                    picture = { PictureIcon(SoftOutline.FOUR, LineIcon.SUNSET) },
                ) {
                    DayTimes(today)
                    LinkLine(stringResource(Res.string.change_location), { choosing = true })
                }
            }
        }

        SetupStep.REMINDERS -> {
            val allowed = model.rememberNotificationsAllowed(platform)
            Question(
                step,
                model,
                stringResource(Res.string.section_reminders),
                stringResource(Res.string.notif_about),
                picture = { LockedReminder() },
                button = if (allowed) Res.string.setup_done else Res.string.setup_later,
            ) {
                ReminderPermissions(model, platform)
                Note(stringResource(Res.string.setup_later_in_settings))
            }
        }
    }
}

/** The page of [step]: its bar and Back, its [button] at the foot, which goes on once [enabled], and Skip if [skippable]. */
@Composable
private fun Question(
    step: SetupStep,
    model: AppModel,
    title: String,
    line: String?,
    picture: @Composable () -> Unit,
    button: StringResource = Res.string.setup_continue,
    enabled: Boolean = true,
    skippable: Boolean = false,
    centered: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val next = rememberPastDoubleTap()({ model.nextStep(step) })
    StepPage(
        title,
        line,
        model.stepBack(step),
        bottom = { MainButton(stringResource(button), next, enabled = enabled) },
        picture = picture,
        progress = model.progress(step),
        onSkip = next.takeIf { skippable },
        centered = centered,
        content = content,
    )
}
