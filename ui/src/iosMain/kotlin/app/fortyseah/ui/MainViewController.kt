package app.fortyseah.ui

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** Hands the shared screens to the SwiftUI shell, which calls it as `MainViewControllerKt.MainViewController()`. */
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun MainViewController(): UIViewController = ComposeUIViewController { App() }
