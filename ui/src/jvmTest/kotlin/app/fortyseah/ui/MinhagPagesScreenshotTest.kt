package app.fortyseah.ui

import androidx.compose.runtime.Composable
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.middleOf
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.textsOf
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.presetTitle
import app.fortyseah.zmanim.MinhagGroup
import kotlin.test.Test
import kotlin.time.Instant

/** The pages a minhag is picked on, and what the app says before a switch. */
class MinhagPagesScreenshotTest : ScreenshotTests() {
    private val now = Instant.parse("2026-12-11T17:00:00Z")
    private val named = sampleModel(now)
    private val custom = sampleModel(now).withCustomOfHerOwn()

    private fun shown(
        card: Card,
        model: AppModel = named,
    ): @Composable () -> Unit = { SettingCard(card, model, NoPlatform) }

    private val pages =
        mapOf(
            "front" to shown(CardKind.MINHAG),
            "front-custom" to shown(CardKind.MINHAG, custom),
            "group" to shown(Card.Minhagim(MinhagGroup.CHASSIDISH)),
            "based-on" to shown(CardKind.BASED_ON, custom),
            "custom" to shown(CardKind.CUSTOM, custom),
            "changes" to shown(Card.MinhagChanges(PresetId.OVADIA_YOSEF)),
        )

    /** The page where a tap on R. Ovadia Yosef asks with every line there is: a time she loses and rules kept. */
    private val asks = shown(Card.Minhagim(MinhagGroup.SEPHARDI), custom)

    private fun ovadia() = string(presetTitle(PresetId.OVADIA_YOSEF))

    @Test
    fun everyPageIsWholeOrAScrollAwayInEveryWindow() = wholeInEveryWindow("minhag", pages)

    @Test
    fun thePopUpIsWholeOrAScrollAwayInEveryWindow() =
        inEveryWindow("minhag", mapOf("asks" to asks)) { name, window, fontScale, rtl, page ->
            drawnWhole(name, window, rtl, fontScale, open = { it.tapText(ovadia(), 0) }, content = page)
        }

    @Test
    fun everyPageAndThePopUpInLightAndDark() =
        inEveryLanguage { language, rtl ->
            pages.forEach { (name, page) -> lightAndDark("minhag-$name-$language", rtl, content = page) }
            val tap = middleOf(rtl, asks) { ovadia() in textsOf(it) }
            lightAndDark("minhag-asks-$language", rtl, tap = tap, content = asks)
        }
}
