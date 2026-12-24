package app.fortyseah.ui.parts

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler

/**
 * Opens a link outside the app, in the browser, the GitHub app or an email app, and says whether one did: `openUri`
 * throws where nothing can open a link, such as a phone with no browser.
 */
@Composable
fun linkOpener(): (String) -> Boolean {
    val browser = LocalUriHandler.current
    return { url -> runCatching { browser.openUri(url) }.isSuccess }
}
