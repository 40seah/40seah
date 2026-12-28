package app.fortyseah.luach.ui.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLocale
import app.fortyseah.design.text.ENGLISH
import app.fortyseah.design.text.LocalZmanNames
import app.fortyseah.design.text.appLanguageOf
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.zmanName
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.sun_always_dark
import app.fortyseah.luach.ui.res.sun_ask_rav
import app.fortyseah.luach.ui.res.sun_never_dark
import app.fortyseah.luach.ui.res.sun_never_rises
import app.fortyseah.luach.ui.res.sun_never_sets
import app.fortyseah.luach.ui.res.sun_no_time
import app.fortyseah.luach.ui.res.sun_stays_high
import app.fortyseah.luach.ui.res.time_left_days
import app.fortyseah.luach.ui.res.time_left_hours
import app.fortyseah.luach.ui.res.time_left_minutes
import app.fortyseah.places.Place
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.SunKind
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ui.model.ZmanimDay
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.res.shita_13_5_minutes_before_7_083_degrees
import app.fortyseah.zmanim.ui.res.shita_16_1_degrees_to_7_083_degrees
import app.fortyseah.zmanim.ui.res.shita_16_1_degrees_to_sunset
import app.fortyseah.zmanim.ui.res.shita_2_hours_before_midday
import app.fortyseah.zmanim.ui.res.shita_3_hours_before_midday
import app.fortyseah.zmanim.ui.res.shita_after_midday
import app.fortyseah.zmanim.ui.res.shita_only_stricter
import app.fortyseah.zmanim.ui.res.shita_seasonal_minutes
import app.fortyseah.zmanim.ui.res.zmanim_before_sunset
import app.fortyseah.zmanim.ui.res.zmanim_rule_degrees
import app.fortyseah.zmanim.ui.res.zmanim_rule_minutes
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Instant
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/**
 * What this app calls each zman in English, as luchos do; the one place these names are written. In Hebrew and Yiddish
 * the shared texts already have them (ADR 0132).
 */
internal val ENGLISH_ZMAN_NAMES: Map<StringResource, String> =
    mapOf(
        LuachZman.DAWN.title to "Alos hashachar",
        LuachZman.MISHEYAKIR.title to "Misheyakir",
        Zman.SUNRISE.title to "Netz hachamah",
        LuachZman.LATEST_SHEMA.title to "Sof zman Krias Shema",
        LuachZman.LATEST_SHACHARIS.title to "Sof zman tefillah",
        LuachZman.LATEST_EATING_CHAMETZ.title to "Sof zman achilas chametz",
        LuachZman.LATEST_BURNING_CHAMETZ.title to "Sof zman biur chametz",
        LuachZman.MIDDAY.title to "Chatzos",
        LuachZman.MINCHA_GEDOLAH.title to "Mincha gedolah",
        LuachZman.MINCHA_KETANAH.title to "Mincha ketanah",
        LuachZman.PLAG_HAMINCHA.title to "Plag hamincha",
        Zman.CANDLE_LIGHTING.title to "Hadlakas neiros",
        Zman.SUNSET.title to "Shkiah",
        LuachZman.RABBEINU_TAM_BEIN_HASHMASHOS.title to "Bein hashmashos of Rabbeinu Tam",
        Zman.NIGHTFALL.title to "Tzeis hakochavim",
        Zman.HAVDALAH.title to "Havdalah",
        LuachZman.MIDNIGHT.title to "Chatzos halaylah",
        LuachZman.EARLIEST_KIDDUSH_LEVANA.title to "Kiddush Levana begins",
        LuachZman.LATEST_KIDDUSH_LEVANA.title to "Kiddush Levana ends",
    )

/** How a zman is found, in the same English. */
private val ENGLISH_DETAILS: Map<StringResource, String> =
    mapOf(
        ZmanimRes.string.zmanim_before_sunset to "%1\$s before shkiah",
        ZmanimRes.string.zmanim_rule_minutes to "%1\$s after shkiah",
        ZmanimRes.string.shita_after_midday to "%1\$s after chatzos",
        ZmanimRes.string.shita_seasonal_minutes to "%1\$s minutes zmaniyos",
        ZmanimRes.string.shita_only_stricter to "Only l’chumra",
        ZmanimRes.string.shita_16_1_degrees_to_sunset to "From alos at 16.1° to shkiah",
        ZmanimRes.string.shita_16_1_degrees_to_7_083_degrees to "From alos at 16.1° to tzeis at 7.083°",
        ZmanimRes.string.shita_3_hours_before_midday to "3 hours before chatzos",
        ZmanimRes.string.shita_2_hours_before_midday to "2 hours before chatzos",
        ZmanimRes.string.shita_13_5_minutes_before_7_083_degrees to "13.5 minutes before tzeis at 7.083°",
    )

/** Degrees alone, as the other rows have them: this app's names already say which of the two twilights it is. */
private val PLAIN_DEGREES = mapOf(ZmanimRes.string.zmanim_rule_degrees to "%1\$s")

/** Draws [content] with this app's words for the zmanim in the language on screen. */
@Composable
internal fun OwnZmanNames(content: @Composable () -> Unit) {
    val english = appLanguageOf(LocalLocale.current.language) == ENGLISH
    val words = PLAIN_DEGREES + if (english) ENGLISH_ZMAN_NAMES + ENGLISH_DETAILS else emptyMap()
    CompositionLocalProvider(LocalZmanNames provides words, content)
}

/** The quiet line over the times of a [day] on which the sun does something of its own; null on an ordinary one. */
@Composable
internal fun sunLine(day: ZmanimDay): String? =
    when (day.sun) {
        null, SunKind.ORDINARY -> {
            null
        }

        // Of tzeis and havdalah, one that is at midnight is not found by its measure; the sun may still reach the other.
        SunKind.NEVER_DARK -> {
            day.rows
                .firstOrNull { it.how == null && (it.title == Zman.NIGHTFALL.title || it.title == Zman.HAVDALAH.title) }
                ?.let { stringResource(Res.string.sun_never_dark, zmanName(it.title)) }
        }

        else -> {
            stringResource(Res.string.sun_ask_rav, noTimeText(day.sun))
        }
    }

/** Why a day on which the sun does [sun] does not have one of the times. */
@Composable
private fun noTimeText(sun: SunKind?): String =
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
internal fun timeNote(
    at: Instant?,
    date: LocalDate,
    place: Place,
    sun: SunKind?,
): String? = if (at == null) noTimeText(sun) else place.dateOf(at).takeIf { it != date }?.let { shortDateText(it) }

/** How long is left, in its two largest units: "52 min", "3 h 5 min", "2 d 4 h". */
@Composable
internal fun timeLeftText(left: Duration): String =
    left.toComponents { days, hours, minutes, _, _ ->
        when {
            days > 0 -> stringResource(Res.string.time_left_days, days.toString(), hours.toString())
            hours > 0 -> stringResource(Res.string.time_left_hours, hours.toString(), minutes.toString())
            else -> stringResource(Res.string.time_left_minutes, minutes.toString())
        }
    }
