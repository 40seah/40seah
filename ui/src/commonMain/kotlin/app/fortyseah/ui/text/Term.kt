package app.fortyseah.ui.text

import androidx.compose.runtime.Composable
import app.fortyseah.design.parts.ExplainPage
import app.fortyseah.design.parts.Explanation
import app.fortyseah.design.parts.Glossary
import app.fortyseah.design.parts.termWords
import app.fortyseah.design.res.zman_candle_lighting
import app.fortyseah.design.res.zman_havdalah
import app.fortyseah.design.res.zman_nightfall
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.calendar_key_niddah
import app.fortyseah.ui.res.calendar_key_onah
import app.fortyseah.ui.res.calendar_key_seven_days
import app.fortyseah.ui.res.group_haflagah
import app.fortyseah.ui.res.group_mikvah_night
import app.fortyseah.ui.res.group_onah_beinonis
import app.fortyseah.ui.res.group_or_zarua
import app.fortyseah.ui.res.group_yom_hachodesh
import app.fortyseah.ui.res.reason_bedikah_onah
import app.fortyseah.ui.res.settings_kavua
import app.fortyseah.ui.res.settings_minhag
import app.fortyseah.ui.res.shailah_kind_spotting
import app.fortyseah.ui.res.status_permitted
import app.fortyseah.ui.res.status_separated
import app.fortyseah.ui.res.status_vestos_paused_birth
import app.fortyseah.ui.res.type_bedikah
import app.fortyseah.ui.res.type_hefsek
import app.fortyseah.ui.res.type_mikvah
import app.fortyseah.ui.res.type_shailah
import app.fortyseah.ui.res.type_sighting
import app.fortyseah.ui.settings.textNamed
import app.fortyseah.zmanim.ui.res.tab_zmanim
import app.fortyseah.zmanim.ui.res.zman_dawn
import app.fortyseah.zmanim.ui.res.zman_dawn_about
import app.fortyseah.zmanim.ui.res.zman_midday
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/**
 * A term the app explains when tapped, marked in text as `[words](key)`. Its title is the app's own text that names it
 * where there is one, else `term_title_<key>`; what it means is `term_<key>`.
 */
enum class Term(
    title: StringResource? = null,
    about: StringResource? = null,
) {
    NIDDAH(Res.string.calendar_key_niddah),
    SIGHTING(Res.string.type_sighting),
    APART(Res.string.status_separated),
    PERMITTED(Res.string.status_permitted),
    HEFSEK(Res.string.type_hefsek),
    SEVEN_CLEAN_DAYS(Res.string.calendar_key_seven_days),
    BEDIKAH(Res.string.type_bedikah),
    MIKVAH(Res.string.type_mikvah),
    MIKVAH_NIGHT(Res.string.group_mikvah_night),
    SHAILAH(Res.string.type_shailah),
    SPOTTING(Res.string.shailah_kind_spotting),
    RAV,
    ONAH(Res.string.calendar_key_onah),
    VESTOS,
    ONAH_BEINONIS(Res.string.group_onah_beinonis),
    HAFLAGAH(Res.string.group_haflagah),
    YOM_HACHODESH(Res.string.group_yom_hachodesh),
    VEST_KAVUA(Res.string.settings_kavua),
    OR_ZARUA(Res.string.group_or_zarua),
    BEDIKAH_ONAH(Res.string.reason_bedikah_onah),
    BEIN_HASHMASHOS,
    VESTOS_PAUSED(Res.string.status_vestos_paused_birth),
    ZMANIM(ZmanimRes.string.tab_zmanim),
    NIGHTFALL(DesignRes.string.zman_nightfall),
    CANDLE_LIGHTING(DesignRes.string.zman_candle_lighting),
    HAVDALAH(DesignRes.string.zman_havdalah),
    DAWN(ZmanimRes.string.zman_dawn, ZmanimRes.string.zman_dawn_about),
    MIDDAY(ZmanimRes.string.zman_midday),
    TISHA_BAV_POSTPONED,
    TAHARAS_HAMISHPACHA,
    MINHAG(Res.string.settings_minhag),
    FORTY_SEAH,
    ;

    val key = name.lowercase()
    val title = title ?: textNamed("term_title_$key")
    val about = about ?: textNamed("term_$key")

    /** The title on screen: the words its text marks as this term, if it marks it, starting with a capital. */
    val shownTitle: String
        @Composable get() = stringResource(title).let { termWords(it, key) ?: it }.replaceFirstChar { it.titlecase() }

    val page get() = ExplainPage(key) { Explanation(shownTitle, stringResource(about)) }

    companion object {
        /** 40seah's terms, for the app's [app.fortyseah.design.parts.Explained]. */
        val glossary = Glossary { key -> entries.firstOrNull { it.key == key }?.page }
    }
}

/** The terms in the order of their titles in the language on screen, for the Terms list. */
@Composable
fun termsByTitle(): List<Pair<Term, String>> =
    Term.entries.map { it to it.shownTitle }.sortedBy { it.second.lowercase() }
