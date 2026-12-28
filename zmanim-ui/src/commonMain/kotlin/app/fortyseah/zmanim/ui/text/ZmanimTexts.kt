package app.fortyseah.zmanim.ui.text

import androidx.compose.runtime.Composable
import app.fortyseah.zmanim.Measure
import app.fortyseah.zmanim.MinhagGroup
import app.fortyseah.zmanim.ui.model.How
import app.fortyseah.zmanim.ui.model.TwilightValue
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.minhag_group_ashkenazi
import app.fortyseah.zmanim.ui.res.minhag_group_sephardi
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

/** The heading over a group's minhagim: "Ashkenazi". */
@Composable
fun minhagGroupName(group: MinhagGroup): String =
    stringResource(
        when (group) {
            MinhagGroup.ASHKENAZI -> Res.string.minhag_group_ashkenazi
            MinhagGroup.SEPHARDI -> Res.string.minhag_group_sephardi
        },
    )

/** How a time is measured, as a setting's value: "16.1°" or "72 minutes". */
@Composable
fun measureText(measure: Measure): String =
    when (measure) {
        is Measure.Degrees -> stringResource(Res.string.twilight_degrees_value, TwilightValue.tenths(measure.degrees))
        is Measure.Minutes -> minutesText(measure.minutes)
    }

/** The quiet line under a row of the Zmanim page: "72 minutes after sunset", "At sea level". */
@Composable
fun howText(how: How): String =
    when (how) {
        How.SeaLevel -> {
            stringResource(Res.string.zmanim_sea_level)
        }

        is How.AfterSunset -> {
            val degrees = how.measure is Measure.Degrees
            stringResource(
                if (degrees) Res.string.zmanim_rule_degrees else Res.string.zmanim_rule_minutes,
                measureText(how.measure),
            )
        }

        is How.BeforeSunset -> {
            stringResource(Res.string.zmanim_before_sunset, minutesText(how.minutes))
        }

        is How.ByShita -> {
            measureText(how.measure)
        }
    }
