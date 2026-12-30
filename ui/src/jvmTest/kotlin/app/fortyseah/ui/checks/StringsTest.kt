package app.fortyseah.ui.checks

import app.fortyseah.design.parts.markedTerms
import app.fortyseah.design.parts.plainTerms
import app.fortyseah.design.parts.termWords
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.shell.changelog
import app.fortyseah.ui.settings.shortOptionLabel
import app.fortyseah.ui.text.Term
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Zman
import app.fortyseah.zmanim.ui.model.title
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import app.fortyseah.design.text.ENGLISH as ENGLISH_CODE

/** Every text exists in English and Hebrew, and all but those of Mekoros in Yiddish, in one module, in ADR 0066's words. */
class StringsTest {
    /** Every resource file of [language] with text in it: each module's, and what each Android app tells the phone. */
    private fun files(language: String): List<File> {
        val folders =
            SourceScan.screenModules.map { File(it, "src/commonMain/composeResources/$language") } +
                SourceScan.androidManifests.map { it.resolveSibling("res/$language") }
        return folders
            .flatMap { folder -> folder.listFiles { f -> f.extension == "xml" }.orEmpty().sortedBy { it.name } }
            .filter { entries(listOf(it)).isNotEmpty() }
    }

    /** All of [language]'s text, every file joined. */
    private fun text(language: String): String = text(files(language))

    private fun text(files: List<File>): String = files.joinToString("\n") { it.readText() }

    /** The English files [language] has to have too: Mekoros has no Yiddish, as the build shows its Hebrew there. */
    private fun translatedTo(language: String): List<File> =
        files(ENGLISH).filterNot { language == YIDDISH && it.name == MEKOROS }

    /** Each file's path without its language folder, the same in every language. */
    private fun names(files: List<File>): List<String> =
        files.map { SourceScan.path(it).replace("/${it.parentFile.name}/", "/") }

    /** Each text of [files] with its key, a plural's or a list's items together, in file order. */
    private fun entries(files: List<File>): List<Pair<String, String>> =
        Regex("""<(string|plurals|string-array) name="([^"]+)">([\s\S]*?)</\1>""")
            .findAll(text(files))
            .map { it.groupValues[2] to it.groupValues[3] }
            .toList()

    private fun entries(language: String): List<Pair<String, String>> = entries(files(language))

    private fun keys(files: List<File>): List<String> = entries(files).map { it.first }

    private fun keys(language: String): List<String> = keys(files(language))

    private fun texts(language: String): Map<String, String> = entries(language).toMap()

    @Test
    fun theSameFilesInEveryLanguage() {
        TRANSLATIONS.forEach { assertEquals(names(translatedTo(it)), names(files(it)), it) }
    }

    @Test
    fun theSameKeysInEveryLanguage() {
        TRANSLATIONS.forEach { language ->
            val english = keys(translatedTo(language)).toSet()
            assertEquals(english, keys(language).toSet(), language)
        }
    }

    /** One written in strings.xml would need a Yiddish text, and one in Yiddish would replace the Hebrew (ADR 0158). */
    @Test
    fun everyMekorosTextIsInItsOwnFileAndNoneInYiddish() {
        val (mekoros, others) = files(ENGLISH).partition { it.name == MEKOROS }
        assertEquals(1, mekoros.size)
        assertTrue(keys(mekoros).all { it.startsWith("mekoros_") })
        assertEquals(emptyList(), keys(others).filter { it.startsWith("mekoros_") })
        assertTrue(files(YIDDISH).none { it.name == MEKOROS })
    }

    @Test
    fun noTextIsWrittenInTwoModules() {
        val twice = keys(ENGLISH).repeated()
        assertTrue(twice.isEmpty(), "Keep each text in one module, the lowest that shows it: $twice")
    }

    @Test
    fun aZmansNameIsWrittenOnce() {
        val zmanim = (LuachZman.entries.map { it.title } + Zman.entries.map { it.title }).map { it.key }.toSet()
        (listOf(ENGLISH) + TRANSLATIONS).forEach { language ->
            val texts = texts(language)
            val names = zmanim.map(texts::getValue)
            val again = texts.filter { (key, text) -> text in names && key !in zmanim }.keys
            assertTrue(again.isEmpty(), "$language writes a zman's name again (ADR 0121); use its own text: $again")
        }
    }

    /** A home screen widget and a tile of Today, named by two texts, as only the phone reads the first. */
    @Test
    fun theNextZmanHasOneNameOnTheHomeScreenAndOnToday() =
        (listOf(ENGLISH) + TRANSLATIONS).forEach { language ->
            val texts = texts(language)
            assertEquals(texts.getValue("tile_next_zman"), texts.getValue("widget_next"), language)
        }

    @Test
    fun aTextWithAPlaceForAValueIsNeverShownWithoutOne() {
        val needsAValue = texts(ENGLISH).filterValues { "%1$" in it }.keys
        val bare = Regex("""(?:stringResource|getString)\(\s*(?:\w+\.)*string\.(\w+),?\s*\)""")
        val shown =
            SourceScan.screenModules.flatMap(SourceScan::mainFolders).flatMap(SourceScan::kotlinFiles).flatMap { file ->
                bare.findAll(file.readText()).map { SourceScan.path(file) to it.groupValues[1] }
            }
        assertTrue(shown.isNotEmpty())
        assertEquals(emptyList(), shown.filter { (_, key) -> key in needsAValue })
        // Read by its name, with no value (`textNamed`).
        assertEquals(emptyList(), needsAValue.filter { it.startsWith("how_to_") })
    }

    @Test
    fun noTwoOptionsOfARuleReadTheSameInTheCustomList() {
        (listOf(ENGLISH) + TRANSLATIONS).forEach { language ->
            val texts = texts(language)
            SettingsCodec.rules.forEach { rule ->
                val same = rule.options.map { texts.getValue(shortOptionLabel(it).key) }.repeated()
                assertTrue(same.isEmpty(), "$language ${rule.key} has options that read the same: $same")
            }
        }
    }

    /** All of [language]'s text and each app's changelog in it, which What's new shows too (ADR 0073). */
    private fun shown(language: String): String {
        val changelog = changelog(language.substringAfter("values-", ENGLISH_CODE))
        return text(language) +
            listOf(changelog, "zmanimApp/$changelog").joinToString("") { SourceScan.file(it).readText() }
    }

    @Test
    fun noTextKeepsAWordAdr0066Replaced() {
        mapOf(
            ENGLISH to
                listOf("seven days", "Separated", "Predictions paused", "put off") +
                listOf("Shabbat", "Tisha B", "Tevet", "Nisan"),
            HEBREW to listOf("שבעת הימים", "נידה"),
        ).forEach { (language, words) ->
            // Never shown: she may type "Shabbat" to find the Shabbos card (ADR 0108).
            val text = shown(language).lines().filterNot { "\"search_shabbos\"" in it }.joinToString("\n")
            words.forEach { assertTrue(it !in text, "$language still says \"$it\" (ADRs 0066, 0109, 0121)") }
        }
    }

    /** The Never column of docs/rules/yiddish.md, less each word wrong only in the sense in brackets after it. */
    private fun forbiddenYiddish(): List<String> =
        SourceScan
            .file("docs/rules/yiddish.md")
            .readLines()
            .filter { it.startsWith("| ") }
            .drop(1)
            .flatMap { it.split('|')[2].split(',') }
            .map { it.trim() }
            .filter { it.isNotEmpty() && '(' !in it }

    @Test
    fun noYiddishTextUsesAWordTheRulesForbid() {
        val text = shown(YIDDISH)
        val words = forbiddenYiddish()
        assertTrue(words.isNotEmpty(), "docs/rules/yiddish.md has no Never column to read")
        val found = words.filter { Regex("""(?<![\p{L}\p{M}])""" + Regex.escape(it)).containsMatchIn(text) }
        assertTrue(found.isEmpty(), "Yiddish says words docs/rules/yiddish.md forbids (ADR 0089): $found")
    }

    @Test
    fun aYiddishTimeStandsBeforeItsAmOrPm() {
        val held = Regex("""\\u2066%1\${'$'}s\\u00A0[AP]M\\u2069""")
        listOf("am", "pm").forEach { assertTrue(held.matches(texts(YIDDISH).getValue(it)), "$it is not held in order") }
    }

    @Test
    fun everyMarkedTermIsKnownAndMarkedAlikeInEveryLanguage() {
        val known = Term.entries.map { it.key }.toSet()
        val english = texts(ENGLISH).mapValues { markedTerms(it.value).toSet() }
        (TRANSLATIONS + ENGLISH).forEach { language ->
            texts(language).forEach { (key, text) ->
                val marked = markedTerms(text).toSet()
                assertTrue(known.containsAll(marked), "$language $key marks an unknown term: ${marked - known}")
                assertTrue("](" !in plainTerms(text), "$language $key has a broken mark")
                assertEquals(english[key], marked, "$language $key marks other terms than English")
            }
        }
    }

    /** Hebrew and Yiddish quote a button's or a page's name; English writes it with a capital, which none can check. */
    @Test
    fun howToAndTheTourNameEachButtonAsTheScreenDoes() =
        TRANSLATIONS.forEach { language ->
            val (told, others) =
                texts(language).entries.partition { (key) -> listOf("how_to_", "tour_").any(key::startsWith) }
            // The calendar's icon for Hebrew dates is a letter, not a text; and the code fills in a name by its own text.
            val shown = others.map { it.value }.toSet() + "א" + "%1\$s"
            val quoted = told.flatMap { text -> Regex("\"([^\"]+)\"").findAll(text.value).map { it.groupValues[1] } }
            assertTrue(quoted.size > 20, "the names they quote are found")
            assertEquals(emptyList(), quoted.filterNot { it in shown }, "$language names what no screen shows")
        }

    @Test
    fun noNotificationTextMarksATerm() {
        val used =
            Regex("""Res\.(?:string|plurals)\.(\w+)""")
                .findAll(
                    SourceScan.file("ui/src/commonMain/kotlin/app/fortyseah/ui/text/ReminderTexts.kt").readText(),
                ).map { it.groupValues[1] }
                .toSet()
        val texts = texts(ENGLISH)
        assertTrue(used.size > 10, "the reminders' texts are found")
        used.forEach { assertTrue(markedTerms(texts.getValue(it)).isEmpty(), "$it is shown outside the app") }
    }

    @Test
    fun everyTermHasATitleThatNamesItAndItsMeaning() {
        (TRANSLATIONS + ENGLISH).forEach { language ->
            val texts = texts(language)
            Term.entries.forEach {
                val title = texts.getValue(it.title.key)
                assertTrue(
                    termWords(title, it.key) != null || markedTerms(title).isEmpty(),
                    "$language ${it.key}'s title",
                )
                assertTrue(texts.getValue(it.about.key).isNotBlank(), "$language ${it.key}")
            }
        }
    }

    private companion object {
        const val ENGLISH = "values"
        const val HEBREW = "values-he"
        const val YIDDISH = "values-yi"
        const val MEKOROS = "mekoros.xml"
        val TRANSLATIONS = listOf(HEBREW, YIDDISH)
    }
}
