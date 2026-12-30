package app.fortyseah.luach.ui.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.withCompositionLocal
import androidx.compose.ui.platform.LocalLocale
import app.fortyseah.design.text.ENGLISH
import app.fortyseah.design.text.LocalZmanNames
import app.fortyseah.design.text.appLanguageOf
import app.fortyseah.design.text.zmanName
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.sun_ask_rav
import app.fortyseah.luach.ui.res.sun_never_dark
import app.fortyseah.luach.ui.res.zman_short_bein_hashmashos
import app.fortyseah.luach.ui.res.zman_short_dawn
import app.fortyseah.luach.ui.res.zman_short_mincha_gedolah
import app.fortyseah.luach.ui.res.zman_short_mincha_ketanah
import app.fortyseah.luach.ui.res.zman_short_nightfall
import app.fortyseah.luach.ui.res.zman_short_plag
import app.fortyseah.luach.ui.res.zman_short_shacharis
import app.fortyseah.luach.ui.res.zman_short_shema
import app.fortyseah.luach.ui.res.zman_short_sunrise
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
import app.fortyseah.zmanim.ui.res.zman_dawn_about
import app.fortyseah.zmanim.ui.res.zman_earliest_kiddush_levana_about
import app.fortyseah.zmanim.ui.res.zman_latest_kiddush_levana_about
import app.fortyseah.zmanim.ui.res.zman_mincha_gedolah_about
import app.fortyseah.zmanim.ui.res.zman_rabbeinu_tam_bein_hashmashos_about
import app.fortyseah.zmanim.ui.res.zmanim_before_sunset
import app.fortyseah.zmanim.ui.res.zmanim_rule_degrees
import app.fortyseah.zmanim.ui.res.zmanim_rule_minutes
import app.fortyseah.zmanim.ui.text.noTimeText
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** What this app calls a zman. */
internal class ZmanName(
    /** In English, as luchos do. In Hebrew and Yiddish the shared texts already have the name (ADR 0132). */
    val english: String,
    /** A shorter form for a tile, in every language; null where the name is short enough. */
    val short: StringResource? = null,
)

/** This app's names of the zmanim, by the shared text each stands in for: the one place they are written. */
internal val ZMAN_NAMES: Map<StringResource, ZmanName> =
    mapOf(
        LuachZman.DAWN.title to ZmanName("Alos hashachar", Res.string.zman_short_dawn),
        LuachZman.MISHEYAKIR.title to ZmanName("Misheyakir"),
        Zman.SUNRISE.title to ZmanName("Netz hachamah", Res.string.zman_short_sunrise),
        LuachZman.LATEST_SHEMA.title to ZmanName("Sof zman Krias Shema", Res.string.zman_short_shema),
        LuachZman.LATEST_SHACHARIS.title to ZmanName("Sof zman tefillah", Res.string.zman_short_shacharis),
        LuachZman.LATEST_EATING_CHAMETZ.title to ZmanName("Sof zman achilas chametz"),
        LuachZman.LATEST_BURNING_CHAMETZ.title to ZmanName("Sof zman biur chametz"),
        LuachZman.MIDDAY.title to ZmanName("Chatzos"),
        LuachZman.MINCHA_GEDOLAH.title to ZmanName("Mincha gedolah", Res.string.zman_short_mincha_gedolah),
        LuachZman.MINCHA_KETANAH.title to ZmanName("Mincha ketanah", Res.string.zman_short_mincha_ketanah),
        LuachZman.PLAG_HAMINCHA.title to ZmanName("Plag hamincha", Res.string.zman_short_plag),
        Zman.CANDLE_LIGHTING.title to ZmanName("Hadlakas neiros"),
        Zman.SUNSET.title to ZmanName("Shkiah"),
        LuachZman.RABBEINU_TAM_BEIN_HASHMASHOS.title to
            ZmanName("Bein hashmashos of Rabbeinu Tam", Res.string.zman_short_bein_hashmashos),
        Zman.NIGHTFALL.title to ZmanName("Tzeis hakochavim", Res.string.zman_short_nightfall),
        Zman.HAVDALAH.title to ZmanName("Havdalah"),
        LuachZman.MIDNIGHT.title to ZmanName("Chatzos halaylah"),
        LuachZman.EARLIEST_KIDDUSH_LEVANA.title to ZmanName("Kiddush Levana begins"),
        LuachZman.LATEST_KIDDUSH_LEVANA.title to ZmanName("Kiddush Levana ends"),
    )

/** What a zman is and how it is found, in the same English. */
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
        ZmanimRes.string.zman_dawn_about to "When the first light shows in the east, before netz.",
        ZmanimRes.string.zman_mincha_gedolah_about to "The first time for Mincha, half an hour after chatzos.",
        ZmanimRes.string.zman_rabbeinu_tam_bein_hashmashos_about to
            "When bein hashmashos begins by Rabbeinu Tam, well after shkiah.",
        ZmanimRes.string.zman_earliest_kiddush_levana_about to
            "Seven or three days after the molad, or at tzeis when that is by day. Shown only on the day it falls.",
        ZmanimRes.string.zman_latest_kiddush_levana_about to
            "About the middle of the month, or at alos when that is by day. Shown only on the day it falls.",
    )

/** Degrees alone, as the other rows have them: this app's names already say which of the two twilights it is. */
private val PLAIN_DEGREES = mapOf(ZmanimRes.string.zmanim_rule_degrees to "%1\$s")

/** Draws [content], or reads what it gives, with this app's words for the zmanim in the language on screen. */
@Composable
internal fun <T> OwnZmanNames(content: @Composable () -> T): T =
    withCompositionLocal(LocalZmanNames provides ownZmanNames(LocalLocale.current.language), content)

/** This app's words for the zmanim in the [language] of a code, current or old. */
internal fun ownZmanNames(language: String): Map<StringResource, String> =
    if (appLanguageOf(language) == ENGLISH) ENGLISH_WORDS else PLAIN_DEGREES

private val ENGLISH_WORDS = PLAIN_DEGREES + ZMAN_NAMES.mapValues { it.value.english } + ENGLISH_DETAILS

/** The name of the zman [title] is the shared text of, in its short form if it has one. */
@Composable
internal fun shortZmanName(title: StringResource): String =
    ZMAN_NAMES[title]?.short?.let { stringResource(it) } ?: zmanName(title)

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
