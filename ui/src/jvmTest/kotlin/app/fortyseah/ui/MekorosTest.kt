package app.fortyseah.ui

import androidx.compose.runtime.Composable
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.RuleGroup
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.descriptionsOf
import app.fortyseah.screenkit.headingsDrawn
import app.fortyseah.screenkit.middle
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapAt
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.topmost
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.ui.model.psakim
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.mekoros_as
import app.fortyseah.ui.res.mekoros_moot
import app.fortyseah.ui.res.mekoros_other
import app.fortyseah.ui.res.mekoros_source
import app.fortyseah.ui.res.mekoros_what
import app.fortyseah.ui.res.mekoros_yours
import app.fortyseah.ui.res.rav_changed
import app.fortyseah.ui.res.settings_custom
import app.fortyseah.ui.res.settings_sources
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.groupTitle
import app.fortyseah.ui.settings.mekorosText
import app.fortyseah.ui.settings.optionLabel
import app.fortyseah.ui.settings.presetTitle
import app.fortyseah.ui.settings.ruleTitle
import app.fortyseah.ui.settings.shortOptionLabel
import app.fortyseah.ui.settings.shortRuleTitle
import app.fortyseah.ui.settings.textNamed
import app.fortyseah.zmanim.MinhagGroup
import app.fortyseah.zmanim.ui.text.title
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Help, Mekoros: who holds what is as the presets have it, and every halacha is a few taps away. */
class MekorosTest : ScreenshotTests() {
    private val model = sampleModel(Instant.parse("2026-12-11T17:00:00Z"))
    private val duringTheOnah = Card.Halacha("vestos.during-the-onah")
    private val rule = Card.Rule(duringTheOnah.key)

    /** One where a value of R. Mordechai Eliyahu's is decided by another rule, so that he has no source on it. */
    private val afterABirth = Card.Halacha("vestos.kavua-within-24-months")

    /** One with no other opinions. */
    private val undisputed = Card.Halacha("vestos.vest-kavua")

    /** The one with the longest name. */
    private val longest = Card.Halacha(SettingsCodec.rules.maxBy { string(ruleTitle(it.key)).length }.key)

    @Test
    fun everyMinhagIsUnderItsOwnRulingOnce() =
        SettingsCodec.rules.forEach { rule ->
            val psakim = psakim(rule, Presets.of(PresetId.CHABAD))
            assertEquals(PresetId.bases.sorted(), psakim.flatMap { it.holders }.map { it.preset }.sorted(), rule.key)
            psakim.forEach { psak ->
                psak.holders.forEach { assertEquals(rule.value(Presets.of(it.preset)), psak.option, rule.key) }
            }
            assertEquals(rule.value(Presets.of(PresetId.CHABAD)), psakim.single { it.isHers }.option, rule.key)
        }

    @Test
    fun aValueOfHersNoMinhagHasIsStillShown() {
        val kavua = SettingsCodec.rule(undisputed.key)
        val (option, holders) = psakim(kavua, kavua.with(Presets.custom(), "kavua-not-kept")).single { it.isHers }
        assertEquals("kavua-not-kept", option)
        assertEquals(emptyList(), holders)
        model.settings.choosePreset(PresetId.CUSTOM)
        assertTrue(model.settings.setRule(kavua.key, option))
        model.assertShown(
            listOf(string(Res.string.mekoros_yours, string(optionLabel(option))), string(Res.string.settings_custom)),
            undisputed,
        )
        lightAndDark("mekoros-custom") { SettingCard(undisputed, model, NoPlatform) }
    }

    @Test
    fun aRulingHerRavAnsweredIsHersAndSaysSoBesideTheMinhagimThatHoldIt() {
        val rule = checkNotNull(SettingsCodec.ruleFor(RavQuestion.SIGHTING_AFTER_SUNSET))
        model.settings.choosePreset(PresetId.SHULCHAN_ARUCH)
        val answer = rule.options.first { it != rule.value(model.settings.halachic()) }
        model.settings.answerRav(RavQuestion.SIGHTING_AFTER_SUNSET, answer)
        val hers = psakim(rule, model.settings.halachic()).single { it.isHers }
        assertEquals(answer, hers.option)
        assertTrue(hers.holders.isNotEmpty())
        model.assertShown(listOf(string(Res.string.rav_changed)), Card.Halacha(rule.key))
        lightAndDark("mekoros-answered") { SettingCard(Card.Halacha(rule.key), model, NoPlatform) }
    }

    @Test
    fun aValueThatAnotherRuleDecidesIsNotCalledTheMinhagsRuling() {
        val minhag = Card.MekorosMinhag(PresetId.MORDECHAI_ELIYAHU)
        listOf(afterABirth, minhag).forEach { model.assertShown(listOf(string(Res.string.mekoros_moot)), it) }
        assertTrue(string(Res.string.mekoros_moot) !in model.textsOn(duringTheOnah))
        inEveryLanguage { language, rtl ->
            lightAndDark("mekoros-moot-$language", rtl) { SettingCard(afterABirth, model, NoPlatform) }
            lightAndDark("mekoros-moot-minhag-$language", rtl, height = 3 * TestWindow.PHONE.height) {
                SettingCard(minhag, model, NoPlatform)
            }
        }
    }

    @Test
    fun aSourceOpensUnderItsMinhagAndOneWithNoSourceDoesNotFold() =
        drawingApp(model) {
            model.pages.open(afterABirth)
            render()
            val holders =
                psakim(SettingsCodec.rule(afterABirth.key), model.settings.halachic()).flatMap { it.holders }
            val ruled = holders.count { it.ruledBy != null }
            assertTrue(ruled < holders.size)
            assertEquals(ruled, texts().count { it == string(Res.string.mekoros_source) })
            val source = string(checkNotNull(mekorosText(afterABirth.key, PresetId.OVADIA_YOSEF.key)))
            assertTrue(source !in texts())
            tap(string(presetTitle(PresetId.OVADIA_YOSEF)))
            assertTrue(source in texts())
        }

    @Test
    fun aRulingAMinhagTakesFromItsRootSaysSo() =
        model.assertShown(
            listOf(string(Res.string.mekoros_as, string(presetTitle(PresetId.GENERAL_ASHKENAZI)))),
            duringTheOnah,
        )

    @Test
    fun aHalachaWithNoOtherOpinionsHasNoHeadingForThem() {
        val disputed = headingsDrawn { SettingCard(duringTheOnah, model, NoPlatform) }
        assertTrue(string(Res.string.mekoros_other) in disputed)
        val rulings =
            psakim(SettingsCodec.rule(undisputed.key), model.settings.halachic()).map {
                val label = string(optionLabel(it.option))
                if (it.isHers) string(Res.string.mekoros_yours, label) else label
            }
        assertEquals(
            listOf(string(undisputed.title), string(Res.string.mekoros_what)) + rulings,
            headingsDrawn { SettingCard(undisputed, model, NoPlatform) },
        )
    }

    @Test
    fun everyHalachaIsReachedFromTheFrontPageBothWays() {
        model.assertShown(
            (MinhagGroup.entries.map { it.title } + RuleGroup.entries.map(::groupTitle)).map { string(it) },
            CardKind.SOURCES,
        )
        MinhagGroup.entries.forEach { group ->
            val minhagim = PresetId.under(group)
            model.assertShown(minhagim.map { string(presetTitle(it)) }, Card.MekorosGroup(group))
        }
        PresetId.bases.forEach { preset ->
            val settings = Presets.of(preset)
            val rules = SettingsCodec.rules.map { shortRuleTitle(it.key) }
            val values =
                SettingsCodec.rules
                    .filter { Presets.table.ruledBy(it, preset) != null }
                    .map { shortOptionLabel(it.value(settings)) }
            val follows = textNamed("mekoros_minhag_${preset.key}")
            val shown = rules + values + follows + RuleGroup.entries.map(::groupTitle)
            model.assertShown(shown.map { string(it) }, Card.MekorosMinhag(preset))
        }
        RuleGroup.entries.forEach { topic ->
            val rules = SettingsCodec.rules.filter { it.group == topic }
            model.assertShown(rules.map { string(shortRuleTitle(it.key)) }, Card.MekorosTopic(topic))
        }
        val halacha = SettingsCodec.rules.first { it.group == RuleGroup.entries.first() }.key
        listOf(
            listOf(MinhagGroup.SEPHARDI.title, presetTitle(PresetId.OVADIA_YOSEF), shortRuleTitle(halacha)),
            listOf(groupTitle(RuleGroup.entries.first()), shortRuleTitle(halacha)),
        ).forEach { way ->
            drawingApp(model) {
                model.pages.open(CardKind.SOURCES)
                render()
                way.forEach { tap(string(it)) }
                assertEquals(Page.Setting(Card.Halacha(halacha)), model.pages.stack.last())
                repeat(way.size + 1) { goBack() }
            }
        }
    }

    @Test
    fun everyRuleLeadsToItsOwnHalachaUnderCustomAndFromTheSearch() =
        SettingsCodec.rules.forEach { rule ->
            listOf(Card.Rule(rule.key), Card.SearchedRule(rule.key)).forEach {
                assertEquals(Card.Halacha(rule.key), it.mekoros)
            }
        }

    @Test
    fun onlyPagesWithSourcesHaveAQuestionMark() {
        model.settings.choosePreset(PresetId.CUSTOM)
        val group = Card.Minhagim(MinhagGroup.SEPHARDI)
        val withOne =
            listOf(
                CardKind.MINHAG,
                group,
                CardKind.CUSTOM,
                CardKind.BASED_ON,
                Card.SearchedRule(duringTheOnah.key),
                rule,
            )
        val without = listOf(CardKind.SOURCES, CardKind.HOW_TO, CardKind.BEDIKOS, duringTheOnah)
        val mark = string(Res.string.settings_sources)
        (withOne + without).forEach { card ->
            val icons = nodesDrawn(content = { SettingCard(card, model, NoPlatform) }, read = ::descriptionsOf)
            assertEquals(card in withOne, mark in icons, "$card")
        }
    }

    /** One of each kind of page, and a rule's under Custom for its question mark. */
    private val pages =
        mapOf(
            "front" to CardKind.SOURCES,
            "group" to Card.MekorosGroup(MinhagGroup.SEPHARDI),
            "minhag" to Card.MekorosMinhag(PresetId.OVADIA_YOSEF),
            "topic" to Card.MekorosTopic(RuleGroup.ONAH_BEINONIS),
            "halacha" to duringTheOnah,
            "longest" to longest,
            "rule" to rule,
        ).mapValues { (_, card) -> @Composable { SettingCard(card, model, NoPlatform) } }

    @Test
    fun everyPageIsWholeOrAScrollAwayInEveryWindow() = wholeInEveryWindow("mekoros", pages)

    @Test
    fun everyPageInLightAndDark() =
        inEveryLanguage { language, rtl ->
            pages.forEach { (name, page) -> lightAndDark("mekoros-$name-$language", rtl, content = page) }
            val (fullest, minhag) =
                SettingsCodec.rules
                    .flatMap { rule -> PresetId.bases.map { rule.key to it } }
                    .maxBy { (rule, preset) -> mekorosText(rule, preset.key)?.let { string(it).length } ?: 0 }
            opened("opened-$language", rtl, fullest, minhag)
            opened("no-period-$language", rtl, "vestos.kavua-with-no-period", PresetId.OVADIA_YOSEF)
            opened("uprooting-$language", rtl, "vestos.kavua-uprooting", PresetId.OVADIA_YOSEF)
            opened("missed-$language", rtl, "vestos.kavua-missed-in-pregnancy", PresetId.OVADIA_YOSEF)
        }

    /** The page of the halacha [key] with the source of [minhag] opened, whole, so the picture is taller than a phone. */
    private fun opened(
        name: String,
        rtl: Boolean,
        key: String,
        minhag: PresetId,
    ) {
        val halacha = @Composable { SettingCard(Card.Halacha(key), model, NoPlatform) }
        val height = 3 * TestWindow.PHONE.height
        // Its row is found where the picture has it.
        val source =
            whileComposed(TestWindow.PHONE.width, height, rtl = rtl, content = halacha) { scene ->
                val middle = scene.topmost(string(presetTitle(minhag)))!!.boundsInRoot.middle()
                scene.settle(scene.tapAt(middle, time = 0L))
                assertTrue(string(mekorosText(key, minhag.key)!!) in scene.texts(), name)
                middle
            }
        lightAndDark("mekoros-$name", rtl, height = height, tap = source, content = halacha)
    }
}
