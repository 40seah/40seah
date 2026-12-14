package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.RuleGroup
import app.fortyseah.engine.rules.RuleKind
import app.fortyseah.ui.model.TwilightValue
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.allStringResources
import app.fortyseah.ui.res.twilight_degrees_value
import app.fortyseah.ui.res.twilight_minutes_value
import app.fortyseah.ui.res.value_off
import app.fortyseah.ui.res.value_on
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Rule texts are named after the rule: `rule_<key>` for a rule's title, `option_<value>` for a choice and
 * `preset_<key>` for a preset, with dots and dashes as underscores. A new rule or preset needs only its strings, in
 * English, Hebrew and Yiddish.
 */
private fun textNamed(name: String): StringResource =
    Res.allStringResources[name.replace('.', '_').replace('-', '_')]
        ?: throw IllegalArgumentException("No string $name")

/** The title of a rule's card. */
fun ruleTitle(key: String): StringResource = textNamed("rule_$key")

/** The heading of one topic of the Custom page: `group_<topic>`. */
fun groupTitle(group: RuleGroup): StringResource = textNamed("group_${group.name.lowercase()}")

/** The label of one option of a choice rule. */
fun optionLabel(option: String): StringResource = textNamed("option_$option")

/** A preset's name. */
fun presetTitle(preset: PresetId): StringResource = textNamed("preset_${preset.key}")

/** A preset's name, as shown. */
@Composable
fun presetName(preset: PresetId): String = stringResource(presetTitle(preset))

/** "On" or "Off", as a switch's value under its row. */
@Composable
fun onOff(on: Boolean): String = stringResource(if (on) Res.string.value_on else Res.string.value_off)

/** A rule's value as the Custom page lists it: "72 minutes", "Sunset". */
@Composable
fun ruleValueText(
    kind: RuleKind,
    value: String,
): String =
    when (kind) {
        is RuleKind.Number -> {
            value
        }

        is RuleKind.Choice -> {
            stringResource(optionLabel(value))
        }

        RuleKind.Twilight -> {
            val t = TwilightValue.parse(value)
            if (t.degrees) {
                stringResource(Res.string.twilight_degrees_value, TwilightValue.tenths(t.amount))
            } else {
                stringResource(Res.string.twilight_minutes_value, t.amount.toInt().toString())
            }
        }
    }
