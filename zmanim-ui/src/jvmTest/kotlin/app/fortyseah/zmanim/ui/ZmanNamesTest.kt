package app.fortyseah.zmanim.ui

import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.composed
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.ui.model.Zman
import app.fortyseah.zmanim.ui.model.title
import io.github.kdroidfilter.kosherkotlin.metadata.ZmanType
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.test.Test
import kotlin.test.assertEquals

/** The names of the times are texts of ours for Yiddish's sake; English and Hebrew are KosherKotlin's (ADR 0121). */
class ZmanNamesTest : ScreenshotTests() {
    /** Not here: Havdalah, which the library has no name for. */
    private val names: Map<StringResource, ZmanType> =
        mapOf(
            LuachZman.DAWN.title to ZmanType.ALOS,
            Zman.SUNRISE.title to ZmanType.HANAITZ,
            LuachZman.MIDDAY.title to ZmanType.CHATZOS_HAYOM,
            Zman.SUNSET.title to ZmanType.SHKIAH,
            Zman.NIGHTFALL.title to ZmanType.TZAIS,
            Zman.CANDLE_LIGHTING.title to ZmanType.CANDLE_LIGHTING,
        )

    @Test
    fun englishAndHebrewNameTheTimesAsTheLibraryDoes() {
        inLanguage("en") { _, _ ->
            // "Midday" is ADR 0066's, for the library's "Halachic midday".
            names.filterValues { it != ZmanType.CHATZOS_HAYOM }.forEach { (ours, library) ->
                assertEquals(library.friendlyNameEnglish, composed { it(stringResource(ours)) })
            }
        }
        inLanguage("he") { _, _ ->
            names.forEach { (ours, library) ->
                assertEquals(library.friendlyNameHebrew, composed { it(stringResource(ours)) })
            }
        }
    }
}
