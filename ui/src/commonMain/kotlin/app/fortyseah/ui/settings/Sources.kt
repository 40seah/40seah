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
import app.fortyseah.ui.res.source_bein_hashmashos
import app.fortyseah.ui.res.source_bein_hashmashos_citation
import app.fortyseah.ui.res.source_bein_hashmashos_ruling
import app.fortyseah.ui.res.source_beinonis_bedikah
import app.fortyseah.ui.res.source_beinonis_bedikah_citation
import app.fortyseah.ui.res.source_beinonis_bedikah_ruling
import app.fortyseah.ui.res.source_day_29
import app.fortyseah.ui.res.source_day_29_citation
import app.fortyseah.ui.res.source_day_29_ruling
import app.fortyseah.ui.res.source_during_the_onah
import app.fortyseah.ui.res.source_during_the_onah_citation
import app.fortyseah.ui.res.source_during_the_onah_ruling
import app.fortyseah.ui.res.source_label
import app.fortyseah.ui.res.source_mikvah_night_onah
import app.fortyseah.ui.res.source_mikvah_night_onah_citation
import app.fortyseah.ui.res.source_mikvah_night_onah_ruling
import app.fortyseah.ui.res.source_missing_30th
import app.fortyseah.ui.res.source_missing_30th_citation
import app.fortyseah.ui.res.source_missing_30th_ruling
import app.fortyseah.ui.res.source_whole_days
import app.fortyseah.ui.res.source_whole_days_citation
import app.fortyseah.ui.res.source_whole_days_ruling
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
    WHOLE_DAYS(
        Res.string.source_whole_days,
        Res.string.source_whole_days_ruling,
        Res.string.source_whole_days_citation,
        rule = "vestos.onah-beinonis-length",
    ),
    DAY_29(
        Res.string.source_day_29,
        Res.string.source_day_29_ruling,
        Res.string.source_day_29_citation,
        rule = "vestos.day-29",
    ),
    BEINONIS_BEDIKAH(
        Res.string.source_beinonis_bedikah,
        Res.string.source_beinonis_bedikah_ruling,
        Res.string.source_beinonis_bedikah_citation,
        rule = "vestos.beinonis-bedikah-days",
    ),
    BEIN_HASHMASHOS(
        Res.string.source_bein_hashmashos,
        Res.string.source_bein_hashmashos_ruling,
        Res.string.source_bein_hashmashos_citation,
        rule = "vestos.bein-hashmashos-onset",
    ),
    MIKVAH_NIGHT_ONAH(
        Res.string.source_mikvah_night_onah,
        Res.string.source_mikvah_night_onah_ruling,
        Res.string.source_mikvah_night_onah_citation,
        rule = "separation.vest-onah-on-mikvah-night",
    ),
    DURING_THE_ONAH(
        Res.string.source_during_the_onah,
        Res.string.source_during_the_onah_ruling,
        Res.string.source_during_the_onah_citation,
        rule = "vestos.during-the-onah",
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

/** One source's card: the ruling as the app keeps it, where it comes from, then the value its rule has now. */
@Composable
fun SourceCard(
    model: AppModel,
    source: Source,
) {
    Note(stringResource(source.ruling))
    Note(stringResource(source.citation))
    val rule = source.rule?.let(SettingsCodec::rule) ?: return
    Section(null) { RuleRow(model, model.rememberHalachic(), rule) }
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
