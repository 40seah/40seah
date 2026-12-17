package app.fortyseah.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsProperties.Password
import androidx.compose.ui.semantics.getOrNull
import app.fortyseah.ui.parts.SecretField
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.export_mismatch
import app.fortyseah.ui.res.export_repeat
import app.fortyseah.ui.res.export_save
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A passphrase field holding a synthetic passphrase, with the mismatch note under it or its empty line. */
class SecretFieldTest : ScreenshotTests() {
    @Test
    fun aSecretFieldHidesWhatWasTypedAndShowsItsNoteInEveryLanguage() =
        inEveryLanguage { suffix, rtl ->
            val note = string(Res.string.export_mismatch)
            val field = @Composable { Field(note) }
            assertTrue(note in textsDrawn(field), "the note shows in $suffix")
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
            val below = string(Res.string.export_save)
            val tops =
                listOf("", string(Res.string.export_mismatch)).map { note ->
                    val content = @Composable {
                        Column {
                            Field(note)
                            Text(below)
                        }
                    }
                    nodesDrawn(rtl, content = content) { node ->
                        listOfNotNull(node.boundsInRoot.top.takeIf { textsOf(node) == listOf(below) })
                    }.single()
                }
            assertEquals(tops.first(), tops.last(), "what is below stays put in $suffix")
        }

    @Composable
    private fun Field(note: String) =
        SecretField(
            remember { TextFieldState(SYNTHETIC) },
            string(Res.string.export_repeat),
            note,
            error = note.isNotEmpty(),
        )

    private companion object {
        const val SYNTHETIC = "synthetic passphrase"
    }
}
