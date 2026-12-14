package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.source_label
import app.fortyseah.ui.res.source_missing_30th
import app.fortyseah.ui.res.source_missing_30th_citation
import app.fortyseah.ui.res.source_missing_30th_ruling
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A ruling the app follows where the poskim differ, with where it comes from, listed under Help, Sources, in this
 * order. [rule] is the Custom rule that can change it, whose card links back here.
 */
enum class Source(
    val title: StringResource,
    val ruling: StringResource,
    val citation: StringResource,
    val rule: String? = null,
) {
    MISSING_30TH(
        Res.string.source_missing_30th,
        Res.string.source_missing_30th_ruling,
        Res.string.source_missing_30th_citation,
        rule = "vestos.yom-hachodesh-missing-day",
    ),
    ;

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

/** One source's card: the ruling as the app keeps it, then where it comes from. */
@Composable
fun SourceCard(source: Source) {
    Note(stringResource(source.ruling))
    Note(stringResource(source.citation))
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
