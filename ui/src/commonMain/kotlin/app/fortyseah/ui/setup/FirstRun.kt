package app.fortyseah.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.Platform
import app.fortyseah.ui.SetupStep
import app.fortyseah.ui.parts.AppMark
import app.fortyseah.ui.parts.CardPage
import app.fortyseah.ui.parts.MainButton
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.parts.TestingNotice
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.app_name
import app.fortyseah.ui.res.notif_about
import app.fortyseah.ui.res.notif_locked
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
import app.fortyseah.ui.settings.ReminderPermissions
import app.fortyseah.ui.settings.WhereChoices
import app.fortyseah.ui.settings.cardTitle
import app.fortyseah.ui.settings.rememberNotificationsAllowed
import app.fortyseah.ui.theme.LocalPalette
import app.fortyseah.ui.theme.Space
import app.fortyseah.ui.theme.color
import org.jetbrains.compose.resources.stringResource

/**
 * The questions of the first run: Welcome, the language where the phone offers a choice, where she is, then what the
 * phone must allow for reminders. Each after Welcome is the same card as in Settings, where the rest is set later; one
 * new since an update is asked on the same page.
 */
@Composable
fun FirstRun(
    step: SetupStep,
    model: AppModel,
    platform: Platform,
) {
    val back = model.stepBack
    val next = model::nextStep
    val proceed = stringResource(Res.string.setup_continue)
    when (step) {
        SetupStep.WELCOME -> {
            Welcome(onStart = next)
        }

        SetupStep.LANGUAGE -> {
            // No Skip: one tap on Continue accepts the phone's language.
            CardPage(cardTitle(Card(CardKind.LANGUAGE)), back, bottom = { MainButton(proceed, next) }) {
                LanguageChoices(platform)
            }
        }

        SetupStep.WHERE -> {
            CardPage(
                cardTitle(Card(CardKind.WHERE)),
                back,
                bottom = { MainButton(proceed, next, enabled = model.place() != null) },
            ) {
                // The city found or picked so far: Continue takes it.
                if (model.location != null) Section(null) { LocationRow(model) }
                WhereChoices(model, platform, onPick = model::chooseDefaultPlace)
            }
        }

        SetupStep.REMINDERS -> {
            val allowed = model.rememberNotificationsAllowed(platform)
            val finish = stringResource(if (allowed) Res.string.setup_done else Res.string.setup_later)
            CardPage(stringResource(Res.string.section_reminders), back, bottom = { MainButton(finish, next) }) {
                Note(stringResource(Res.string.notif_about))
                Note(stringResource(Res.string.notif_locked))
                ReminderPermissions(model, platform)
                Note(stringResource(Res.string.setup_later_in_settings))
            }
        }
    }
}

/** The first screen: the app's mark and name, what it is for, that it is private, and the testing notice. */
@Composable
private fun Welcome(onStart: () -> Unit) {
    val p = LocalPalette.current
    val type = MaterialTheme.typography
    CardPage(null, null, bottom = { MainButton(stringResource(Res.string.welcome_start), onStart) }) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.Small),
        ) {
            AppMark(Modifier.padding(bottom = Space.Small))
            Text(
                stringResource(Res.string.app_name),
                style = type.headlineMedium,
                color = color(p.text),
                modifier = Modifier.semantics { heading() },
            )
            listOf(Res.string.welcome_line, Res.string.welcome_private).forEach {
                Text(
                    stringResource(it),
                    style = type.bodyLarge,
                    color = color(p.textMuted),
                    textAlign = TextAlign.Center,
                )
            }
            TestingNotice(Modifier.padding(top = Space.Section))
        }
    }
}
