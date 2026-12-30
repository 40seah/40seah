package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.fortyseah.calendar.ui.res.calendar_other_dates
import app.fortyseah.data.OFFERED_SHITOS
import app.fortyseah.design.text.title
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.shell.SearchableSetting
import app.fortyseah.shell.settingsFound
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.model.ownCard
import app.fortyseah.ui.model.setByRav
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.import_title
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.MinhagGroup
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.text.title
import app.fortyseah.calendar.ui.res.Res as CalendarRes

/** Every setting this phone has, read from the lists its pages are drawn from. */
internal fun AppModel.searchableSettings(): List<SearchableSetting<Card>> {
    val rules = settings.halachic()
    return CardKind.entries.filter { (it.icon != null || it.under != null) && offers(it) }.map(::cardSetting) +
        MinhagGroup.entries.flatMap { group ->
            PresetId.under(group).map { SearchableSetting(presetTitle(it), Card.Minhagim(group), CardKind.MINHAG) }
        } +
        PARTS.filter { (_, on) -> offers(on) }.map { (title, on) -> SearchableSetting(title, on, on) } +
        ReminderKind.entries.filter(::offers).map {
            SearchableSetting(it.title, it.card, it.card, listOf(it.leadTitle))
        } +
        CalendarTime.entries.map { SearchableSetting(it.title, Card.Zman(it.key)) } +
        OFFERED_SHITOS.map { (zman, shitos) ->
            val card = if (shitos.size > 1) Card.Zman(ZmanimTable.key(zman)) else CardKind.ZMANIM
            SearchableSetting(zman.title, card, CardKind.ZMANIM)
        } +
        SettingsCodec.rules.map { rule ->
            val byRav = rule.setByRav(rules)
            SearchableSetting(
                ruleTitle(rule.key),
                rule.ownCard(rules) ?: if (byRav) CardKind.RAV else Card.SearchedRule(rule.key),
                if (byRav) CardKind.RAV else CardKind.CUSTOM,
                listOf(shortRuleTitle(rule.key), groupTitle(rule.group)),
            )
        }
}

/** The row to [kind]'s card, found by `search_<kind>` too where there is one. */
private fun AppModel.cardSetting(kind: CardKind): SearchableSetting<Card> {
    val title = locations.location?.rowTitle.takeIf { kind == CardKind.WHERE } ?: kind.title
    val minhagim = MinhagGroup.entries.map { it.title } + presetTitle(PresetId.CUSTOM)
    val more = listOfNotNull(textNamedOrNull("search_${kind.name.lowercase()}"))
    return SearchableSetting(title, kind, words = if (kind == CardKind.MINHAG) more + minhagim else more)
}

/** What [query] finds among this phone's settings, which are listed only once there is something to look for. */
@Composable
internal fun AppModel.settingsFound(query: String): List<Pair<String, SearchableSetting<Card>>>? =
    if (query.isBlank()) null else settingsFound(query, remember(revision, locations.location) { searchableSettings() })

/** Parts of a card that one may look for by their own name, each with its card; other parts are found by the card's. */
private val PARTS =
    listOf(
        CalendarRes.string.calendar_other_dates to CardKind.CALENDAR,
        Res.string.import_title to CardKind.EXPORT,
    )
