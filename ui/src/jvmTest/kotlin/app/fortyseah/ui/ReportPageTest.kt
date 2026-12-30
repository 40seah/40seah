package app.fortyseah.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.asAwtTransferable
import app.fortyseah.design.text.HELP_ADDRESS
import app.fortyseah.design.text.REPOSITORY
import app.fortyseah.diagnostics.res.report_copied
import app.fortyseah.diagnostics.res.report_copy
import app.fortyseah.diagnostics.res.report_mail
import app.fortyseah.diagnostics.res.report_mail_failed
import app.fortyseah.diagnostics.res.report_problem
import app.fortyseah.diagnostics.res.report_prompt
import app.fortyseah.diagnostics.res.report_prompt_problem
import app.fortyseah.diagnostics.res.report_public
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.TestWindow
import app.fortyseah.screenkit.settle
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.tapText
import app.fortyseah.screenkit.texts
import app.fortyseah.screenkit.type
import app.fortyseah.screenkit.whileComposed
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.about_website
import app.fortyseah.ui.res.report_prompt_app
import app.fortyseah.ui.res.report_prompt_end
import app.fortyseah.ui.settings.SettingCard
import java.awt.datatransfer.DataFlavor
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import app.fortyseah.diagnostics.res.Res as DiagnosticsRes

/**
 * About's link to the website, and Report a problem (ADR 0095): where it opens from, and what an email and the copied
 * prompt hold.
 */
@OptIn(ExperimentalComposeUiApi::class)
class ReportPageTest : ScreenshotTests() {
    private val clock = TestClock(Instant.parse("2026-12-24T17:00:00Z"))
    private val phone = VersionedPhone("0.1.2")
    private val model = AppModel(freshStore(clock), phone, clock).also { it.locations.chooseDefaultPlace(brooklyn) }

    private val opened = mutableListOf<String>()
    private var canOpen = true
    private val uris =
        object : UriHandler {
            override fun openUri(uri: String) {
                require(canOpen)
                opened += uri
            }
        }

    private var copied: ClipEntry? = null
    private val clipboard =
        object : Clipboard {
            override suspend fun getClipEntry(): ClipEntry? = copied

            override suspend fun setClipEntry(clipEntry: ClipEntry?) {
                copied = clipEntry
            }
        }

    private fun <T> onCard(
        kind: CardKind,
        read: (ImageComposeScene) -> T,
    ): T =
        whileComposed(
            // Tall enough for the whole page, so a tap reaches its last row.
            height = 2 * TestWindow.PHONE.height,
            content = {
                CompositionLocalProvider(LocalUriHandler provides uris, LocalClipboard provides clipboard) {
                    SettingCard(kind, model, phone)
                }
            },
            then = read,
        )

    @Test
    fun aboutOpensReportAProblem() {
        onCard(CardKind.ABOUT) { val _ = it.tapText(string(DiagnosticsRes.string.report_problem), it.settle(0L)) }
        assertEquals(Page.Setting(CardKind.REPORT), model.pages.stack.last())
    }

    @Test
    fun aboutOpensTheWebsiteOnlyWhenTapped() {
        onCard(CardKind.ABOUT) {
            assertEquals(emptyList(), opened)
            val _ = it.tapText(string(Res.string.about_website), it.settle(0L))
        }
        assertEquals(listOf(WEBSITE), opened)
    }

    @Test
    fun anEmailToUsHoldsHerWords() {
        onCard(CardKind.REPORT) {
            it.type(0, "The day was wrong")
            val _ = it.tapText(string(DiagnosticsRes.string.report_mail), it.settle(0L))
        }
        val language = Locale.getDefault().toLanguageTag()
        assertEquals(listOf(model.records.reportedApp.mail("The day was wrong", language)), opened)
        assertTrue(opened.single().startsWith("mailto:help@40seah.org?"))
    }

    @Test
    fun aPhoneWithNoEmailAppSaysSoWithTheAddress() {
        canOpen = false
        val failed = string(DiagnosticsRes.string.report_mail_failed, HELP_ADDRESS)
        onCard(CardKind.REPORT) {
            assertTrue(failed !in it.texts())
            val _ = it.tapText(string(DiagnosticsRes.string.report_mail), it.settle(0L))
            assertTrue(failed in it.texts())
        }
    }

    @Test
    fun theGitHubRowOpensThePublicIssues() {
        onCard(CardKind.REPORT) { val _ = it.tapText(string(DiagnosticsRes.string.report_public), it.settle(0L)) }
        assertEquals(listOf("$REPOSITORY/issues"), opened)
    }

    @Test
    fun theCopyIconCopiesThePromptWithTheProblemSheAddedToIt() {
        val problem = string(DiagnosticsRes.string.report_prompt_problem) + "\n"
        onCard(CardKind.REPORT) {
            it.type(1, "The day was wrong", after = problem)
            val _ = it.tapText(string(DiagnosticsRes.string.report_copy), it.settle(0L))
            assertTrue(string(DiagnosticsRes.string.report_copied) in it.texts())
        }
        val text = assertNotNull(copied).asAwtTransferable!!.getTransferData(DataFlavor.stringFlavor) as String
        assertTrue(text.startsWith(problem + "The day was wrong\n"))
        val what = string(Res.string.report_prompt_app)
        val end = string(Res.string.report_prompt_end)
        val prompt = string(DiagnosticsRes.string.report_prompt, REPOSITORY, APP_NAME, what, "v0.1.3", end)
        assertTrue(prompt in text)
        assertTrue(text.endsWith(model.records.reportedApp.facts(Locale.getDefault().toLanguageTag())))
    }
}
