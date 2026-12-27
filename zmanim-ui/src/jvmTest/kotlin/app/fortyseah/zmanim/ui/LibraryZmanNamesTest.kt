package app.fortyseah.zmanim.ui

import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.string
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.ui.model.Zman
import app.fortyseah.zmanim.ui.model.title
import io.github.kdroidfilter.kosherkotlin.metadata.ZmanType
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals

/** The names of the times are texts of ours for Yiddish's sake; English and Hebrew are KosherKotlin's (ADR 0121). */
class LibraryZmanNamesTest : ScreenshotTests() {
    private val LuachZman.type: ZmanType
        get() =
            when (this) {
                LuachZman.DAWN -> ZmanType.ALOS
                LuachZman.MIDDAY -> ZmanType.CHATZOS_HAYOM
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
        LuachZman.entries.associate { it.type to it.title } +
            Zman.entries.mapNotNull { zman -> zman.type?.let { it to zman.title } }

    private fun namesAreTheLibrarys(
        language: String,
        library: (ZmanType) -> String,
    ) = inLanguage(language) { _, _ ->
        assertEquals(names.keys.associateWith(library), names.mapValues { string(it.value) })
    }

    /** "Midday" is ADR 0066's, for the library's "Halachic midday". */
    @Test
    fun englishNamesTheTimesAsTheLibraryDoesButForMidday() =
        namesAreTheLibrarys("en") { if (it == ZmanType.CHATZOS_HAYOM) "Midday" else it.friendlyNameEnglish }

    @Test
    fun hebrewNamesTheTimesAsTheLibraryDoes() = namesAreTheLibrarys("he") { it.friendlyNameHebrew }
}
