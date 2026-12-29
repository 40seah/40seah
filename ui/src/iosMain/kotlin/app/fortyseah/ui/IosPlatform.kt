package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fortyseah.design.phone.IosDisplay
import app.fortyseah.design.phone.IosLanguage
import app.fortyseah.design.phone.PhoneDisplay
import app.fortyseah.design.phone.PhoneLanguage
import app.fortyseah.store.openMemoryDriver
import app.fortyseah.zmanim.ui.place.IosLocator
import app.fortyseah.zmanim.ui.place.PhoneLocator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import platform.Foundation.NSBundle
import platform.UIKit.UIViewController

/** What the iPhone supplies to the shared screens, which [recreate] draws again in a newly chosen language. */
internal class IosPlatform private constructor(
    host: UIViewController,
    model: AppModel,
    recreate: () -> Unit,
    scope: CoroutineScope,
    private val locator: IosLocator = IosLocator(model.locations, scope),
) : Platform,
    PhoneLocator by locator,
    PhoneDisplay by IosDisplay,
    PhoneLanguage by IosLanguage(recreate),
    PhoneFiles by IosFiles(host, scope),
    PhoneLock by IosLock(scope) {
    constructor(
        host: UIViewController,
        model: AppModel,
        recreate: () -> Unit,
    ) : this(host, model, recreate, MainScope())

    override val appVersion: String get() = infoString("CFBundleShortVersionString")

    override val memoryDriver = ::openMemoryDriver

    override val pagesSlide: Boolean get() = true

    override val canScan: Boolean get() = camera() != null

    @Composable
    override fun CodeCamera(
        onRead: (String) -> Unit,
        onFailed: (refused: Boolean) -> Unit,
        modifier: Modifier,
    ) = PhoneCamera(onRead, onFailed, modifier)

    /** Updates the place if location was already allowed, and whether notifications are. */
    override fun onReturn() {
        locator.onReturn()
        IosReminders.notifications.refreshAllowed()
    }

    // Entries or settings may have changed: the reminders follow.
    override fun onLeave() {
        planAhead()
    }

    override fun finishAfterLeaving(job: Job) {
        job.finishedInBackground()
    }

    override val notificationsAllowed: Boolean? get() = IosReminders.notifications.allowed

    override fun requestNotifications() = IosReminders.notifications.request { planAhead() }
}

/** What the app's `Info.plist` says for [key], or "" where it says nothing. */
internal fun infoString(key: String): String = NSBundle.mainBundle.objectForInfoDictionaryKey(key) as? String ?: ""
