package app.fortyseah.zmanim.ui.text

import androidx.compose.runtime.Composable
import app.fortyseah.design.text.dateLineOrNull
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.named
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.zmanName
import app.fortyseah.design.text.zmanText
import app.fortyseah.places.Place
import app.fortyseah.zmanim.Authority
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Measure
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.ShitaWarning
import app.fortyseah.zmanim.ZmanimTable
import app.fortyseah.zmanim.measure
import app.fortyseah.zmanim.ui.model.How
import app.fortyseah.zmanim.ui.res.Res
import app.fortyseah.zmanim.ui.res.allStringResources
import app.fortyseah.zmanim.ui.res.shita_after_midday
import app.fortyseah.zmanim.ui.res.shita_after_molad
import app.fortyseah.zmanim.ui.res.shita_ask_a_rav
import app.fortyseah.zmanim.ui.res.shita_by_fixed_midday
import app.fortyseah.zmanim.ui.res.shita_great_need
import app.fortyseah.zmanim.ui.res.shita_later_of
import app.fortyseah.zmanim.ui.res.shita_magen_avraham
import app.fortyseah.zmanim.ui.res.shita_new_york
import app.fortyseah.zmanim.ui.res.shita_only_stricter
import app.fortyseah.zmanim.ui.res.shita_seasonal_minutes
import app.fortyseah.zmanim.ui.res.twilight_degrees_value
import app.fortyseah.zmanim.ui.res.twilight_minutes_value
import app.fortyseah.zmanim.ui.res.zmanim_before_sunset
import app.fortyseah.zmanim.ui.res.zmanim_rule_degrees
import app.fortyseah.zmanim.ui.res.zmanim_rule_minutes
import app.fortyseah.zmanim.ui.res.zmanim_sea_level
import app.fortyseah.zmanim.warning
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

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
            zmanText(Res.string.shita_seasonal_minutes, amountText(measure.minutes))
        }

        is Measure.AfterMidday -> {
            zmanText(Res.string.shita_after_midday, minutesText(measure.minutes))
        }

        is Measure.AfterMolad -> {
            stringResource(Res.string.shita_after_molad, "${measure.days}")
        }

        is Measure.By -> {
            authorityText(measure.authority)
        }

        is Measure.ByFixedMidday -> {
            stringResource(Res.string.shita_by_fixed_midday, measureText(measure.measure))
        }

        is Measure.MagenAvraham -> {
            stringResource(Res.string.shita_magen_avraham, measureText(measure.dawn))
        }

        is Measure.LaterOf -> {
            stringResource(Res.string.shita_later_of, measureText(measure.first), measureText(measure.second))
        }
    }

/** Whose shitos they are, by the name each has in the shitos' texts (`shita_gra`). */
@Composable
fun authorityText(authority: Authority): String = stringResource(Res.allStringResources.named("shita.${authority.key}"))

/** A shita's label: how it is measured, or its own text by its key (`shita_two_stars`) where the library does not say. */
@Composable
fun shitaText(shita: Shita): String =
    shita.measure?.let { measureText(it) } ?: zmanName(Res.allStringResources.named("shita.${shita.key}"))

/** What the library warns of, wherever a time by that shita is shown or chosen; null when it warns of nothing. */
@Composable
fun warningText(warning: ShitaWarning?): String? =
    when (warning) {
        null -> null
        ShitaWarning.ONLY_STRICTER -> zmanName(Res.string.shita_only_stricter)
        ShitaWarning.ASK_A_RAV -> stringResource(Res.string.shita_ask_a_rav)
        ShitaWarning.GREAT_NEED -> stringResource(Res.string.shita_great_need)
        ShitaWarning.NEW_YORK -> stringResource(Res.string.shita_new_york)
    }

/** What this luach time is, in a sentence or two, and on which days it is when it is not on all (`zman_dawn_about`). */
@Composable
fun aboutText(zman: LuachZman): String = stringResource(Res.allStringResources.named(ZmanimTable.key(zman) + ".about"))

/** What stands under [shita] where it is chosen: the time it gives, [at], if any, and the library's warning. */
@Composable
fun shitaNote(
    shita: Shita,
    at: Instant?,
    place: Place?,
): String? =
    dateLineOrNull(
        listOfNotNull(place?.let { p -> at?.let { timeText(it, p.timeZone) } }, warningText(shita.warning)),
    )

/** The quiet line under a row of the Zmanim page: "72 minutes after sunset", "At sea level". */
@Composable
fun howText(how: How): String =
    when (how) {
        How.SeaLevel -> {
            stringResource(Res.string.zmanim_sea_level)
        }

        is How.AfterSunset -> {
            val measure = how.rule.measure
            val degrees = measure is Measure.Degrees
            val rule = if (degrees) Res.string.zmanim_rule_degrees else Res.string.zmanim_rule_minutes
            // A name is not a measure "after sunset".
            val said = if (measure is Measure.By) measureText(measure) else zmanText(rule, measureText(measure))
            dateLineText(listOfNotNull(said, warningText(how.rule.warning)))
        }

        is How.BeforeSunset -> {
            zmanText(Res.string.zmanim_before_sunset, minutesText(how.minutes))
        }

        is How.InWords -> {
            stringResource(how.text)
        }

        is How.ByShita -> {
            dateLineText(listOfNotNull(shitaText(how.shita), warningText(how.shita.warning)))
        }
    }
