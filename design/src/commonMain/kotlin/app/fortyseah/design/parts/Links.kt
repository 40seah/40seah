package app.fortyseah.design.parts

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler

/**
 * Opens a link outside the app, in the browser, the GitHub app or an email app. False when Android has no app for it;
 * an iPhone never tells, so there it is always true.
 */
@Composable
fun linkOpener(): (String) -> Boolean {
    val browser = LocalUriHandler.current
    return { url -> runCatching { browser.openUri(url) }.isSuccess }
}
