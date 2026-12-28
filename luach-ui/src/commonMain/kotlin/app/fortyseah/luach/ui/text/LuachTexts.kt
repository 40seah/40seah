package app.fortyseah.luach.ui.text

import androidx.compose.runtime.Composable
import app.fortyseah.design.text.ENGLISH
import app.fortyseah.design.text.appLanguageOf
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.sun_always_dark
import app.fortyseah.luach.ui.res.sun_ask_rav
import app.fortyseah.luach.ui.res.sun_never_dark
import app.fortyseah.luach.ui.res.sun_never_rises
import app.fortyseah.luach.ui.res.sun_never_sets
import app.fortyseah.luach.ui.res.sun_stays_high
import app.fortyseah.luach.ui.res.time_left_days
import app.fortyseah.luach.ui.res.time_left_hours
import app.fortyseah.luach.ui.res.time_left_minutes
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.SunKind
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ui.model.title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration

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

/** The names to give the zmanim in the app's [language]. */
internal fun ownZmanNames(language: String): Map<StringResource, String> =
    if (appLanguageOf(language) == ENGLISH) ENGLISH_ZMAN_NAMES else emptyMap()

/** The quiet line over the times of a day on which the sun does something of its own; null on an ordinary day. */
@Composable
internal fun sunLine(sun: SunKind?): String? =
    when (sun) {
        null, SunKind.ORDINARY -> null
        SunKind.NEVER_DARK -> stringResource(Res.string.sun_never_dark)
        else -> stringResource(Res.string.sun_ask_rav, noTimeText(sun))
    }

/** Why a day on which the sun does [sun] does not have one of the times. */
@Composable
internal fun noTimeText(sun: SunKind?): String =
    stringResource(
        when (sun) {
            null, SunKind.ORDINARY, SunKind.NEVER_DARK -> Res.string.sun_stays_high
            SunKind.NEVER_SETS -> Res.string.sun_never_sets
            SunKind.NEVER_RISES -> Res.string.sun_never_rises
            SunKind.ALWAYS_DARK -> Res.string.sun_always_dark
        },
    )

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
