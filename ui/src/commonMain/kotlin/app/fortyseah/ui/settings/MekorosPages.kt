package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import app.fortyseah.design.parts.FoldingRow
import app.fortyseah.design.parts.IconAction
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.RowFrame
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.TitledNote
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RuleGroup
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.mekoros
import app.fortyseah.ui.model.Holder
import app.fortyseah.ui.model.psakim
import app.fortyseah.ui.rememberHalachic
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.mekoros_as
import app.fortyseah.ui.res.mekoros_by_halacha
import app.fortyseah.ui.res.mekoros_by_minhag
import app.fortyseah.ui.res.mekoros_moot
import app.fortyseah.ui.res.mekoros_other
import app.fortyseah.ui.res.mekoros_source
import app.fortyseah.ui.res.mekoros_what
import app.fortyseah.ui.res.mekoros_yours
import app.fortyseah.ui.res.settings_custom
import app.fortyseah.ui.res.settings_sources
import app.fortyseah.zmanim.MinhagGroup
import org.jetbrains.compose.resources.stringResource

/** The question mark at the top of [card]'s page, which opens its sources; nothing on a card with none. */
@Composable
internal fun MekorosMark(
    model: AppModel,
    card: Card,
) = card.mekoros?.let { sources ->
    IconAction(LineIcon.QUESTION, stringResource(Res.string.settings_sources), { model.pages.open(sources) })
}

/** Help, Mekoros: the groups of minhagim, then the topics of the halachos. */
@Composable
internal fun MekorosFront(model: AppModel) {
    CardRows(model, stringResource(Res.string.mekoros_by_minhag), MinhagGroup.entries.map(Card::MekorosGroup))
    CardRows(model, stringResource(Res.string.mekoros_by_halacha), RuleGroup.entries.map(Card::MekorosTopic))
}

/** The minhagim of a [group]. */
@Composable
internal fun MekorosGroupPage(
    model: AppModel,
    group: MinhagGroup,
) = CardRows(model, null, PresetId.bases.filter { it.group == group }.map(Card::MekorosMinhag))

/** The halachos of a [topic]. */
@Composable
internal fun MekorosTopicPage(
    model: AppModel,
    topic: RuleGroup,
) = CardRows(model, null, SettingsCodec.rules.filter { it.group == topic }.map { Card.Halacha(it.key) })

/** Whom a minhag follows, then every halacha with what it does, as Custom lists them. */
@Composable
internal fun MekorosMinhagPage(
    model: AppModel,
    preset: PresetId,
) {
    Note(stringResource(textNamed("mekoros_minhag_${preset.key}")))
    RulesByTopic(SettingsCodec.rules) { rule ->
        val card = Card.Halacha(rule.key)
        val open = { model.pages.open(card) }
        if (Presets.table.ruledBy(rule, preset) == null) {
            CardRow(card, detail = stringResource(Res.string.mekoros_moot), onClick = open)
        } else {
            RuleRow(Presets.of(preset), rule, open)
        }
    }
}

/**
 * Everything on the halacha of the rule [key]: what it means, each ruling with the minhagim that hold it, and the other
 * opinions. A text that is not written is left out, with no word of it.
 */
@Composable
internal fun HalachaPage(
    model: AppModel,
    key: String,
) {
    val settings = model.rememberHalachic()
    val rule = SettingsCodec.rule(key)
    FullRuleName(key)
    mekorosText(key, "what")?.let { TitledNote(stringResource(Res.string.mekoros_what), it, isHeading = true) }
    psakim(rule, settings).forEach { psak ->
        val label = stringResource(optionLabel(psak.option))
        Section(if (psak.isHers) stringResource(Res.string.mekoros_yours, label) else label) {
            psak.holders.forEach { HolderRow(key, it) }
            if (psak.isHers) {
                val custom = stringResource(Res.string.settings_custom).takeIf { psak.holders.isEmpty() }
                (ravChangedMark(rule.question, settings) ?: custom)?.let { RowFrame(it) }
            }
        }
    }
    mekorosText(key, "other")?.let { TitledNote(stringResource(Res.string.mekoros_other), it, isHeading = true) }
}

/** A minhag's name, and whose ruling it takes or that another rule decides; a tap opens where the ruling is written. */
@Composable
private fun HolderRow(
    key: String,
    holder: Holder,
) = FoldingRow(
    presetName(holder.preset),
    when (val ruler = holder.ruledBy) {
        null -> stringResource(Res.string.mekoros_moot)
        holder.preset -> null
        else -> stringResource(Res.string.mekoros_as, presetName(ruler))
    },
    stringResource(Res.string.mekoros_source),
    holder.ruledBy?.let { mekorosText(key, it.key) }.orEmpty(),
)

/** A [part] of the texts on the halacha of the rule [key], `mekoros_<rule>_<part>`, or null for one not written. */
@Composable
private fun mekorosText(
    key: String,
    part: String,
): String? = textNamedOrNull("mekoros_${key}_$part")?.let { stringResource(it) }
