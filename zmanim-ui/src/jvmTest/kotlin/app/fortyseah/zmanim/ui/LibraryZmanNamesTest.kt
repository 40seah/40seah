package app.fortyseah.zmanim.ui

import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.string
import app.fortyseah.zmanim.Authority
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Measure
import app.fortyseah.zmanim.TZEIS_SHITOS
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.library
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.text.authorityText
import app.fortyseah.zmanim.ui.text.measureText
import app.fortyseah.zmanim.ui.text.shitaText
import io.github.kdroidfilter.kosherkotlin.metadata.ZmanAuthority
import io.github.kdroidfilter.kosherkotlin.metadata.ZmanType
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The names of the times are texts of ours for Yiddish's sake; English and Hebrew are KosherKotlin's. */
class LibraryZmanNamesTest : ScreenshotTests() {
    /** Null for Rabbeinu Tam's bein hashmashos, which has the owner's name for it. */
    private val LuachZman.type: ZmanType?
        get() =
            when (this) {
                LuachZman.DAWN -> ZmanType.ALOS
                LuachZman.MISHEYAKIR -> ZmanType.MISHEYAKIR
                LuachZman.LATEST_SHEMA -> ZmanType.SOF_ZMAN_KRIAS_SHEMA
                LuachZman.LATEST_SHACHARIS -> ZmanType.SOF_ZMAN_TEFILLAH
                LuachZman.LATEST_EATING_CHAMETZ -> ZmanType.SOF_ZMAN_ACHILAS_CHAMETZ
                LuachZman.LATEST_BURNING_CHAMETZ -> ZmanType.SOF_ZMAN_BIUR_CHAMETZ
                LuachZman.MIDDAY -> ZmanType.CHATZOS_HAYOM
                LuachZman.MINCHA_GEDOLAH -> ZmanType.MINCHA_GEDOLAH
                LuachZman.MINCHA_KETANAH -> ZmanType.MINCHA_KETANAH
                LuachZman.PLAG_HAMINCHA -> ZmanType.PLAG_HAMINCHA
                LuachZman.RABBEINU_TAM_BEIN_HASHMASHOS -> null
                LuachZman.MIDNIGHT -> ZmanType.CHATZOS_HALAYLAH
                LuachZman.EARLIEST_KIDDUSH_LEVANA -> ZmanType.EARLIEST_KIDDUSH_LEVANA
                LuachZman.LATEST_KIDDUSH_LEVANA -> ZmanType.SOF_ZMAN_KIDDUSH_LEVANA
            }

    /** Null for Havdalah, which the library has no name for. */
    private val Zman.type: ZmanType?
        get() =
            when (this) {
                Zman.SUNRISE -> ZmanType.HANAITZ
                Zman.CANDLE_LIGHTING -> ZmanType.CANDLE_LIGHTING
                Zman.SUNSET -> ZmanType.SHKIAH
                Zman.NIGHTFALL -> ZmanType.TZAIS
                Zman.HAVDALAH -> null
            }

    private val names: Map<ZmanType, StringResource> =
        (LuachZman.entries.map { it.type to it.title } + Zman.entries.map { it.type to it.title })
            .mapNotNull { (type, title) -> type?.let { it to title } }
            .toMap()

    private fun namesAreTheLibrarys(
        language: String,
        library: (ZmanType) -> String,
    ) = inLanguage(language) { _, _ ->
        assertEquals(names.keys.associateWith(library), names.mapValues { string(it.value) })
    }

    @Test
    fun englishNamesTheTimesAsTheLibraryDoes() = namesAreTheLibrarys("en") { it.friendlyNameEnglish }

    @Test
    fun hebrewNamesTheTimesAsTheLibraryDoes() =
        // The library's own reads "(משיכיר)טלית ותפילין הכי מוקדם", its brackets misplaced.
        namesAreTheLibrarys("he") { if (it == ZmanType.MISHEYAKIR) "משיכיר" else it.friendlyNameHebrew }

    @Test
    fun englishNamesThoseWhoseShitosTheyAreAsTheLibraryDoes() =
        inLanguage("en") { _, _ ->
            val library =
                mapOf(
                    Authority.BAAL_HATANYA to ZmanAuthority.Strings.BAAL_HATANYA,
                    Authority.ATERET_TORAH to ZmanAuthority.Strings.ATERET_TORAH,
                    Authority.AHAVAT_SHALOM to ZmanAuthority.Strings.AHAVAT_SHALOM,
                    Authority.OHR_HACHAIM to ZmanAuthority.Strings.OHR_HACHAIM,
                )
            // "Gra" is ours, as luchos have it.
            assertEquals(Authority.entries - Authority.GRA, library.keys.toList())
            composed<Unit> { keep ->
                library.forEach { (authority, name) ->
                    assertEquals(name.replace('\'', '’'), authorityText(authority))
                }
                val feinstein = measureText(Measure.ByFixedMidday(Measure.By(Authority.GRA)))
                assertTrue(feinstein.endsWith(ZmanAuthority.Strings.FEINSTEIN), feinstein)
                keep(Unit)
            }
        }

    @Test
    fun noTwoShitosOfAZmanReadTheSame() =
        inEveryLanguage { suffix, _ ->
            composed<Unit> { keep ->
                // One with a single shita never names it.
                (LuachZman.entries.map { it.library }.filter { it.all.size > 1 } + TZEIS_SHITOS).forEach { list ->
                    val texts = list.all.map { shitaText(it) }
                    assertEquals(texts.distinct(), texts, suffix)
                }
                keep(Unit)
            }
        }
}
