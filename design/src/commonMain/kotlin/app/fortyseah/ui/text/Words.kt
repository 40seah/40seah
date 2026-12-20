package app.fortyseah.ui.text

import androidx.compose.runtime.Composable
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.value_off
import app.fortyseah.design.res.value_on
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The text called [name] in a module's text (its `Res.allStringResources`), dots and dashes read as underscores, so
 * a rule or a time named by its key needs only its strings.
 */
fun Map<String, StringResource>.named(name: String): StringResource =
    namedOrNull(name) ?: throw IllegalArgumentException("No string $name")

/** As [named], or null where the module has no text called [name]. */
fun Map<String, StringResource>.namedOrNull(name: String): StringResource? =
    this[name.replace('.', '_').replace('-', '_')]

/** "On" or "Off", as a switch's value under its row. */
@Composable
fun onOff(on: Boolean): String = stringResource(if (on) Res.string.value_on else Res.string.value_off)
