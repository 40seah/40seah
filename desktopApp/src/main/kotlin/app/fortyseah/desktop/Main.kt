package app.fortyseah.desktop

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.fortyseah.data.LocalStore
import app.fortyseah.data.openDriver
import app.fortyseah.engine.place.Place
import app.fortyseah.ui.App
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Platform
import java.io.File

/**
 * A developer's window on the shared screens. Entries go to a test database in the home folder. The place is
 * Brooklyn unless FORTYSEAH_PLACE gives "latitude,longitude,Time/Zone"; start with -Duser.language=he or yi to
 * see Hebrew or Yiddish.
 */
fun main() {
    val store = LocalStore(openDriver(File(System.getProperty("user.home"), ".fortyseah-desktop.db").absolutePath))
    val platform = object : Platform {}
    val model = AppModel(store, platform).apply { currentPlace = placeFromEnvironment() }
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "40seah",
            state = rememberWindowState(width = 400.dp, height = 800.dp),
        ) {
            App(model, platform)
        }
    }
}

private fun placeFromEnvironment(): Place {
    val parts = System.getenv("FORTYSEAH_PLACE")?.split(",")?.map { it.trim() }
    if (parts != null && parts.size == 3) {
        return Place(parts[0].toDouble(), parts[1].toDouble(), parts[2])
    }
    return Place(40.6501, -73.9496, "America/New_York", label = "Brooklyn, NY")
}
