package app.fortyseah.zmanim.ui.text

import androidx.compose.runtime.Composable
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.named
import app.fortyseah.design.text.zmanText
import app.fortyseah.zmanim.Measure
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.ui.model.How
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.allStringResources
import app.fortyseah.zmanim.ui.res.shita_after_midday
import app.fortyseah.zmanim.ui.res.shita_after_molad
import app.fortyseah.zmanim.ui.res.shita_gra
import app.fortyseah.zmanim.ui.res.shita_later_of
import app.fortyseah.zmanim.ui.res.shita_magen_avraham
import app.fortyseah.zmanim.ui.res.shita_only_stricter
import app.fortyseah.zmanim.ui.res.shita_seasonal_minutes
import app.fortyseah.zmanim.ui.res.twilight_degrees_value
import app.fortyseah.zmanim.ui.res.twilight_minutes_value
import app.fortyseah.zmanim.ui.res.zmanim_before_sunset
import app.fortyseah.zmanim.ui.res.zmanim_rule_degrees
import app.fortyseah.zmanim.ui.res.zmanim_rule_minutes
import app.fortyseah.zmanim.ui.res.zmanim_sea_level
import org.jetbrains.compose.resources.stringResource

/** "18 minutes", "58.5 minutes". */
@Composable
fun minutesText(minutes: Number): String = stringResource(Res.string.twilight_minutes_value, amountText(minutes))

/** "72", "58.5" or "7.65". */
private fun amountText(amount: Number): String = "$amount".removeSuffix(".0")

/** How a time is measured, as a setting's value: "16.1°", "72 minutes" or "Magen Avraham, 72 minutes". */
@Composable
fun measureText(measure: Measure): String =
    when (measure) {
        is Measure.Degrees -> {
            stringResource(Res.string.twilight_degrees_value, amountText(measure.degrees))
        }

        is Measure.Minutes -> {
            minutesText(measure.minutes)
        }

        is Measure.SeasonalMinutes -> {
            stringResource(Res.string.shita_seasonal_minutes, amountText(measure.minutes))
        }

        is Measure.AfterMidday -> {
            zmanText(Res.string.shita_after_midday, minutesText(measure.minutes))
        }

        is Measure.AfterMolad -> {
            stringResource(Res.string.shita_after_molad, "${measure.days}")
        }

        Measure.Gra -> {
            stringResource(Res.string.shita_gra)
        }

        is Measure.MagenAvraham -> {
            stringResource(Res.string.shita_magen_avraham, measureText(measure.dawn))
        }

        is Measure.LaterOf -> {
            stringResource(Res.string.shita_later_of, measureText(measure.first), measureText(measure.second))
        }
    }

/** A shita's label: how it is measured, or its own text by its key (`shita_two_stars`) where the library does not say. */
@Composable
fun shitaText(shita: Shita): String =
    shita.measure?.let { measureText(it) } ?: stringResource(Res.allStringResources.named("shita.${shita.key}"))

/** The library's warning on [shita], wherever its time is shown or chosen; null when it gives none. */
@Composable
internal fun onlyStricterText(shita: Shita): String? =
    if (shita.onlyStricter) stringResource(Res.string.shita_only_stricter) else null

/** The quiet line under a row of the Zmanim page: "72 minutes after sunset", "At sea level". */
@Composable
fun howText(how: How): String =
    when (how) {
        How.SeaLevel -> {
            stringResource(Res.string.zmanim_sea_level)
        }

        is How.AfterSunset -> {
            val degrees = how.measure is Measure.Degrees
            zmanText(
                if (degrees) Res.string.zmanim_rule_degrees else Res.string.zmanim_rule_minutes,
                measureText(how.measure),
            )
        }

        is How.BeforeSunset -> {
            zmanText(Res.string.zmanim_before_sunset, minutesText(how.minutes))
        }

        is How.ByShita -> {
            dateLineText(listOfNotNull(shitaText(how.shita), onlyStricterText(how.shita)))
        }
    }
