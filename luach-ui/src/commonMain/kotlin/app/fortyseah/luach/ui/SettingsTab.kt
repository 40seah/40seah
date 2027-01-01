package app.fortyseah.luach.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import app.fortyseah.calendar.ui.CalendarChoices
import app.fortyseah.calendar.ui.calendarName
import app.fortyseah.calendar.ui.res.tab_calendar
import app.fortyseah.design.parts.CardPage
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.PageTitle
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.design.text.onOff
import app.fortyseah.design.text.repositoryFile
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.diagnostics.ReportPage
import app.fortyseah.diagnostics.ReportTexts
import app.fortyseah.diagnostics.ReportedApp
import app.fortyseah.diagnostics.reportPrompt
import app.fortyseah.diagnostics.res.report_problem
import app.fortyseah.diagnostics.res.settings_advanced
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.about_learning
import app.fortyseah.luach.ui.res.alerts
import app.fortyseah.luach.ui.res.alerts_on
import app.fortyseah.luach.ui.res.chanukah_candles
import app.fortyseah.luach.ui.res.compass
import app.fortyseah.luach.ui.res.luach_report_ai_end
import app.fortyseah.luach.ui.res.luach_report_mail_end
import app.fortyseah.luach.ui.res.luach_report_prompt_app
import app.fortyseah.luach.ui.res.luach_report_prompt_end
import app.fortyseah.luach.ui.res.netz_and_shkiah
import app.fortyseah.luach.ui.res.settings_home
import app.fortyseah.luach.ui.res.settings_place
import app.fortyseah.luach.ui.today.HomePageChoices
import app.fortyseah.luach.ui.today.TileSwitches
import app.fortyseah.luach.ui.today.tileSizeName
import app.fortyseah.luach.ui.tour.Tour
import app.fortyseah.places.Place
import app.fortyseah.shell.AboutChoices
import app.fortyseah.shell.Changelogs
import app.fortyseah.shell.LanguageChoices
import app.fortyseah.shell.languageName
import app.fortyseah.shell.res.section_help
import app.fortyseah.shell.res.settings_about
import app.fortyseah.shell.res.settings_language
import app.fortyseah.shell.res.settings_tour
import app.fortyseah.shell.res.tab_settings
import app.fortyseah.zmanim.ui.place.placeName
import app.fortyseah.zmanim.ui.res.tab_zmanim
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant
import app.fortyseah.calendar.ui.res.Res as CalendarRes
import app.fortyseah.diagnostics.res.Res as DiagnosticsRes
import app.fortyseah.shell.res.Res as ShellRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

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
        val shitos = remember(model.revision) { model.shitos.preset to model.shitos.changed().size }
        val place = model.locations.place?.let { placeName(it) }
        Opens(
            LuachPage.Card.ZMANIM,
            ZmanimRes.string.tab_zmanim,
            LineIcon.CLOCK,
            presetText(shitos.first, shitos.second),
        )
        val on = remember(model.revision) { model.alerts.alerts.count { it.isOn } }
        val alertsOn = if (on == 0) onOff(false) else stringResource(Res.string.alerts_on, "$on")
        Opens(LuachPage.Card.ALERTS, Res.string.alerts, LineIcon.BELL, alertsOn)
        Opens(LuachPage.Card.PLACE, Res.string.settings_place, LineIcon.PIN, place)
        val size = tileSizeName(remember(model.revision) { model.todays.size })
        Opens(LuachPage.Card.HOME_PAGE, Res.string.settings_home, LineIcon.TODAY, size)
        Opens(LuachPage.Card.CALENDAR, CalendarRes.string.tab_calendar, LineIcon.CALENDAR, calendarName(hebrew))
        if (model.phone.canChooseLanguage) {
            val language = languageName(model.phone.language)
            Opens(LuachPage.Card.LANGUAGE, ShellRes.string.settings_language, LineIcon.GLOBE, language)
        }
    }
    Section(null) {
        if (model.hasTour) Opens(LuachPage.Card.TOUR, ShellRes.string.settings_tour, LineIcon.PLAY, value = null)
        Opens(LuachPage.Card.HELP, ShellRes.string.section_help, LineIcon.QUESTION, value = null)
        Opens(LuachPage.Card.ABOUT, ShellRes.string.settings_about, LineIcon.INFO, model.phone.appVersion)
        Opens(LuachPage.Card.ADVANCED, DiagnosticsRes.string.settings_advanced, LineIcon.SETTINGS, value = null)
    }
}

/** What every page over the tabs is: [page]'s [title], with the way back, over its [content]. */
@Composable
internal fun LuachCard(
    model: LuachModel,
    page: LuachPage,
    title: String,
    content: @Composable () -> Unit,
) = CardPage(title, { model.pages.closeOnTop(page) }) { content() }

/** The page of [card], over the tabs. */
@Composable
internal fun CardOf(
    card: LuachPage.Card,
    model: LuachModel,
    place: Place,
    now: Instant,
) {
    @Composable
    fun Page(
        title: StringResource,
        content: @Composable () -> Unit,
    ) = LuachCard(model, card, stringResource(title), content)
    when (card) {
        LuachPage.Card.ZMANIM -> {
            Page(ZmanimRes.string.tab_zmanim) { ZmanimPage(model, place, place.dateOf(now)) }
        }

        LuachPage.Card.ALERTS -> {
            Page(Res.string.alerts) { AlertsPage(model, place, now) }
        }

        LuachPage.Card.CHANUKAH -> {
            Page(Res.string.chanukah_candles) { ChanukahPage(model, place, place.dateOf(now)) }
        }

        LuachPage.Card.NETZ_AND_SHKIAH -> {
            Page(Res.string.netz_and_shkiah) {
                when (model.rememberCanGoByHeight(place)) {
                    true -> OnDayShown(model, place.dateOf(now)) { NetzAndShkiah(model, place, it, title = null) }

                    // He went to a town with no height since it opened.
                    false -> LaunchedEffect(Unit) { model.pages.closeOnTop(card) }

                    null -> Unit
                }
            }
        }

        LuachPage.Card.TOUR -> {
            Tour(model, onClose = { model.pages.closeOnTop(card) })
        }

        LuachPage.Card.HELP -> {
            Page(ShellRes.string.section_help) { HelpList(model) }
        }

        LuachPage.Card.PLACE -> {
            PlacePage(model) { model.pages.closeOnTop(card) }
        }

        LuachPage.Card.COMPASS -> {
            Page(Res.string.compass) { CompassPage(model, place) }
        }

        LuachPage.Card.HOME_PAGE -> {
            Page(Res.string.settings_home) { HomePageChoices(model) }
        }

        LuachPage.Card.ADVANCED -> {
            Page(DiagnosticsRes.string.settings_advanced) { TileSwitches(model) }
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
                    more = { Note(stringResource(Res.string.about_learning)) },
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
