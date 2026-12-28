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
import app.fortyseah.design.model.Progress
import app.fortyseah.design.parts.Choices
import app.fortyseah.design.parts.FoundRows
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.PageTitle
import app.fortyseah.design.parts.PictureIcon
import app.fortyseah.design.parts.QuestionPage
import app.fortyseah.design.parts.SearchField
import app.fortyseah.design.parts.SoftOutline
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.design.phone.PhoneLanguage
import app.fortyseah.design.res.setup_later_in_settings
import app.fortyseah.design.text.APP_LANGUAGES
import app.fortyseah.design.text.ENGLISH
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.shell.res.Res
import app.fortyseah.shell.res.lang_en
import app.fortyseah.shell.res.lang_he
import app.fortyseah.shell.res.lang_yi
import app.fortyseah.shell.res.language_system
import app.fortyseah.shell.res.settings_language
import app.fortyseah.shell.res.settings_search
import app.fortyseah.shell.res.settings_search_none
import app.fortyseah.shell.res.tab_settings
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.design.res.Res as DesignRes

/** The card a tap on a setting opens: its [title], and the [icon] on its row of Settings or the card it is [under]. */
interface SettingTarget {
    val title: StringResource
    val icon: LineIcon? get() = null
    val under: SettingTarget? get() = null
}

/**
 * A setting the search can find by its [title], or by [words] that say more of it. A tap opens [card]; [on] is the page
 * that has its row, null for a row of Settings.
 */
class SearchableSetting<out C : SettingTarget>(
    val title: StringResource,
    val card: C,
    val on: SettingTarget? = card.under,
    val words: List<StringResource> = emptyList(),
) {
    /** Its row's, or that of the row of Settings that leads to it. */
    val icon get() = generateSequence(on ?: card) { it.under }.last().icon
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
private fun <C : SettingTarget> FoundSettings(
    found: List<Pair<String, SearchableSetting<C>>>,
    onOpen: (C) -> Unit,
) {
    val focus = LocalFocusManager.current
    FoundRows(found, stringResource(Res.string.settings_search_none)) { (title, setting) ->
        ListRow(
            title,
            icon = setting.icon,
            value = setting.on?.let { stringResource(it.title) },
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
        PageTitle(stringResource(Res.string.tab_settings))
        var query by rememberSaveable { mutableStateOf("") }
        SearchField(query, stringResource(Res.string.settings_search)) { query = it }
        val settings = found(query)
        if (settings != null) FoundSettings(settings, onOpen) else sections()
    }
}

/** Each of the app's languages, named in itself. */
private val LANGUAGE_NAMES =
    mapOf(ENGLISH to Res.string.lang_en, "he" to Res.string.lang_he, "yi" to Res.string.lang_yi)

/** The name of the language [tag], or of the phone's own when it is null. */
@Composable
fun languageName(tag: String?): String = stringResource(LANGUAGE_NAMES[tag] ?: Res.string.language_system)

/** The language card: the phone's language, or English, Hebrew or Yiddish, each named in itself. */
@Composable
fun LanguageChoices(platform: PhoneLanguage) {
    Choices(listOf(null) + APP_LANGUAGES, platform.language, { languageName(it) }, onPick = platform::chooseLanguage)
}

/** The first run's question of the language. It has no Skip: one tap on Continue accepts the phone's own. */
@Composable
fun LanguageQuestion(
    platform: PhoneLanguage,
    progress: Progress?,
    onBack: (() -> Unit)?,
    onNext: () -> Unit,
) = QuestionPage(
    stringResource(Res.string.settings_language),
    stringResource(DesignRes.string.setup_later_in_settings),
    picture = { PictureIcon(SoftOutline.NINE, LineIcon.GLOBE) },
    progress,
    onBack,
    onNext,
) { LanguageChoices(platform) }
