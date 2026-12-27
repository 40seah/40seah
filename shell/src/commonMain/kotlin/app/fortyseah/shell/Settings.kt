package app.fortyseah.shell

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import app.fortyseah.design.parts.Choices
import app.fortyseah.design.parts.FoundRows
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.PageTitle
import app.fortyseah.design.parts.SearchField
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.design.phone.PhoneLanguage
import app.fortyseah.design.res.tab_settings
import app.fortyseah.design.text.APP_LANGUAGES
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.shell.res.Res
import app.fortyseah.shell.res.lang_en
import app.fortyseah.shell.res.lang_he
import app.fortyseah.shell.res.lang_yi
import app.fortyseah.shell.res.language_system
import app.fortyseah.shell.res.settings_search
import app.fortyseah.shell.res.settings_search_none
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.design.res.Res as DesignRes

/** A kind of setting card, as Settings lists it: its [title] and the [icon] on its row, or the card it is [under]. */
interface SettingKind {
    val title: StringResource?
    val icon: LineIcon?
    val under: SettingKind?
}

/** What a tap on a setting opens: a card of a [kind], with whatever else an app needs to name what it shows. */
interface SettingTarget {
    val kind: SettingKind
}

/**
 * A setting the search can find by its [title], or by [words] that say more of it. A tap opens [card]; [on] is the page
 * that has its row, null for a row of Settings.
 */
class SearchableSetting<C : SettingTarget>(
    val title: StringResource,
    val card: C,
    val on: SettingKind? = card.kind.under,
    val words: List<StringResource> = emptyList(),
) {
    /** Its row's, or that of the row of Settings that leads to it. */
    val icon get() = generateSequence(on ?: card.kind) { it.under }.last().icon
}

/** What [query] finds among [all], each with its title on screen; null when there is nothing to look for. */
@Composable
fun <C : SettingTarget> settingsFound(
    query: String,
    all: List<SearchableSetting<C>>,
): List<Pair<String, SearchableSetting<C>>>? {
    val titled = all.map { stringResource(it.title) to it }
    val words =
        titled.associate { (_, setting) ->
            setting to setting.words.map { stringResource(it) }.joinToString(" ")
        }
    return find(query, titled, { it.first }, { words.getValue(it.second) })
}

/** The settings [found], each under its title with the page it is on, in place of Settings' own rows. */
@Composable
fun <C : SettingTarget> FoundSettings(
    found: List<Pair<String, SearchableSetting<C>>>,
    onOpen: (C) -> Unit,
) {
    val focus = LocalFocusManager.current
    FoundRows(found, stringResource(Res.string.settings_search_none)) { (title, setting) ->
        ListRow(
            title,
            icon = setting.icon,
            value = setting.on?.title?.let { stringResource(it) },
            onClick = {
                focus.clearFocus()
                onOpen(setting.card)
            },
        )
    }
}

/**
 * The Settings tab: its title, a box to search in, and what [found] gives for what was typed, or else the app's own
 * [sections] of rows. A tap on a setting found opens its card ([onOpen]).
 */
@Composable
fun <C : SettingTarget> SettingsPage(
    found: @Composable (query: String) -> List<Pair<String, SearchableSetting<C>>>?,
    onOpen: (C) -> Unit,
    modifier: Modifier = Modifier,
    sections: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.scrollingPage()) {
        PageTitle(stringResource(DesignRes.string.tab_settings))
        var query by rememberSaveable { mutableStateOf("") }
        SearchField(query, stringResource(Res.string.settings_search)) { query = it }
        val settings = found(query)
        if (settings != null) FoundSettings(settings, onOpen) else sections()
    }
}

/** The app's languages, each named in itself; null is the phone's own. */
private val LANGUAGES =
    listOf(null to Res.string.language_system) +
        APP_LANGUAGES.zip(listOf(Res.string.lang_en, Res.string.lang_he, Res.string.lang_yi))

@Composable
fun languageName(tag: String?): String =
    stringResource(LANGUAGES.firstOrNull { it.first == tag }?.second ?: Res.string.language_system)

/** The language card: the phone's language, or English, Hebrew or Yiddish, each named in itself. */
@Composable
fun LanguageChoices(platform: PhoneLanguage) {
    Choices(LANGUAGES.map { it.first }, platform.language, { languageName(it) }, onPick = platform::chooseLanguage)
}
