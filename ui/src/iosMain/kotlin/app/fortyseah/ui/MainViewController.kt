package app.fortyseah.ui

import androidx.compose.ui.window.ComposeUIViewController
import app.fortyseah.data.LocalStore
import app.fortyseah.data.openDriver
import platform.UIKit.UIViewController

/** Nothing iPhone-specific yet: location and the accessibility timeout come with the iOS app after the MVP. */
private object IosPlatform : Platform

private val model by lazy { AppModel(LocalStore(openDriver()), IosPlatform) }

/** Hands the shared screens to the SwiftUI shell, which calls it as `MainViewControllerKt.MainViewController()`. */
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun MainViewController(): UIViewController = ComposeUIViewController { App(model, IosPlatform) }
