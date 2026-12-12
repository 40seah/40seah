package app.fortyseah.desktop

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.fortyseah.ui.App

fun main() =
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "40seah",
            state = rememberWindowState(width = 400.dp, height = 800.dp),
        ) {
            App()
        }
    }
