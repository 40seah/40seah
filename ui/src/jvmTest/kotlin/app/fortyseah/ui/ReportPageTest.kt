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
import app.fortyseah.diagnostics.DebugLog
import app.fortyseah.diagnostics.res.report_copied
import app.fortyseah.diagnostics.res.report_copy
import app.fortyseah.diagnostics.res.report_full
import app.fortyseah.diagnostics.res.report_mail
import app.fortyseah.diagnostics.res.report_problem
import app.fortyseah.diagnostics.res.report_prompt_problem
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.report_prompt
import app.fortyseah.ui.settings.SettingCard
import java.awt.datatransfer.DataFlavor
import java.util.Locale
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import app.fortyseah.diagnostics.res.Res as DiagnosticsRes

/** Report a problem (ADR 0095): what an email and the copied prompt hold, and where the full report shows. */
@OptIn(ExperimentalComposeUiApi::class)
class ReportPageTest : ScreenshotTests() {
    private val clock = TestClock(Instant.parse("2026-12-24T17:00:00Z"))
    private val phone =
        object : Platform {
            override val appVersion = "0.1.2"
            override val canPickFiles = true
        }
    private val model = AppModel(freshStore(clock), phone, clock).also { it.chooseDefaultPlace(brooklyn) }

    private val opened = mutableListOf<String>()
    private val uris =
        object : UriHandler {
            override fun openUri(uri: String) {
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
        val before = config[SemanticsProperties.EditableText].text
        val _ =
            assertNotNull(config[SemanticsActions.SetText].action).invoke(
                AnnotatedString(
                    before.replaceFirst(
                        after,
                        after + text,
                    ),
                ),
            )
    }

    @Test
    fun aboutOpensReportAProblem() {
        onCard(
            CardKind.ABOUT,
        ) { val _ = it.tapOn(it.nodeShowing(string(DiagnosticsRes.string.report_problem)), it.settle(0L)) }
        assertEquals(Page.Setting(Card(CardKind.REPORT)), model.pages.last())
    }

    @Test
    fun anEmailToUsHoldsHerWords() {
        onCard(CardKind.REPORT) {
            it.type(0, "The day was wrong")
            val time = it.settle(0L)
            val _ = it.tapOn(it.nodeShowing(string(DiagnosticsRes.string.report_mail)), time)
        }
        val language = Locale.getDefault().toLanguageTag()
        assertEquals(listOf(reportedApp("0.1.2").mail("The day was wrong", language)), opened)
        assertTrue(opened.single().startsWith("mailto:help@40seah.org?"))
    }

    @Test
    fun theCopyIconCopiesThePromptWithTheProblemSheAddedToIt() {
        val problem = string(DiagnosticsRes.string.report_prompt_problem) + "\n"
        onCard(CardKind.REPORT) {
            it.type(1, "The day was wrong", after = problem)
            val time = it.settle(0L)
            it
                .placedNodes()
                .single { n -> descriptionsOf(n) == listOf(string(DiagnosticsRes.string.report_copy)) }
                .perform(SemanticsActions.OnClick)
            val _ = it.settle(time)
            assertTrue(string(DiagnosticsRes.string.report_copied) in it.texts())
        }
        val text = assertNotNull(copied).asAwtTransferable!!.getTransferData(DataFlavor.stringFlavor) as String
        assertTrue(text.startsWith(problem + "The day was wrong\n"))
        assertTrue(string(Res.string.report_prompt).replace("%1\$s", REPOSITORY) in text)
        assertTrue(text.endsWith(reportedApp("0.1.2").facts(Locale.getDefault().toLanguageTag())))
    }

    @Test
    fun theFullReportShowsOnlyInDebugMode() {
        val title = string(DiagnosticsRes.string.report_full)

        fun offered() =
            onCard(CardKind.REPORT) {
                val _ = it.settle(0L)
                title in it.texts()
            }
        assertEquals(false, offered())
        DebugLog.start(createTempDirectory().toString())
        try {
            DebugLog.turn(true)
            assertEquals(true, offered())
        } finally {
            DebugLog.turn(false)
        }
    }
}
