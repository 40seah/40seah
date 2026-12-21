package app.fortyseah.ui.parts

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler

/**
 * Opens a link outside the app, in the browser or the GitHub app. `openUri` throws where nothing can open a link,
 * such as a phone with no browser; then the tap does nothing.
 */
@Composable
fun linkOpener(): (String) -> Unit {
    val browser = LocalUriHandler.current
    return { url -> val _ = runCatching { browser.openUri(url) } }
}
