package app.fortyseah.design

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsProperties.Password
import androidx.compose.ui.semantics.getOrNull
import app.fortyseah.design.parts.SecretField
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.file_not_saved
import app.fortyseah.design.res.go_to_date
import app.fortyseah.design.res.ok
import app.fortyseah.screenkit.ScreenshotTests
import app.fortyseah.screenkit.boundsOf
import app.fortyseah.screenkit.layoutsOf
import app.fortyseah.screenkit.nodesDrawn
import app.fortyseah.screenkit.string
import app.fortyseah.screenkit.textsDrawn
import app.fortyseah.screenkit.textsOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A secret field holding a synthetic passphrase, with a note under it or its empty line; design's texts stand in. */
class SecretFieldTest : ScreenshotTests() {
    @Test
    fun aSecretFieldHidesWhatWasTypedAndShowsItsNoteInEveryLanguage() =
        inEveryLanguage { suffix, rtl ->
            val note = string(Res.string.file_not_saved)
            val field = @Composable { Field(note) }
            assertTrue(note in textsDrawn(content = field), "the note shows in $suffix")
            val drawn = nodesDrawn(rtl, content = field) { node -> layoutsOf(node).map { it.layoutInput.text.text } }
            assertTrue(
                drawn.any { it.length == SYNTHETIC.length && SYNTHETIC !in it },
                "drawn hidden in $suffix: $drawn",
            )
            val password = nodesDrawn(rtl, content = field) { listOfNotNull(it.config.getOrNull(Password)) }
            assertTrue(password.isNotEmpty(), "read out as a password in $suffix")
        }

    @Test
    fun aOneLineNoteComingAndGoingMovesNothingBelowTheFieldInEveryLanguage() =
        inEveryLanguage { suffix, rtl ->
            val below = string(Res.string.ok)
            val tops =
                listOf("", string(Res.string.file_not_saved)).map { note ->
                    val content = @Composable {
                        Column {
                            Field(note)
                            Text(below)
                        }
                    }
                    boundsOf(rtl, content) { textsOf(it) == listOf(below) }.top
                }
            assertEquals(tops.first(), tops.last(), "what is below stays put in $suffix")
        }

    @Composable
    private fun Field(note: String) =
        SecretField(
            remember { TextFieldState(SYNTHETIC) },
            string(Res.string.go_to_date),
            note,
            error = note.isNotEmpty(),
        )

    private companion object {
        const val SYNTHETIC = "synthetic passphrase"
    }
}
