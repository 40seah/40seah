package app.fortyseah.zmanim.ui.text

import androidx.compose.runtime.Composable
import app.fortyseah.design.text.dateLineOrNull
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.named
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.zmanName
import app.fortyseah.design.text.zmanText
import app.fortyseah.places.Place
import app.fortyseah.zmanim.Authority
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Measure
import app.fortyseah.zmanim.Shita
import app.fortyseah.zmanim.ShitaWarning
import app.fortyseah.zmanim.SunKind
import app.fortyseah.zmanim.ZmanFact
import app.fortyseah.zmanim.ZmanState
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
import app.fortyseah.zmanim.ui.res.sun_always_dark
import app.fortyseah.zmanim.ui.res.sun_never_rises
import app.fortyseah.zmanim.ui.res.sun_never_sets
import app.fortyseah.zmanim.ui.res.sun_no_time
import app.fortyseah.zmanim.ui.res.sun_stays_high
import app.fortyseah.zmanim.ui.res.time_left_days
import app.fortyseah.zmanim.ui.res.time_left_days_short
import app.fortyseah.zmanim.ui.res.time_left_hours
import app.fortyseah.zmanim.ui.res.time_left_hours_short
import app.fortyseah.zmanim.ui.res.time_left_in
import app.fortyseah.zmanim.ui.res.time_left_minutes
import app.fortyseah.zmanim.ui.res.time_passed_ago
import app.fortyseah.zmanim.ui.res.time_passed_now
import app.fortyseah.zmanim.ui.res.twilight_degrees_value
import app.fortyseah.zmanim.ui.res.twilight_minutes_value
import app.fortyseah.zmanim.ui.res.zmanim_before_sunset
import app.fortyseah.zmanim.ui.res.zmanim_rule_degrees
import app.fortyseah.zmanim.ui.res.zmanim_rule_minutes
import app.fortyseah.zmanim.ui.res.zmanim_sea_level
import app.fortyseah.zmanim.warning
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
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

/** Why a day on which the sun does [sun] does not have one of the times. */
@Composable
fun noTimeText(sun: SunKind?): String =
    stringResource(
        when (sun) {
            null, SunKind.ORDINARY -> Res.string.sun_no_time
            SunKind.NEVER_DARK -> Res.string.sun_stays_high
            SunKind.NEVER_SETS -> Res.string.sun_never_sets
            SunKind.NEVER_RISES -> Res.string.sun_never_rises
            SunKind.ALWAYS_DARK -> Res.string.sun_always_dark
        },
    )

/** What is said beside a time [at] of [date]: why it has none, by what the [sun] does, or which date it is on if another. */
@Composable
fun timeNote(
    at: Instant?,
    date: LocalDate,
    place: Place,
    sun: SunKind?,
): String? = if (at == null) noTimeText(sun) else place.dateOf(at).takeIf { it != date }?.let { shortDateText(it) }

/** How long is left, in its two largest units: "52 min", "3 h 5 min", "2 d 4 h", or where it [isShort] "3h 5m". */
@Composable
fun timeLeftText(
    left: Duration,
    isShort: Boolean = false,
): String =
    left.toComponents { days, hours, minutes, _, _ ->
        when {
            days > 0 -> {
                val text = if (isShort) Res.string.time_left_days_short else Res.string.time_left_days
                stringResource(text, days.toString(), hours.toString())
            }

            hours > 0 -> {
                val text = if (isShort) Res.string.time_left_hours_short else Res.string.time_left_hours
                stringResource(text, hours.toString(), minutes.toString())
            }

            else -> {
                stringResource(Res.string.time_left_minutes, minutes.toString())
            }
        }
    }

/** "in 26 min", or once it has come "passed 26 min ago"; null without a time, or where that is not said. */
@Composable
fun awayText(
    zman: ZmanFact,
    isShort: Boolean = false,
): String? =
    zman.away?.let {
        when {
            zman.state == ZmanState.AHEAD -> stringResource(Res.string.time_left_in, timeLeftText(it, isShort))
            it < 1.minutes -> stringResource(Res.string.time_passed_now)
            else -> stringResource(Res.string.time_passed_ago, timeLeftText(it, isShort))
        }
    }
