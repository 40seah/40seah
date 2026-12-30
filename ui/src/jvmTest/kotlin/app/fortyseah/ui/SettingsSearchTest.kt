package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fortyseah.design.parts.wholePage
import app.fortyseah.design.res.clear
import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.screenkit.AppScene
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.composed
import app.fortyseah.screenkit.string
import app.fortyseah.shell.SettingsPage
import app.fortyseah.shell.res.settings_about
import app.fortyseah.testing.Couple
import app.fortyseah.testing.EVERY_BEDIKAH
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.freshDriver
import app.fortyseah.ui.model.HomeIcon
import app.fortyseah.ui.model.ReminderKind
import app.fortyseah.ui.model.setByRav
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.custom_base
import app.fortyseah.ui.res.minhag_rule_searched
import app.fortyseah.ui.res.settings_app_lock
import app.fortyseah.ui.res.settings_auto_save
import app.fortyseah.ui.res.settings_custom
import app.fortyseah.ui.res.settings_deleted
import app.fortyseah.ui.res.settings_export
import app.fortyseah.ui.res.settings_how_to
import app.fortyseah.ui.res.settings_minhag
import app.fortyseah.ui.res.settings_shabbos
import app.fortyseah.ui.res.settings_sources
import app.fortyseah.ui.res.sharing_title
import app.fortyseah.ui.settings.groupTitle
import app.fortyseah.ui.settings.presetTitle
import app.fortyseah.ui.settings.ruleTitle
import app.fortyseah.ui.settings.searchableSettings
import app.fortyseah.ui.settings.settingsFound
import app.fortyseah.zmanim.MinhagGroup
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.stringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.shell.res.Res as ShellRes

/** The search on Settings: what it finds, and where a tap on it leads. */
class SettingsSearchTest : ScreenshotTests() {
    private val couple = Couple(TestClock(Instant.parse("2026-12-11T17:00:00Z")))

    /** A phone with every card there is. */
    private val phone =
        ReminderPhone(
            canChooseLanguage = true,
            memoryDriver = ::freshDriver,
            canPickFiles = true,
            backupName = "Google",
            homeIcon = HomeIcon.RING,
        )
    private val model = appOn(couple.herPhone, couple.clock, phone)

    /** The titles that typing [query] finds in the language the test is in. */
    private fun titles(
        query: String,
        on: AppModel = model,
    ): List<String> = composed { keep -> keep(on.settingsFound(query).orEmpty().map { it.first }) }

    private fun AppModel.titles() = searchableSettings().map { string(it.title) }

    /** The app on Settings, with [query] typed. */
    private fun searching(
        query: String,
        act: AppScene.() -> Unit,
    ) = drawnStill(model.apply { pages.selectTab(Tab.Settings) }) {
        type(query)
        render()
        act()
    }

    /** Settings with what [query] finds in place of its rows; the box stays empty, as a sweep cannot type in it. */
    @Composable
    private fun Found(query: String) =
        SettingsPage(
            { checkNotNull(model.settingsFound(query)?.ifEmpty { null }) { "nothing found by $query" } },
            {},
            Modifier.wholePage(),
        ) {}

    @Test
    fun everySettingIsFoundByItsOwnNameInEveryLanguage() =
        inEveryLanguage { language, _ ->
            val names = model.titles()
            assertEquals(emptyList(), names.filterNot { it in titles(it) }, language)
        }

    @Test
    fun everyCardOfSettingsAndEveryRuleCanBeFound() {
        val listed = model.searchableSettings()
        val rows = CardKind.entries.filter { it.icon != null && model.offers(it) }.toSet()
        assertEquals(emptySet(), rows - listed.map { it.card }.toSet())
        val nowhere = CardKind.entries.filter { it.icon == null && it.under == null }
        assertEquals(
            listOf(CardKind.ENTRY_PLACE, CardKind.ZMANIM_CITY),
            nowhere,
            "a card with no row of its own and no page that has one",
        )
        assertEquals(emptyList(), SettingsCodec.rules.map { ruleTitle(it.key) } - listed.map { it.title }.toSet())
    }

    /** "Where are you?" is titled on Settings by how her place is known; the tour shows its own steps. */
    @Test
    fun aTapOpensAPageThatNamesTheSetting() =
        listOf(PresetId.CHASSIDISH, PresetId.CUSTOM).forEach { preset ->
            model.settings.choosePreset(preset)
            model.settings.remindOfBedikos(EVERY_BEDIKAH)
            val missing =
                model
                    .searchableSettings()
                    .filterNot { it.card in setOf(CardKind.WHERE, CardKind.TOUR) }
                    .filter { setting ->
                        val title = string(setting.title)
                        model.textsOn(setting.card, phone).none { title in it }
                    }.map { it.title.key }
            assertEquals(emptyList(), missing, "under $preset")
        }

    @Test
    fun aMinhagIsFoundByNameAndNeverSwitched() {
        val name = string(presetTitle(PresetId.OVADIA_YOSEF))
        val before = model.settings.halachic()
        searching("ovadia") {
            assertTrue(string(Res.string.settings_minhag) in texts(), "says where it is: ${texts()}")
            tap(name)
            assertEquals(Page.Setting(Card.Minhagim(MinhagGroup.SEPHARDI)), model.pages.stack.last())
        }
        assertEquals(before, model.settings.halachic())
    }

    @Test
    fun basedOnIsFoundOnlyUnderCustom() {
        val basedOn = string(Res.string.custom_base)
        model.settings.choosePreset(PresetId.CHASSIDISH)
        assertFalse(basedOn in titles(basedOn))
        model.settings.choosePreset(PresetId.CUSTOM)
        assertTrue(basedOn in titles(basedOn))
    }

    @Test
    fun aRuleOpensItsOwnCardUnderCustomAndTheMinhagCardUnderAPreset() {
        model.settings.choosePreset(PresetId.CHASSIDISH)
        val rule = SettingsCodec.rules.first { !it.setByRav(model.settings.halachic()) }
        val title = string(ruleTitle(rule.key))
        val note = string(Res.string.minhag_rule_searched, title)
        searching(title) {
            tap(title)
            assertTrue(note in texts(), "says where it is changed: ${texts()}")
            assertEquals(PresetId.CHASSIDISH, model.settings.halachic().preset, "her preset stays")
        }
        model.settings.choosePreset(PresetId.CUSTOM)
        searching(title) {
            tap(title)
            assertEquals(Page.Setting(Card.Rule(rule.key)), model.pages.stack.last())
        }
    }

    @Test
    fun backComesBackToWhatWasFoundAndClearToSettings() {
        val lock = string(Res.string.settings_app_lock)
        val sharing = string(Res.string.sharing_title)
        searching("fingerprint") {
            assertTrue(lock in texts() && sharing !in texts(), "only what was found: ${texts()}")
            tap(lock)
            assertEquals(Page.Setting(CardKind.APP_LOCK), model.pages.stack.last())
            goBack()
            assertTrue(lock in texts() && sharing !in texts(), "found still: ${texts()}")
            tapIcon(string(DesignRes.string.clear))
            assertTrue(lock in texts() && sharing in texts(), "all of Settings: ${texts()}")
            type("fingerprint")
            render()
            assertTrue(sharing !in texts(), "found again: ${texts()}")
            model.pages.selectTab(Tab.Today)
            render()
            model.pages.selectTab(Tab.Settings)
            render()
            assertTrue(sharing in texts(), "forgotten on leaving the tab: ${texts()}")
        }
    }

    @Test
    fun remindersOfBedikosAreFoundOnlyWhileTheyAreOn() {
        fun found() =
            model.searchableSettings().any {
                it.title == ReminderKind.BEDIKAH.title &&
                    it.on == CardKind.BEDIKOS
            }
        model.settings.remindOfBedikos(EVERY_BEDIKAH)
        assertTrue(found(), "on")
        model.settings.remindOfBedikos(BedikahPlan.NONE)
        assertFalse(found(), "off")
    }

    @Test
    fun aWordSheMayTypeFindsWhatIsCalledSomethingElse() {
        mapOf(
            "en" to
                listOf(
                    "husband" to Res.string.sharing_title,
                    "sharing" to Res.string.sharing_title,
                    "server" to Res.string.sharing_title,
                    "import" to Res.string.settings_export,
                    "autosave" to Res.string.settings_auto_save,
                    "reset" to Res.string.settings_custom,
                    "Shabbos" to Res.string.settings_shabbos,
                    "Shabbat" to Res.string.settings_shabbos,
                    "PIN" to Res.string.settings_app_lock,
                    "how to" to Res.string.settings_how_to,
                    "questions" to Res.string.settings_how_to,
                    "sources" to Res.string.settings_sources,
                    "website" to ShellRes.string.settings_about,
                ),
            "he" to
                listOf(
                    "בעל" to Res.string.sharing_title,
                    "ייבוא" to Res.string.settings_export,
                    "איפוס" to Res.string.settings_custom,
                    "סיסמה" to Res.string.settings_app_lock,
                    "מדריך שימוש" to Res.string.settings_how_to,
                    "אתר האינטרנט" to ShellRes.string.settings_about,
                ),
            "yi" to
                listOf(
                    "מאן" to Res.string.sharing_title,
                    "אויסמעקן" to Res.string.settings_deleted,
                    "אימפארט" to Res.string.settings_export,
                    "ריסעט" to Res.string.settings_custom,
                    "פאסווארט" to Res.string.settings_app_lock,
                    "ווי אזוי" to Res.string.settings_how_to,
                    "וועבסייט" to ShellRes.string.settings_about,
                ),
        ).forEach { (language, words) ->
            inLanguage(language) { _, _ ->
                words.forEach { (word, title) -> assertTrue(string(title) in titles(word), "$language $word") }
            }
        }
    }

    @Test
    fun aPhoneThatShowsHersFindsOnlyWhatItHas() {
        val his = appOn(couple.hisPhone, couple.clock, phone)
        val notHis =
            listOf(CardKind.BACKUP, CardKind.EXPORT, CardKind.DELETED, CardKind.SHARE_AGREE, CardKind.SHARE_CODE)
                .map { it.title } + ReminderKind.HEFSEK.title
        assertEquals(emptyList(), notHis.map(::string).filterNot { it in model.titles() }, "hers has them")
        model.settings.choosePreset(PresetId.CHASSIDISH)
        runBlocking { couple.pair(his.shares) }
        assertEquals(emptyList(), notHis.map(::string).filter { it in his.titles() }, "his has them")
        val rule = his.searchableSettings().first { it.card is Card.SearchedRule }
        val note = string(Res.string.minhag_rule_searched, string(rule.title))
        assertFalse(note in his.textsOn(rule.card, phone), "he cannot change it")
    }

    @Test
    fun whatIsFoundIsWholeInEveryWindow() {
        wholeInEveryWindow(
            "search",
            mapOf("found" to { Found(stringResource(groupTitle(SettingsCodec.rules.first().group))) }),
        )
        listOf("en" to "vest", "he" to "וסת", "yi" to "וסת").forEach { (language, query) ->
            inLanguage(language) { suffix, rtl ->
                lightAndDark("settings-search-$suffix", rtl) { Found(query) }
                val minhag = string(presetTitle(PresetId.OVADIA_YOSEF))
                lightAndDark("settings-search-minhag-$suffix", rtl) { Found(minhag) }
            }
        }
    }
}
