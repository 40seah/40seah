package app.fortyseah.luach.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.fortyseah.calendar.ui.CalendarChoices
import app.fortyseah.calendar.ui.calendarName
import app.fortyseah.calendar.ui.res.tab_calendar
import app.fortyseah.design.parts.CardPage
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.PageTitle
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.design.text.repositoryFile
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.diagnostics.ReportPage
import app.fortyseah.diagnostics.ReportTexts
import app.fortyseah.diagnostics.ReportedApp
import app.fortyseah.diagnostics.reportPrompt
import app.fortyseah.diagnostics.res.report_problem
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.luach_report_ai_end
import app.fortyseah.luach.ui.res.luach_report_mail_end
import app.fortyseah.luach.ui.res.luach_report_prompt_app
import app.fortyseah.luach.ui.res.luach_report_prompt_end
import app.fortyseah.luach.ui.res.settings_place
import app.fortyseah.shell.AboutChoices
import app.fortyseah.shell.Changelogs
import app.fortyseah.shell.LanguageChoices
import app.fortyseah.shell.languageName
import app.fortyseah.shell.res.settings_about
import app.fortyseah.shell.res.settings_language
import app.fortyseah.shell.res.tab_settings
import app.fortyseah.zmanim.ui.place.placeName
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.calendar.ui.res.Res as CalendarRes
import app.fortyseah.diagnostics.res.Res as DiagnosticsRes
import app.fortyseah.shell.res.Res as ShellRes

/** The app's name as the stores have it, never translated: in a problem report. */
internal const val APP_NAME = "Zmanim & Jewish Calendar"

/** The app's changelogs: the build puts them among its files (luach-ui/build.gradle.kts). */
internal val changelogs =
    Changelogs({ Res.readBytes("files/$it").decodeToString() }, { repositoryFile("zmanimApp/$it") })

/** The Settings tab: a row for each setting, with what it is set to. */
@Composable
internal fun SettingsTab(
    model: LuachModel,
    modifier: Modifier,
) = Column(modifier.scrollingPage()) {
    @Composable
    fun Opens(
        card: LuachPage.Card,
        title: StringResource,
        icon: LineIcon,
        value: String?,
    ) = ListRow(stringResource(title), icon = icon, value = value, onClick = { model.pages.push(card) })

    val hebrew = remember(model.revision) { model.calendarView().hebrew }
    PageTitle(stringResource(ShellRes.string.tab_settings))
    Section(null) {
        val place = model.locations.place?.let { placeName(it) }
        Opens(LuachPage.Card.PLACE, Res.string.settings_place, LineIcon.PIN, place)
        Opens(LuachPage.Card.CALENDAR, CalendarRes.string.tab_calendar, LineIcon.CALENDAR, calendarName(hebrew))
        if (model.phone.canChooseLanguage) {
            val language = languageName(model.phone.language)
            Opens(LuachPage.Card.LANGUAGE, ShellRes.string.settings_language, LineIcon.GLOBE, language)
        }
    }
    Section(null) {
        Opens(LuachPage.Card.ABOUT, ShellRes.string.settings_about, LineIcon.INFO, model.phone.appVersion)
    }
}

/** The page of [card], over the tabs. */
@Composable
internal fun CardOf(
    card: LuachPage.Card,
    model: LuachModel,
) {
    val back = { model.pages.closeOnTop(card) }

    @Composable
    fun Page(
        title: StringResource,
        content: @Composable () -> Unit,
    ) = CardPage(stringResource(title), back) { content() }
    when (card) {
        LuachPage.Card.PLACE -> {
            PlacePage(model, back)
        }

        LuachPage.Card.CALENDAR -> {
            Page(CalendarRes.string.tab_calendar) {
                CalendarChoices(remember(model.revision) { model.calendarView() }, model::changeCalendarView)
            }
        }

        LuachPage.Card.LANGUAGE -> {
            Page(ShellRes.string.settings_language) { LanguageChoices(model.phone) }
        }

        LuachPage.Card.ABOUT -> {
            Page(ShellRes.string.settings_about) {
                AboutChoices(
                    model.phone,
                    changelogs,
                    report = {
                        ListRow(
                            stringResource(DiagnosticsRes.string.report_problem),
                            onClick = { model.pages.push(LuachPage.Card.REPORT) },
                        )
                    },
                )
            }
        }

        LuachPage.Card.REPORT -> {
            Page(DiagnosticsRes.string.report_problem) {
                val app = ReportedApp(APP_NAME, model.phone.appVersion)
                ReportPage(
                    app,
                    ReportTexts(
                        stringResource(Res.string.luach_report_mail_end),
                        stringResource(Res.string.luach_report_ai_end),
                        reportPrompt(
                            app,
                            stringResource(Res.string.luach_report_prompt_app),
                            tag = "zmanim-v0.1.1",
                            stringResource(Res.string.luach_report_prompt_end),
                        ),
                    ),
                )
            }
        }
    }
}
