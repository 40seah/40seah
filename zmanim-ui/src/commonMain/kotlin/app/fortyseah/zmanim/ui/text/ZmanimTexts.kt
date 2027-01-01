package app.fortyseah.zmanim.ui.text

import androidx.compose.runtime.Composable
import app.fortyseah.design.text.Words
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.named
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.wordsText
import app.fortyseah.design.text.zmanName
import app.fortyseah.design.text.zmanText
import app.fortyseah.places.Place
import app.fortyseah.zmanim.Authority
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Measure
import app.fortyseah.zmanim.MinhagGroup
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
import app.fortyseah.zmanim.ui.res.time_ago
import app.fortyseah.zmanim.ui.res.time_days
import app.fortyseah.zmanim.ui.res.time_days_short
import app.fortyseah.zmanim.ui.res.time_hours
import app.fortyseah.zmanim.ui.res.time_hours_short
import app.fortyseah.zmanim.ui.res.time_left_in
import app.fortyseah.zmanim.ui.res.time_minutes
import app.fortyseah.zmanim.ui.res.time_minutes_short
import app.fortyseah.zmanim.ui.res.time_passed_ago
import app.fortyseah.zmanim.ui.res.time_passed_now
import app.fortyseah.zmanim.ui.res.twilight_degrees_value
import app.fortyseah.zmanim.ui.res.twilight_minutes_value
import app.fortyseah.zmanim.ui.res.zman_none
import app.fortyseah.zmanim.ui.res.zmanim_before_sunset
import app.fortyseah.zmanim.ui.res.zmanim_from_height
import app.fortyseah.zmanim.ui.res.zmanim_rule_degrees
import app.fortyseah.zmanim.ui.res.zmanim_rule_minutes
import app.fortyseah.zmanim.ui.res.zmanim_sea_level
import app.fortyseah.zmanim.warning
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** "18 minutes", "58.5 minutes". */
@Composable
fun minutesText(minutes: Number): String = wordsText(minutesWords(minutes))

/** As [minutesText]. */
fun minutesWords(minutes: Number): Words = Words(Res.string.twilight_minutes_value, amountText(minutes))

/** A group's name, over its minhagim or on a row or page of its own: "Ashkenazi". */
val MinhagGroup.title: StringResource get() = Res.allStringResources.named("minhag_group_${name.lowercase()}")

/** "72", "58.5" or "7.65". */
private fun amountText(amount: Number): String = "$amount".removeSuffix(".0")

/** How a time is measured, as a setting's value: "16.1°", "72 minutes" or "Magen Avraham, 72 minutes". */
@Composable
fun measureText(measure: Measure): String = wordsText(measure.words)

/** As [measureText]. */
val Measure.words: Words
    get() =
        when (this) {
            is Measure.Degrees -> Words(Res.string.twilight_degrees_value, amountText(degrees))
            is Measure.Minutes -> minutesWords(minutes)
            is Measure.SeasonalMinutes -> Words(Res.string.shita_seasonal_minutes, amountText(minutes))
            is Measure.AfterMidday -> Words(Res.string.shita_after_midday, minutesWords(minutes))
            is Measure.AfterMolad -> Words(Res.string.shita_after_molad, days)
            is Measure.By -> Words(authority.title)
            is Measure.ByFixedMidday -> Words(Res.string.shita_by_fixed_midday, measure.words)
            is Measure.MagenAvraham -> Words(Res.string.shita_magen_avraham, dawn.words)
            is Measure.LaterOf -> Words(Res.string.shita_later_of, first.words, second.words)
        }

/** Whose shitos they are, by the name each has in the shitos' texts (`shita_gra`). */
@Composable
fun authorityText(authority: Authority): String = stringResource(authority.title)

private val Authority.title: StringResource get() = Res.allStringResources.named("shita.$key")

/** A shita's label: how it is measured, or its own text by its key (`shita_two_stars`) where the library does not say. */
@Composable
fun shitaText(shita: Shita): String = wordsText(shita.words)

/** As [shitaText]. */
val Shita.words: Words get() = measure?.words ?: Words(Res.allStringResources.named("shita.$key"))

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
fun aboutText(zman: LuachZman): String = zmanName(Res.allStringResources.named(ZmanimTable.key(zman) + ".about"))

/** The quiet line under a row of the Zmanim page: "72 minutes after sunset", "At sea level". */
@Composable
fun howText(how: How): String =
    when (how) {
        How.SeaLevel -> {
            stringResource(Res.string.zmanim_sea_level)
        }

        is How.FromHeight -> {
            stringResource(Res.string.zmanim_from_height, "${how.meters}")
        }

        is How.AfterSunset -> {
            val measured = measureText(how.rule.measure)
            val said =
                when (how.rule.measure) {
                    is Measure.Degrees -> zmanText(Res.string.zmanim_rule_degrees, measured)

                    // A name is not a measure "after sunset".
                    is Measure.By -> measured

                    else -> fromSunsetText(zmanText(Res.string.zmanim_rule_minutes, measured), how.bySeaLevel)
                }
            dateLineText(listOfNotNull(said, warningText(how.rule.warning)))
        }

        is How.BeforeSunset -> {
            fromSunsetText(zmanText(Res.string.zmanim_before_sunset, minutesText(how.minutes)), how.bySeaLevel)
        }

        is How.InWords -> {
            stringResource(how.text)
        }

        is How.ByShita -> {
            dateLineText(listOfNotNull(shitaText(how.shita), warningText(how.shita.warning)))
        }
    }

/** [said] of a time counted from sunset, and from which one where two are told. */
@Composable
private fun fromSunsetText(
    said: String,
    bySeaLevel: Boolean,
): String = if (bySeaLevel) dateLineText(said, stringResource(Res.string.zmanim_sea_level)) else said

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

/** What is said beside a time [at] of [date]: why it has none, by what the [sun] does, or its own date if another. */
@Composable
fun timeNote(
    at: Instant?,
    date: LocalDate,
    place: Place,
    sun: SunKind?,
): String? = if (at == null) noTimeText(sun) else otherDateText(at, date, place)

/** As that, beside the time of [fact], also where the sun does not reach it and another time is in its place. */
@Composable
fun timeNote(
    fact: ZmanFact,
    place: Place,
): String? = if (fact.isReached) timeNote(fact.at, fact.date, place, fact.sun) else noTimeText(fact.sun)

/** The date a time [at] is on, where that is not [date]; null without a time. */
@Composable
fun otherDateText(
    at: Instant?,
    date: LocalDate,
    place: Place,
): String? = at?.let(place::dateOf)?.takeIf { it != date }?.let { shortDateText(it) }

/** The clock time of [at] in [tz], or a dash where there is none. */
@Composable
fun timeOrDash(
    at: Instant?,
    tz: TimeZone,
): String = at?.let { timeText(it, tz) } ?: stringResource(Res.string.zman_none)

/** A length of time in its two largest units: "52 min", "3 h 5 min", "2 d", or where it [isShort] "3h 5m". */
@Composable
fun durationText(
    time: Duration,
    isShort: Boolean = false,
): String =
    time.toComponents { days, hours, minutes, _, _ ->
        val short = isShort && time >= 1.hours
        listOf(
            days to if (short) Res.string.time_days_short else Res.string.time_days,
            hours.toLong() to if (short) Res.string.time_hours_short else Res.string.time_hours,
            minutes.toLong() to if (short) Res.string.time_minutes_short else Res.string.time_minutes,
        ).dropWhile { (number, unit) -> number == 0L && unit != Res.string.time_minutes }
            .take(2)
            .filterIndexed { i, (number, _) -> i == 0 || number > 0 }
            .map { (number, unit) -> stringResource(unit, number.toString()) }
            .joinToString(" ")
    }

/** "in 26 min". */
@Composable
fun leftText(
    left: Duration,
    isShort: Boolean = false,
): String = stringResource(Res.string.time_left_in, durationText(left, isShort))

/** "26 min ago". */
@Composable
fun agoText(
    since: Duration,
    isShort: Boolean = false,
): String = goneText(Res.string.time_ago, since, isShort)

@Composable
private fun goneText(
    text: StringResource,
    since: Duration,
    isShort: Boolean,
): String {
    if (since < 1.minutes) return stringResource(Res.string.time_passed_now)
    return stringResource(text, durationText(since, isShort))
}

/** How far a [zman] is: "in 26 min", or once it has come "passed 26 min ago"; null without a time. */
@Composable
fun awayText(
    zman: ZmanFact,
    isShort: Boolean = false,
): String? =
    zman.away?.let {
        if (zman.state == ZmanState.AHEAD) leftText(it, isShort) else goneText(Res.string.time_passed_ago, it, isShort)
    }
