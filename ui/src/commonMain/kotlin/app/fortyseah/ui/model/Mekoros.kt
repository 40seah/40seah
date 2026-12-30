package app.fortyseah.ui.model

import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.Rule

/** A minhag under a ruling, and whose it is: its own, its general one's, or null where another rule there decides. */
data class Holder(
    val preset: PresetId,
    val ruledBy: PresetId?,
)

/** One ruling on a halacha: the minhagim that hold it, and whether it is the one in force for her. */
data class Psak(
    val option: String,
    val holders: List<Holder>,
    val isHers: Boolean,
)

/** The rulings on [rule] that a minhag here holds, and hers by [settings], in the order of the rule's options. */
fun psakim(
    rule: Rule,
    settings: HalachicSettings,
): List<Psak> {
    val holders =
        PresetId.bases.groupBy({ rule.value(Presets.of(it)) }) { Holder(it, Presets.table.ruledBy(rule, it)) }
    val hers = rule.value(settings)
    return rule.options
        .map { Psak(it, holders[it].orEmpty(), it == hers) }
        .filter { it.isHers || it.holders.isNotEmpty() }
}
