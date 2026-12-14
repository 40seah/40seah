package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.rememberHalachic
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.source_label
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A ruling the app follows where the poskim differ, with where it comes from, listed under Help, Sources, in this
 * order. Its text is `source_<name>` with `_ruling` and `_citation`; [rule] is the Custom rule that changes it.
 */
enum class Source(
    val rule: String,
) {
    WHOLE_DAYS("vestos.onah-beinonis-length"),
    DAY_29("vestos.or-zarua-before-beinonis"),
    BEINONIS_BEDIKAH("vestos.beinonis-bedikah-days"),
    BEIN_HASHMASHOS("vestos.bein-hashmashos-onset"),
    MIKVAH_NIGHT_ONAH("separation.vest-onah-on-mikvah-night"),
    DURING_THE_ONAH("vestos.during-the-onah"),
    MISSING_30TH("vestos.yom-hachodesh-missing-day"),
    ;

    private val key get() = "source_${name.lowercase()}"
    val title: StringResource get() = textNamed(key)
    val ruling: StringResource get() = textNamed("${key}_ruling")
    val citation: StringResource get() = textNamed("${key}_citation")

    companion object {
        /** The source of the Custom rule [key], if it has one. */
        fun ofRule(key: String): Source? = entries.firstOrNull { it.rule == key }
    }
}

/** Help, Sources: one row per source, each opening its own card. */
@Composable
fun SourcesList(model: AppModel) {
    Section(null) { Source.entries.forEach { SourceRow(model, it, stringResource(it.title)) } }
}

/** One source's card: the ruling as the app keeps it, where it comes from, then the value its rule has now. */
@Composable
fun SourceCard(
    model: AppModel,
    source: Source,
) {
    Note(stringResource(source.ruling))
    Note(stringResource(source.citation))
    Section(null) { RuleRow(model, model.rememberHalachic(), SettingsCodec.rule(source.rule)) }
}

/** A row that opens [source]'s card, titled [title]. */
@Composable
private fun SourceRow(
    model: AppModel,
    source: Source,
    title: String,
) = ListRow(title, onClick = { model.open(Card(CardKind.SOURCE, source = source)) })

/** On a rule's card, a row to the source of that rule, if it has one. */
@Composable
fun RuleSourceRow(
    model: AppModel,
    key: String,
) {
    val source = Source.ofRule(key) ?: return
    Section(null) { SourceRow(model, source, stringResource(Res.string.source_label)) }
}
