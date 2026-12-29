package app.fortyseah.luach.ui

import app.fortyseah.design.text.Words
import app.fortyseah.design.text.read
import app.fortyseah.design.text.zmanName
import app.fortyseah.luach.ui.text.OwnZmanNames
import app.fortyseah.luach.ui.text.ZMAN_NAMES
import app.fortyseah.luach.ui.text.ownZmanNames
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.composed
import app.fortyseah.zmanim.DayZman
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.allShitos
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.text.shitaText
import app.fortyseah.zmanim.ui.text.words
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class ZmanNamesTest : ScreenshotTests() {
    private val zmanim: List<DayZman> = LuachZman.entries + Zman.entries

    @Test
    fun everyZmanHasAnEnglishNameOfThisAppsOwn() = assertEquals(zmanim.map { it.title }.toSet(), ZMAN_NAMES.keys)

    @Test
    fun everyNameReadsTheSameWithNoScreenOpen() =
        inEveryLanguage { language, _ ->
            // One with a single shita never names it.
            val shitos = zmanim.map { it.allShitos }.filter { it.size > 1 }.flatten()
            val onScreen =
                composed { keep ->
                    OwnZmanNames {
                        keep(zmanim.map { zmanName(it.title) } + shitos.map { shitaText(it) })
                    }
                }
            val read =
                runBlocking {
                    (zmanim.map { Words(it.title) } + shitos.map { it.words }).map { it.read(ownZmanNames(language)) }
                }
            assertEquals(onScreen, read)
        }
}
