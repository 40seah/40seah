package app.fortyseah.zmanim.ui

import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.string
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ui.model.title
import io.github.kdroidfilter.kosherkotlin.metadata.ZmanType
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals

/** The names of the times are texts of ours for Yiddish's sake; English and Hebrew are KosherKotlin's (ADR 0121). */
class LibraryZmanNamesTest : ScreenshotTests() {
    /** Null for Rabbeinu Tam's bein hashmashos, which ADR 0066 names. */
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
}
