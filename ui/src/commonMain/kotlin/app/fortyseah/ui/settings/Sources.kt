package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.model.changedByRav
import app.fortyseah.ui.parts.ListRow
import app.fortyseah.ui.parts.LocalExplainer
import app.fortyseah.ui.parts.Note
import app.fortyseah.ui.parts.Section
import app.fortyseah.ui.rememberHalachic
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.allStringResources
import app.fortyseah.ui.res.source_label
import app.fortyseah.ui.text.namedOrNull
import app.fortyseah.ui.text.termsByTitle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * A ruling where the poskim differ, under Help, Sources: `source_<name>`, `_ruling` and `_citation` as Chassidish has
 * it, or an option's own `source_<name>_<option>_ruling` and `_citation`. [rule] sets it, on Custom or by her rav.
 */
enum class Source(
    val rule: String,
) {
    WHOLE_DAYS("vestos.onah-beinonis-length"),
    DAY_29("vestos.onah-before-beinonis"),
    BEINONIS_BEDIKAH("vestos.beinonis-bedikah-days"),
    BEIN_HASHMASHOS("vestos.bein-hashmashos-onset"),
    SIGHTING_AFTER_SUNSET("separation.sighting-after-sunset"),
    MIKVAH_NIGHT_ONAH("separation.vest-onah-on-mikvah-night"),
    DURING_THE_ONAH("vestos.during-the-onah"),
    MISSING_30TH("vestos.missing-30th"),
    ;

    private val key get() = "source_${name.lowercase()}"
    val title: StringResource get() = textNamed(key)

    /**
     * Whether [settings] have a ruling here, or her rav's answer changed it: none under another preset's base, until
     * its rulings are written.
     */
    fun shown(settings: HalachicSettings): Boolean = textKey(settings) != null || byRav(settings)

    /** The ruling as [settings] have it, then its citation; after his answer with no text of its own, the citation. */
    fun notes(settings: HalachicSettings): List<StringResource> =
        textKey(settings)?.let { key -> listOf(textNamed("${key}_ruling"), textNamed("${key}_citation")) }
            ?: listOf(textNamed("${key}_citation")).takeIf { byRav(settings) }.orEmpty()

    private fun byRav(settings: HalachicSettings): Boolean =
        SettingsCodec.rule(rule).question?.let { changedByRav(it, settings) } == true

    private fun textKey(settings: HalachicSettings): String? {
        val codec = SettingsCodec.rule(rule)
        val value = codec.value(settings)
        val own = "${key}_$value"
        // The plain text is Chassidish's ruling: only where that is the value in force, not after an edit or a rav.
        val chassidish = codec.value(Presets.of(PresetId.CHASSIDISH))
        return when {
            Res.allStringResources.namedOrNull("${own}_ruling") != null -> own
            settings.base == PresetId.CHASSIDISH && value == chassidish -> key
            else -> null
        }
    }

    companion object {
        /** The source of the Custom rule [key], if it has one. */
        fun ofRule(key: String): Source? = entries.firstOrNull { it.rule == key }
    }
}

/** Help, Sources: one row per source that has its ruling under the current settings, each opening its own card. */
@Composable
fun SourcesList(model: AppModel) {
    val settings = model.rememberHalachic()
    val shown = Source.entries.filter { it.shown(settings) }
    if (shown.isNotEmpty()) Section(null) { shown.forEach { SourceRow(model, it, stringResource(it.title)) } }
}

/** Help, Terms: every term the app explains, by its title, each opening its explanation. */
@Composable
fun TermsList() {
    val explainer = LocalExplainer.current
    Section(null) {
        termsByTitle().forEach { (term, title) ->
            ListRow(title, onClick = explainer?.let { { it.open(term.page) } })
        }
    }
}

/** One source's card: the ruling as the app keeps it, where it comes from, then the value its rule has now. */
@Composable
fun SourceCard(
    model: AppModel,
    source: Source,
) {
    val settings = model.rememberHalachic()
    source.notes(settings).forEach { Note(stringResource(it)) }
    Section(null) { RuleRow(model, settings, SettingsCodec.rule(source.rule)) }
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
    val source = Source.ofRule(key)?.takeIf { it.shown(model.rememberHalachic()) } ?: return
    Section(null) { SourceRow(model, source, stringResource(Res.string.source_label)) }
}
