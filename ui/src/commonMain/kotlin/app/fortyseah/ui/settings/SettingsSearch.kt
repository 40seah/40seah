package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.time.CalendarTime
import app.fortyseah.engine.time.LuachZman
import app.fortyseah.engine.time.ZmanimTable
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.model.find
import app.fortyseah.ui.model.setByRav
import app.fortyseah.ui.model.title
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.RowsCard
import app.fortyseah.ui.parts.sayChanges
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.calendar_other_dates
import app.fortyseah.ui.res.import_title
import app.fortyseah.ui.res.settings_search_none
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A setting the search can find by its [title], or by [words] that say more of it. A tap opens [card]; [on] is the page
 * that has its row, null for a row of Settings.
 */
internal class SearchableSetting(
    val title: StringResource,
    val card: Card,
    val on: CardKind? = card.kind.under,
    val words: List<StringResource> = emptyList(),
) {
    /** Its row's, or that of the row of Settings that leads to it. */
    val icon get() = generateSequence(on ?: card.kind) { it.under }.last().icon
}

/** Every setting this phone has, read from the lists its pages are drawn from. */
internal fun AppModel.searchableSettings(): List<SearchableSetting> {
    val rules = halachic()
    return CardKind.entries.filter { (it.icon != null || it.under != null) && offers(it) }.mapNotNull(::cardSetting) +
        PARTS.filter { (_, on) -> offers(on) }.map { (title, on) -> SearchableSetting(title, Card(on), on) } +
        ReminderKind.entries.filter(::offers).map {
            SearchableSetting(it.title, Card(it.card), it.card, listOf(it.leadTitle))
        } +
        CalendarTime.entries.map { SearchableSetting(it.title, Card(CardKind.ZMAN, it.key)) } +
        LuachZman.entries.map { zman ->
            // One calculation is a switch on the page itself.
            val card = if (zman.shitos.size > 1) Card(CardKind.ZMAN, ZmanimTable.key(zman)) else Card(CardKind.ZMANIM)
            SearchableSetting(zman.title, card, CardKind.ZMANIM)
        } +
        SettingsCodec.rules.map { rule ->
            val byRav = rule.setByRav(rules)
            val card =
                when {
                    byRav -> Card(CardKind.RAV)
                    rules.isEditable -> Card(CardKind.RULE, rule.key)
                    else -> Card(CardKind.MINHAG, rule.key)
                }
            SearchableSetting(
                ruleTitle(rule.key),
                card,
                if (byRav) CardKind.RAV else CardKind.CUSTOM,
                listOf(shortRuleTitle(rule.key), groupTitle(rule.group)),
            )
        }
}

/** The row to [kind]'s card, found by `search_<kind>` too where there is one; null for a card that one row cannot name. */
private fun AppModel.cardSetting(kind: CardKind): SearchableSetting? {
    val title = location?.rowTitle.takeIf { kind == CardKind.WHERE } ?: kind.title ?: return null
    val presets = if (kind == CardKind.MINHAG) PresetId.choices(PresetId.entries, halachic().preset) else emptyList()
    val more = listOfNotNull(textNamedOrNull("search_${kind.name.lowercase()}"))
    return SearchableSetting(title, Card(kind), words = more + presets.map(::presetTitle))
}

/** What [query] finds, each with its title on screen; null when there is nothing to look for. */
@Composable
internal fun AppModel.settingsFound(query: String): List<Pair<String, SearchableSetting>>? {
    if (query.isBlank()) return null
    val all = remember(revision, location) { searchableSettings() }.map { stringResource(it.title) to it }
    val words = all.associate { (_, setting) -> setting to setting.words.map { stringResource(it) }.joinToString(" ") }
    return find(query, all, { it.first }, { words.getValue(it.second) })
}

/** The settings [found], each under its title with the page it is on, in place of Settings' own rows. */
@Composable
internal fun FoundSettings(
    found: List<Pair<String, SearchableSetting>>,
    onOpen: (Card) -> Unit,
) {
    val focus = LocalFocusManager.current
    if (found.isEmpty()) return Note(stringResource(Res.string.settings_search_none), Modifier.sayChanges())
    RowsCard {
        found.forEach { (title, setting) ->
            ListRow(
                title,
                icon = setting.icon,
                value = setting.on?.let { cardTitle(Card(it)) },
                onClick = {
                    focus.clearFocus()
                    onOpen(setting.card)
                },
            )
        }
    }
}

/** Parts of a card that one may look for by their own name, each with its card; other parts are found by the card's. */
private val PARTS =
    listOf(
        Res.string.calendar_other_dates to CardKind.CALENDAR,
        Res.string.import_title to CardKind.EXPORT,
    )
