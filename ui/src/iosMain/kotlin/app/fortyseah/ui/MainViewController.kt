package app.fortyseah.ui

import androidx.compose.ui.window.ComposeUIViewController
import app.fortyseah.data.AesGcm
import app.fortyseah.data.LocalStore
import app.fortyseah.data.useAesGcm
import app.fortyseah.diagnostics.DebugLog
import app.fortyseah.store.folderOutOfBackup
import app.fortyseah.store.openDriver
import app.fortyseah.ui.model.Flag
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationWillEnterForegroundNotification
import platform.UIKit.UIApplicationWillResignActiveNotification
import platform.UIKit.UIColor
import platform.UIKit.UIView
import platform.UIKit.UIViewAutoresizingFlexibleHeight
import platform.UIKit.UIViewAutoresizingFlexibleWidth
import platform.UIKit.UIViewController
import platform.UIKit.addChildViewController
import platform.UIKit.childViewControllers
import platform.UIKit.didMoveToParentViewController
import platform.UIKit.removeFromParentViewController
import platform.UIKit.systemBackgroundColor
import platform.UIKit.willMoveToParentViewController

/** The app's one model. A Done on a reminder can open it with no screen, while the app runs in the background. */
private val model by lazy { AppModel(LocalStore(openDriver()), onSynced = ::planAhead) }

private val scope = MainScope()

/** Sets again what iOS does while the app is closed: its reminders, and the next sync if the phone shares. */
internal fun planAhead(): Job =
    scope
        .launch {
            model.sharing?.let { IosSync.plan(it.plan()) }
            IosReminders.rebuild()
        }.finishedInBackground()

/**
 * Called by the Swift app as it starts, before any screen: it hands in CryptoKit's AES-GCM for export, and takes
 * reminders' answers and the time to sync, which iOS sends only to a handler set before launch ends.
 */
fun startApp(aesGcm: AesGcm) {
    // Beside the database, out of the phone's backup, so debug mode stays on this phone.
    DebugLog.start(folderOutOfBackup())
    useAesGcm(aesGcm)
    IosReminders.start(model)
    IosSync.register(model)
}

/** Hands the shared screens to the SwiftUI shell, which calls it as `MainViewControllerKt.MainViewController()`. */
@Suppress("ktlint:standard:function-naming", "FunctionName")
fun MainViewController(): UIViewController = AppScreens()

/** Holds the Compose screens, drawn again when the language changes, and follows the app's coming and going. */
@OptIn(ExperimentalForeignApi::class)
private class AppScreens : UIViewController(nibName = null, bundle = null) {
    private val platform = IosPlatform(this, model, ::showScreens)

    /** With app lock on, a blank cover hides the app in the app switcher, as Android's recent apps. */
    private var cover: UIView? = null

    override fun viewDidLoad() {
        super.viewDidLoad()
        model.platform = platform
        showScreens()
        // iOS may also announce the first launch as coming to the front: the model is in front already then.
        on(UIApplicationWillEnterForegroundNotification) { if (!model.inFront) model.returnToApp() }
        on(UIApplicationDidEnterBackgroundNotification) { model.leaveApp() }
        on(UIApplicationWillResignActiveNotification) { if (model.flag(Flag.APP_LOCK)) showCover() }
        on(UIApplicationDidBecomeActiveNotification) { hideCover() }
        model.returnToApp()
    }

    private val screens: UIViewController? get() = childViewControllers.firstOrNull() as? UIViewController

    private fun showScreens() {
        screens?.let {
            it.willMoveToParentViewController(null)
            it.view.removeFromSuperview()
            it.removeFromParentViewController()
        }
        val screens = ComposeUIViewController { App(model) }
        addChildViewController(screens)
        screens.view.setFrame(view.bounds)
        screens.view.autoresizingMask = UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
        view.insertSubview(screens.view, atIndex = 0)
        screens.didMoveToParentViewController(this)
    }

    /** On the window, so it covers a file picker open over the app too. */
    private fun showCover() {
        val window = view.window ?: return
        if (cover != null) return
        cover =
            UIView(frame = window.bounds).apply {
                backgroundColor = UIColor.systemBackgroundColor
                autoresizingMask = UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
                window.addSubview(this)
            }
    }

    private fun hideCover() {
        cover?.removeFromSuperview()
        cover = null
    }

    /** The app lives as long as its process, so its observers are never removed. */
    private fun on(
        name: String?,
        action: () -> Unit,
    ) {
        NSNotificationCenter.defaultCenter.addObserverForName(name, null, NSOperationQueue.mainQueue) { _ -> action() }
    }
}
