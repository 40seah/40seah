package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import app.fortyseah.ui.model.RuleKind
import app.fortyseah.ui.model.TwilightValue
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.option_as_classified
import app.fortyseah.ui.res.option_both_onahs
import app.fortyseah.ui.res.option_by_place
import app.fortyseah.ui.res.option_first_of_following_month
import app.fortyseah.ui.res.option_full_day
import app.fortyseah.ui.res.option_last_interval
import app.fortyseah.ui.res.option_nightfall
import app.fortyseah.ui.res.option_onah
import app.fortyseah.ui.res.option_one_day_israel
import app.fortyseah.ui.res.option_relations
import app.fortyseah.ui.res.option_relations_and_affection
import app.fortyseah.ui.res.option_skip
import app.fortyseah.ui.res.option_sunset
import app.fortyseah.ui.res.option_sunset_or_candle_lighting
import app.fortyseah.ui.res.option_two_days_diaspora
import app.fortyseah.ui.res.option_until_passed
import app.fortyseah.ui.res.rule_separation_bedikos_per_day
import app.fortyseah.ui.res.rule_separation_hefsek_deadline
import app.fortyseah.ui.res.rule_separation_minimum_days
import app.fortyseah.ui.res.rule_separation_minimum_days_after_restart
import app.fortyseah.ui.res.rule_separation_missing_entries_after_days
import app.fortyseah.ui.res.rule_separation_shailah_niddah_sets_vestos
import app.fortyseah.ui.res.rule_time_candle_lighting_minutes
import app.fortyseah.ui.res.rule_time_havdalah
import app.fortyseah.ui.res.rule_time_night_begins
import app.fortyseah.ui.res.rule_time_nightfall
import app.fortyseah.ui.res.rule_time_use_elevation
import app.fortyseah.ui.res.rule_time_yom_tov_days
import app.fortyseah.ui.res.rule_vestos_bein_hashmashos_sighting
import app.fortyseah.ui.res.rule_vestos_haflagah
import app.fortyseah.ui.res.rule_vestos_haflagah_kept
import app.fortyseah.ui.res.rule_vestos_kavua_matches
import app.fortyseah.ui.res.rule_vestos_kavua_same_onah
import app.fortyseah.ui.res.rule_vestos_kavua_uproot_misses
import app.fortyseah.ui.res.rule_vestos_onah_beinonis
import app.fortyseah.ui.res.rule_vestos_onah_beinonis_day_31
import app.fortyseah.ui.res.rule_vestos_onah_beinonis_span
import app.fortyseah.ui.res.rule_vestos_onah_beinonis_with_kavua
import app.fortyseah.ui.res.rule_vestos_onah_restriction
import app.fortyseah.ui.res.rule_vestos_or_zarua
import app.fortyseah.ui.res.rule_vestos_or_zarua_on_day_31
import app.fortyseah.ui.res.rule_vestos_sighting_in_seven_days_sets_vestos
import app.fortyseah.ui.res.rule_vestos_veses_kavua
import app.fortyseah.ui.res.rule_vestos_yom_hachodesh
import app.fortyseah.ui.res.rule_vestos_yom_hachodesh_missing_day
import app.fortyseah.ui.res.twilight_degrees_value
import app.fortyseah.ui.res.twilight_minutes_value
import app.fortyseah.ui.res.value_off
import app.fortyseah.ui.res.value_on
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The title of a rule's card. */
fun ruleTitle(key: String): StringResource =
    when (key) {
        "time.nightfall" -> Res.string.rule_time_nightfall
        "time.havdalah" -> Res.string.rule_time_havdalah
        "time.candle-lighting-minutes" -> Res.string.rule_time_candle_lighting_minutes
        "time.night-begins" -> Res.string.rule_time_night_begins
        "time.yom-tov-days" -> Res.string.rule_time_yom_tov_days
        "time.use-elevation" -> Res.string.rule_time_use_elevation
        "separation.minimum-days" -> Res.string.rule_separation_minimum_days
        "separation.minimum-days-after-restart" -> Res.string.rule_separation_minimum_days_after_restart
        "separation.hefsek-deadline" -> Res.string.rule_separation_hefsek_deadline
        "separation.bedikos-per-day" -> Res.string.rule_separation_bedikos_per_day
        "separation.missing-entries-after-days" -> Res.string.rule_separation_missing_entries_after_days
        "separation.shailah-niddah-sets-vestos" -> Res.string.rule_separation_shailah_niddah_sets_vestos
        "vestos.onah-beinonis" -> Res.string.rule_vestos_onah_beinonis
        "vestos.onah-beinonis-day-31" -> Res.string.rule_vestos_onah_beinonis_day_31
        "vestos.onah-beinonis-span" -> Res.string.rule_vestos_onah_beinonis_span
        "vestos.haflagah" -> Res.string.rule_vestos_haflagah
        "vestos.haflagah-kept" -> Res.string.rule_vestos_haflagah_kept
        "vestos.yom-hachodesh" -> Res.string.rule_vestos_yom_hachodesh
        "vestos.yom-hachodesh-missing-day" -> Res.string.rule_vestos_yom_hachodesh_missing_day
        "vestos.or-zarua" -> Res.string.rule_vestos_or_zarua
        "vestos.or-zarua-on-day-31" -> Res.string.rule_vestos_or_zarua_on_day_31
        "vestos.veses-kavua" -> Res.string.rule_vestos_veses_kavua
        "vestos.kavua-matches" -> Res.string.rule_vestos_kavua_matches
        "vestos.kavua-uproot-misses" -> Res.string.rule_vestos_kavua_uproot_misses
        "vestos.kavua-same-onah" -> Res.string.rule_vestos_kavua_same_onah
        "vestos.onah-beinonis-with-kavua" -> Res.string.rule_vestos_onah_beinonis_with_kavua
        "vestos.bein-hashmashos-sighting" -> Res.string.rule_vestos_bein_hashmashos_sighting
        "vestos.sighting-in-seven-days-sets-vestos" -> Res.string.rule_vestos_sighting_in_seven_days_sets_vestos
        "vestos.onah-restriction" -> Res.string.rule_vestos_onah_restriction
        else -> throw IllegalArgumentException("No title for rule $key")
    }

/** The label of one option of a choice rule. */
fun optionLabel(option: String): StringResource =
    when (option) {
        "sunset" -> Res.string.option_sunset
        "nightfall" -> Res.string.option_nightfall
        "by-place" -> Res.string.option_by_place
        "one-day-israel" -> Res.string.option_one_day_israel
        "two-days-diaspora" -> Res.string.option_two_days_diaspora
        "sunset-or-candle-lighting" -> Res.string.option_sunset_or_candle_lighting
        "onah" -> Res.string.option_onah
        "full-day" -> Res.string.option_full_day
        "last-interval" -> Res.string.option_last_interval
        "until-passed" -> Res.string.option_until_passed
        "skip" -> Res.string.option_skip
        "first-of-following-month" -> Res.string.option_first_of_following_month
        "as-classified" -> Res.string.option_as_classified
        "both-onahs" -> Res.string.option_both_onahs
        "relations" -> Res.string.option_relations
        "relations-and-affection" -> Res.string.option_relations_and_affection
        else -> throw IllegalArgumentException("No label for option $option")
    }

/** A rule's value as the Custom card lists it: "On", "72 minutes", "Sunset". */
@Composable
fun ruleValueText(
    kind: RuleKind,
    value: String,
): String =
    when (kind) {
        RuleKind.Toggle -> {
            stringResource(if (value == "true") Res.string.value_on else Res.string.value_off)
        }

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
