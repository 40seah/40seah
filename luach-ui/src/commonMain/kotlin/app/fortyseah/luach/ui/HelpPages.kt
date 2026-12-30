package app.fortyseah.luach.ui

import androidx.compose.runtime.Composable
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.TitledNote
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.help_alerts
import app.fortyseah.luach.ui.res.help_alerts_change
import app.fortyseah.luach.ui.res.help_alerts_change_title
import app.fortyseah.luach.ui.res.help_alerts_missing
import app.fortyseah.luach.ui.res.help_alerts_missing_title
import app.fortyseah.luach.ui.res.help_alerts_omer
import app.fortyseah.luach.ui.res.help_alerts_omer_title
import app.fortyseah.luach.ui.res.help_alerts_rest
import app.fortyseah.luach.ui.res.help_alerts_rest_title
import app.fortyseah.luach.ui.res.help_chanukah
import app.fortyseah.luach.ui.res.help_chanukah_app
import app.fortyseah.luach.ui.res.help_chanukah_app_title
import app.fortyseah.luach.ui.res.help_chanukah_shabbos
import app.fortyseah.luach.ui.res.help_chanukah_shabbos_title
import app.fortyseah.luach.ui.res.help_chanukah_shitos
import app.fortyseah.luach.ui.res.help_chanukah_shitos_title
import app.fortyseah.luach.ui.res.help_chanukah_sources
import app.fortyseah.luach.ui.res.help_chanukah_tzeis
import app.fortyseah.luach.ui.res.help_chanukah_tzeis_title
import app.fortyseah.luach.ui.res.help_compass
import app.fortyseah.luach.ui.res.help_compass_app
import app.fortyseah.luach.ui.res.help_compass_app_title
import app.fortyseah.luach.ui.res.help_compass_phone
import app.fortyseah.luach.ui.res.help_compass_phone_title
import app.fortyseah.luach.ui.res.help_compass_shitos
import app.fortyseah.luach.ui.res.help_compass_shitos_title
import app.fortyseah.luach.ui.res.help_compass_sources
import app.fortyseah.luach.ui.res.help_height
import app.fortyseah.luach.ui.res.help_height_app
import app.fortyseah.luach.ui.res.help_height_app_title
import app.fortyseah.luach.ui.res.help_height_luach
import app.fortyseah.luach.ui.res.help_height_luach_title
import app.fortyseah.luach.ui.res.help_height_moves
import app.fortyseah.luach.ui.res.help_height_moves_title
import app.fortyseah.luach.ui.res.help_height_shitos
import app.fortyseah.luach.ui.res.help_height_shitos_title
import app.fortyseah.luach.ui.res.help_height_sources
import app.fortyseah.luach.ui.res.help_rounding
import app.fortyseah.luach.ui.res.help_rounding_last_minute
import app.fortyseah.luach.ui.res.help_rounding_last_minute_title
import app.fortyseah.luach.ui.res.help_rounding_passed
import app.fortyseah.luach.ui.res.help_rounding_passed_title
import app.fortyseah.luach.ui.res.help_rounding_sides
import app.fortyseah.luach.ui.res.help_rounding_sides_title
import app.fortyseah.luach.ui.res.help_rounding_sources
import app.fortyseah.luach.ui.res.help_rounding_why
import app.fortyseah.luach.ui.res.help_rounding_why_title
import app.fortyseah.luach.ui.res.help_sources
import app.fortyseah.luach.ui.res.help_travel
import app.fortyseah.luach.ui.res.help_travel_title
import app.fortyseah.luach.ui.res.help_widgets
import app.fortyseah.luach.ui.res.help_widgets_add
import app.fortyseah.luach.ui.res.help_widgets_add_title
import app.fortyseah.luach.ui.res.help_widgets_show
import app.fortyseah.luach.ui.res.help_widgets_show_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** A subject of Help: its questions, each with its answer, any sources last. */
enum class HelpTopic(
    internal val title: StringResource,
    internal vararg val answers: Pair<StringResource, StringResource>,
) {
    ROUNDING(
        Res.string.help_rounding,
        Res.string.help_rounding_why_title to Res.string.help_rounding_why,
        Res.string.help_rounding_sides_title to Res.string.help_rounding_sides,
        Res.string.help_rounding_passed_title to Res.string.help_rounding_passed,
        Res.string.help_rounding_last_minute_title to Res.string.help_rounding_last_minute,
        Res.string.help_sources to Res.string.help_rounding_sources,
    ),
    HEIGHT(
        Res.string.help_height,
        Res.string.help_height_app_title to Res.string.help_height_app,
        Res.string.help_height_moves_title to Res.string.help_height_moves,
        Res.string.help_height_shitos_title to Res.string.help_height_shitos,
        Res.string.help_height_luach_title to Res.string.help_height_luach,
        Res.string.help_sources to Res.string.help_height_sources,
    ),
    ALERTS(
        Res.string.help_alerts,
        Res.string.help_alerts_rest_title to Res.string.help_alerts_rest,
        Res.string.help_alerts_omer_title to Res.string.help_alerts_omer,
        Res.string.help_alerts_change_title to Res.string.help_alerts_change,
        Res.string.help_travel_title to Res.string.help_travel,
        Res.string.help_alerts_missing_title to Res.string.help_alerts_missing,
    ),
    WIDGETS(
        Res.string.help_widgets,
        Res.string.help_widgets_add_title to Res.string.help_widgets_add,
        Res.string.help_widgets_show_title to Res.string.help_widgets_show,
        Res.string.help_travel_title to Res.string.help_travel,
    ),
    CHANUKAH(
        Res.string.help_chanukah,
        Res.string.help_chanukah_app_title to Res.string.help_chanukah_app,
        Res.string.help_chanukah_shitos_title to Res.string.help_chanukah_shitos,
        Res.string.help_chanukah_tzeis_title to Res.string.help_chanukah_tzeis,
        Res.string.help_chanukah_shabbos_title to Res.string.help_chanukah_shabbos,
        Res.string.help_sources to Res.string.help_chanukah_sources,
    ),
    COMPASS(
        Res.string.help_compass,
        Res.string.help_compass_app_title to Res.string.help_compass_app,
        Res.string.help_compass_shitos_title to Res.string.help_compass_shitos,
        Res.string.help_compass_phone_title to Res.string.help_compass_phone,
        Res.string.help_sources to Res.string.help_compass_sources,
    ),
}

/** Settings, Help: a row for each subject. */
@Composable
internal fun HelpList(model: LuachModel) = Section(null) { HelpTopic.entries.forEach { HelpLine(model, it) } }

/** A row alone in its card to the help on [topic], under the setting it explains. */
@Composable
internal fun HelpRow(
    model: LuachModel,
    topic: HelpTopic,
) = Section(null) { HelpLine(model, topic) }

@Composable
private fun HelpLine(
    model: LuachModel,
    topic: HelpTopic,
) = ListRow(stringResource(topic.title), onClick = { model.pages.push(LuachPage.Help(topic)) })

/** The page of [topic]. */
@Composable
internal fun HelpPage(topic: HelpTopic) =
    topic.answers.forEach { (question, answer) ->
        TitledNote(stringResource(question), stringResource(answer), isHeading = true)
    }
