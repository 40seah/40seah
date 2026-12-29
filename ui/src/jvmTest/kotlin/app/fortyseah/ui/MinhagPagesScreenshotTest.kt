package app.fortyseah.ui

import androidx.compose.runtime.Composable
import app.fortyseah.design.res.increase
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.descriptionsOf
import app.fortyseah.screenkit.middleOf
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.textsOf
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.presetTitle
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.MinhagGroup
import kotlin.test.Test
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/** The pages a minhag is picked on, and what the app says before a switch. */
class MinhagPagesScreenshotTest : ScreenshotTests() {
    private val now = Instant.parse("2026-12-11T17:00:00Z")
    private val named = sampleModel(now)
    private val custom = sampleModel(now).withCustomOfHerOwn()
    private val customWaits =
        sampleModel(now).withCustomOfHerOwn().apply { settings.choosePreset(PresetId.CHASSIDISH) }

    private fun shown(
        card: Card,
        model: AppModel = named,
    ): @Composable () -> Unit = { SettingCard(card, model, NoPlatform) }

    /** Custom's own page is drawn in every window by [CustomListScreenshotTest]. */
    private val pages =
        mapOf(
            "front" to shown(CardKind.MINHAG),
            "front-custom" to shown(CardKind.MINHAG, custom),
            "group" to shown(Card.Minhagim(MinhagGroup.CHASSIDISH)),
            "based-on" to shown(CardKind.BASED_ON, custom),
            "changes" to shown(Card.MinhagChanges(PresetId.OVADIA_YOSEF)),
            "changes-times" to shown(Card.MinhagChanges(PresetId.CHABAD)),
        )

    /** Each page where a tap on the minhag beside it asks: "asks" says every line there is. */
    private val asks =
        mapOf(
            "asks" to (shown(Card.Minhagim(MinhagGroup.SEPHARDI), custom) to PresetId.OVADIA_YOSEF),
            "asks-named" to (shown(Card.Minhagim(MinhagGroup.SEPHARDI)) to PresetId.OVADIA_YOSEF),
            "asks-custom" to (shown(CardKind.MINHAG, customWaits) to PresetId.CUSTOM),
        )

    @Test
    fun everyPageIsWholeOrAScrollAwayInEveryWindow() = wholeInEveryWindow("minhag", pages)

    @Test
    fun thePopUpIsWholeOrAScrollAwayInEveryWindow() {
        val (page, minhag) = asks.getValue("asks")
        inEveryWindow("minhag", mapOf("asks" to page)) { name, window, fontScale, rtl, content ->
            val row = string(presetTitle(minhag))
            drawnWhole(name, window, rtl, fontScale, open = { it.tapText(row, 0) }, content = content)
        }
    }

    @Test
    fun everyPageAndThePopUpInLightAndDark() =
        inEveryLanguage { language, rtl ->
            (pages + ("custom" to shown(CardKind.CUSTOM, custom))).forEach { (name, page) ->
                lightAndDark("minhag-$name-$language", rtl, content = page)
            }
            asks.forEach { (name, asked) ->
                val (page, minhag) = asked
                val tap = middleOf(rtl, page) { string(presetTitle(minhag)) in textsOf(it) }
                lightAndDark("minhag-$name-$language", rtl, tap = tap, content = page)
            }
            val time = shown(Card.Zman(CalendarTime.CANDLE_LIGHTING.key), customWaits)
            val more = middleOf(rtl, time) { string(DesignRes.string.increase) in descriptionsOf(it) }
            lightAndDark("minhag-asks-time-$language", rtl, tap = more, content = time)
        }
}
