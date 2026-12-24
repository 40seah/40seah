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
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.AnnotatedString
import app.fortyseah.diagnostics.res.report_copied
import app.fortyseah.diagnostics.res.report_copy
import app.fortyseah.diagnostics.res.report_mail
import app.fortyseah.diagnostics.res.report_mail_failed
import app.fortyseah.diagnostics.res.report_problem
import app.fortyseah.diagnostics.res.report_prompt_problem
import app.fortyseah.diagnostics.res.report_public
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.report_prompt
import app.fortyseah.ui.settings.SettingCard
import org.jetbrains.compose.resources.StringResource
import java.awt.datatransfer.DataFlavor
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import app.fortyseah.diagnostics.res.Res as DiagnosticsRes

/** Report a problem (ADR 0095): where it opens from, and what an email and the copied prompt hold. */
@OptIn(ExperimentalComposeUiApi::class)
class ReportPageTest : ScreenshotTests() {
    private val clock = TestClock(Instant.parse("2026-12-24T17:00:00Z"))
    private val phone = VersionedPhone("0.1.2")
    private val model = AppModel(freshStore(clock), phone, clock).also { it.chooseDefaultPlace(brooklyn) }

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
                    SettingCard(Card(kind), model, phone)
                }
            },
            then = read,
        )

    /** Types [text] into the [field]th text field, counted from 0, after what [after] ends, or at its start. */
    private fun ImageComposeScene.type(
        field: Int,
        text: String,
        after: String = "",
    ) {
        val config = placedNodes().filter { SemanticsActions.SetText in it.config }[field].config
        val typed = config[SemanticsProperties.EditableText].text.replaceFirst(after, after + text)
        val _ = assertNotNull(config[SemanticsActions.SetText].action).invoke(AnnotatedString(typed))
    }

    /** Taps the row or button showing [text], and lets what it does settle. */
    private fun ImageComposeScene.tap(text: StringResource) {
        val _ = settle(tapOn(nodeShowing(string(text)), settle(0L)))
    }

    @Test
    fun aboutOpensReportAProblem() {
        onCard(CardKind.ABOUT) { it.tap(DiagnosticsRes.string.report_problem) }
        assertEquals(Page.Setting(Card(CardKind.REPORT)), model.pages.last())
    }

    @Test
    fun anEmailToUsHoldsHerWords() {
        onCard(CardKind.REPORT) {
            it.type(0, "The day was wrong")
            it.tap(DiagnosticsRes.string.report_mail)
        }
        val language = Locale.getDefault().toLanguageTag()
        assertEquals(listOf(model.reportedApp.mail("The day was wrong", language)), opened)
        assertTrue(opened.single().startsWith("mailto:help@40seah.org?"))
    }

    @Test
    fun aPhoneWithNoEmailAppSaysSoWithTheAddress() {
        canOpen = false
        val failed = string(DiagnosticsRes.string.report_mail_failed).replace("%1\$s", model.reportedApp.address)
        onCard(CardKind.REPORT) {
            assertTrue(failed !in it.texts())
            it.tap(DiagnosticsRes.string.report_mail)
            assertTrue(failed in it.texts())
        }
    }

    @Test
    fun theGitHubRowOpensThePublicIssues() {
        onCard(CardKind.REPORT) { it.tap(DiagnosticsRes.string.report_public) }
        assertEquals(listOf("$REPOSITORY/issues"), opened)
    }

    @Test
    fun theCopyIconCopiesThePromptWithTheProblemSheAddedToIt() {
        val problem = string(DiagnosticsRes.string.report_prompt_problem) + "\n"
        onCard(CardKind.REPORT) {
            it.type(1, "The day was wrong", after = problem)
            it.tap(DiagnosticsRes.string.report_copy)
            assertTrue(string(DiagnosticsRes.string.report_copied) in it.texts())
        }
        val text = assertNotNull(copied).asAwtTransferable!!.getTransferData(DataFlavor.stringFlavor) as String
        assertTrue(text.startsWith(problem + "The day was wrong\n"))
        assertTrue(string(Res.string.report_prompt).replace("%1\$s", REPOSITORY) in text)
        assertTrue(text.endsWith(model.reportedApp.facts(Locale.getDefault().toLanguageTag())))
    }
}
