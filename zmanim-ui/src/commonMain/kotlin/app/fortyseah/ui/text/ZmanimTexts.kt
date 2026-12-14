package app.fortyseah.ui.text

import androidx.compose.runtime.Composable
import app.fortyseah.engine.time.Measure
import app.fortyseah.engine.time.TwilightRule
import app.fortyseah.ui.model.How
import app.fortyseah.ui.model.TwilightValue
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.twilight_degrees_value
import app.fortyseah.zmanim.ui.res.twilight_minutes_value
import app.fortyseah.zmanim.ui.res.zmanim_before_sunset
import app.fortyseah.zmanim.ui.res.zmanim_rule_degrees
import app.fortyseah.zmanim.ui.res.zmanim_rule_minutes
import app.fortyseah.zmanim.ui.res.zmanim_sea_level
import org.jetbrains.compose.resources.stringResource

/** "18 minutes". */
@Composable
fun minutesText(minutes: Int): String = stringResource(Res.string.twilight_minutes_value, "$minutes")

/** How a shita is measured, as a setting's value: "16.1°" or "72 minutes". */
@Composable
fun measureText(measure: Measure): String =
    when (measure) {
        is Measure.Degrees -> stringResource(Res.string.twilight_degrees_value, TwilightValue.tenths(measure.degrees))
        is Measure.Minutes -> minutesText(measure.minutes)
    }

/** A twilight as a setting's value: "72 minutes" or "8.5°". */
@Composable
fun twilightText(rule: TwilightRule): String =
    when (rule) {
        is TwilightRule.DegreesBelowHorizon -> measureText(Measure.Degrees(rule.degrees))
        is TwilightRule.MinutesAfterSunset -> minutesText(rule.minutes)
    }

/** The quiet line under a row of the Zmanim page: "72 minutes after sunset", "At sea level". */
@Composable
fun howText(how: How): String =
    when (how) {
        How.SeaLevel -> {
            stringResource(Res.string.zmanim_sea_level)
        }

        is How.AfterSunset -> {
            when (val rule = how.rule) {
                is TwilightRule.MinutesAfterSunset -> {
                    stringResource(Res.string.zmanim_rule_minutes, "${rule.minutes}")
                }

                is TwilightRule.DegreesBelowHorizon -> {
                    stringResource(Res.string.zmanim_rule_degrees, TwilightValue.tenths(rule.degrees))
                }
            }
        }

        is How.BeforeSunset -> {
            stringResource(Res.string.zmanim_before_sunset, "${how.minutes}")
        }

        is How.ByShita -> {
            measureText(how.measure)
        }
    }
