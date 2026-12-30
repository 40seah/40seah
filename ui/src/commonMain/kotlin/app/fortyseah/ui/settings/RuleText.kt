package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import app.fortyseah.design.text.named
import app.fortyseah.design.text.namedOrNull
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.RuleGroup
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.allStringResources
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.ui.model.title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** `rule_<key>`, `option_<value>`, `preset_<key>` and `mekoros_<rule>_<part>`: a new rule needs only its strings. */
internal fun textNamed(name: String): StringResource = Res.allStringResources.named(name)

/** As [textNamed], or null where there is no string called [name]. */
internal fun textNamedOrNull(name: String): StringResource? = Res.allStringResources.namedOrNull(name)

/** `mekoros_<rule>_<part>`, or null where there is none; a [part] is "what", a preset's key or "other" (ADR 0158). */
internal fun mekorosText(
    rule: String,
    part: String,
): StringResource? = textNamedOrNull("mekoros_${rule}_$part")

/** The text called [name] as a row of the Custom list has room for it: `<name>_short`, or the [full] text without one. */
private fun shortTextNamed(
    name: String,
    full: StringResource,
): StringResource = textNamedOrNull("${name}_short") ?: full

/** `rule_<key>`, but for dawn's: that is the time's own name, which is written once (ADR 0121). */
fun ruleTitle(key: String): StringResource = if (key == DAWN_RULE) LuachZman.DAWN.title else textNamed("rule_$key")

private const val DAWN_RULE = "time.dawn"

/** A rule's name on the Custom list: `rule_<key>_short`, or [ruleTitle] where there is none. */
fun shortRuleTitle(key: String): StringResource = shortTextNamed("rule_$key", ruleTitle(key))

/** The heading of one topic of the Custom page: `group_<topic>`. */
fun groupTitle(group: RuleGroup): StringResource = textNamed("group_${group.name.lowercase()}")

/** A question for her rav: its rule's title, or `rav_question_<key>` for one with no rule (ADR 0087). */
fun ravQuestionTitle(question: RavQuestion): StringResource =
    SettingsCodec.ruleFor(question)?.let { ruleTitle(it.key) } ?: textNamed("rav_question_${question.name.lowercase()}")

/** The label of one option of a choice rule. */
fun optionLabel(option: String): StringResource = textNamed("option_$option")

/** An option's label on the Custom list: `option_<value>_short`, or [optionLabel] where there is none. */
fun shortOptionLabel(option: String): StringResource = shortTextNamed("option_$option", optionLabel(option))

fun presetTitle(preset: PresetId): StringResource = textNamed("preset_${preset.key}")

@Composable
fun presetName(preset: PresetId): String = stringResource(presetTitle(preset))
