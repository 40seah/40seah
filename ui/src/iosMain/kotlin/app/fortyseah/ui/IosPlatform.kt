package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.fortyseah.data.ExportFile
import app.fortyseah.data.toByteArray
import app.fortyseah.data.toNSData
import app.fortyseah.design.text.appLanguageOf
import app.fortyseah.store.openMemoryDriver
import app.fortyseah.zmanim.ui.place.LocationFixes
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLLocationAccuracyReduced
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSLocale
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.Foundation.NSUserDefaults
import platform.Foundation.currentLocale
import platform.Foundation.dataWithContentsOfURL
import platform.Foundation.languageCode
import platform.Foundation.temporaryDirectory
import platform.Foundation.writeToURL
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthentication
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTTypeData
import platform.darwin.NSObject

/**
 * What the iPhone supplies to the shared screens. It sends nothing off the phone; location is approximate and only
 * while the app is open. [recreate] draws the screens again, in a newly chosen language.
 */
@OptIn(ExperimentalForeignApi::class)
internal class IosPlatform(
    private val host: UIViewController,
    model: AppModel,
    private val recreate: () -> Unit,
) : Platform {
    private val scope = MainScope()
    private val fixes = LocationFixes(scope, model::ownPlace, model::foundPlace)
    private val locationEvents = LocationEvents(fixes::publish, ::permissionChanged)
    private val locations =
        CLLocationManager().apply {
            delegate = locationEvents
            desiredAccuracy = kCLLocationAccuracyReduced
        }
    private val defaults = NSUserDefaults.standardUserDefaults

    // kotlinx-datetime clears NSTimeZone's cache on every read, so a zone changed while the app runs is seen.
    override val timeZone: TimeZone get() = TimeZoneContext.System.currentTimeZone()

    override val appVersion: String get() = infoString("CFBundleShortVersionString")

    override val memoryDriver = ::openMemoryDriver

    override val reduceMotion: Boolean get() = UIAccessibilityIsReduceMotionEnabled()

    override val pagesSlide: Boolean get() = true

    override val uses24HourClock: Boolean get() = phoneUses24HourClock()

    override val canScan: Boolean get() = camera() != null

    @Composable
    override fun CodeCamera(
        onRead: (String) -> Unit,
        onFailed: (refused: Boolean) -> Unit,
        modifier: Modifier,
    ) = PhoneCamera(onRead, onFailed, modifier)

    override val canRequestLocation: Boolean get() = true

    override val locationAllowed: Boolean
        get() =
            locations.authorizationStatus.let {
                it == kCLAuthorizationStatusAuthorizedWhenInUse || it == kCLAuthorizationStatusAuthorizedAlways
            }

    /** The phone's prompt the first time; after a refusal, only the app's page in Settings can allow it. */
    override fun requestLocation() {
        when {
            locations.authorizationStatus == kCLAuthorizationStatusNotDetermined -> {
                locations.requestWhenInUseAuthorization()
            }

            locationAllowed -> {
                refreshLocation()
            }

            else -> {
                openSettings(UIApplicationOpenSettingsURLString)
            }
        }
    }

    /** Updates the place if location was already allowed, and whether notifications are. */
    override fun onReturn() {
        refreshLocation()
        IosReminders.refreshAllowed()
    }

    // Entries or settings may have changed: the reminders follow.
    override fun onLeave() {
        planAhead()
    }

    override fun finishAfterLeaving(job: Job) {
        job.finishedInBackground()
    }

    /** The manager reports the permission when it is made too; only a change asks for a fix. */
    private var permission = locations.authorizationStatus

    private fun permissionChanged() {
        if (locations.authorizationStatus == permission) return
        permission = locations.authorizationStatus
        refreshLocation()
    }

    private fun refreshLocation() {
        if (locationAllowed) locations.requestLocation()
    }

    /** iOS keeps a language per app, also set from the app's page in Settings. */
    override val canChooseLanguage: Boolean get() = true

    override val language: String?
        get() {
            val bundle = NSBundle.mainBundle.bundleIdentifier ?: return null
            // The app's own domain only: the merged value would be the phone's languages.
            val chosen = defaults.persistentDomainForName(bundle)?.get(APPLE_LANGUAGES) as? List<*>
            val tag = chosen?.firstOrNull() as? String ?: return null
            return appLanguageOf(NSLocale(localeIdentifier = tag).languageCode)
        }

    override fun chooseLanguage(tag: String?) {
        when (tag) {
            null -> defaults.removeObjectForKey(APPLE_LANGUAGES)
            else -> defaults.setObject(listOf(tag), APPLE_LANGUAGES)
        }
        recreate()
    }

    override val notificationsAllowed: Boolean? get() = IosReminders.allowed

    override fun requestNotifications() = IosReminders.request()

    override val canPickFiles: Boolean get() = true

    /** Kept while a file picker is open: the picker holds its delegate weakly. */
    private var picking: FilePicks? = null

    // The phone's own file picker: the app never sees any folder but the one file the user picks.
    override fun saveFile(
        name: String,
        bytes: ByteArray,
        onDone: (Boolean) -> Unit,
    ) {
        val file = NSFileManager.defaultManager.temporaryDirectory.URLByAppendingPathComponent(name)
        if (file == null || !bytes.toNSData().writeToURL(file, atomically = true)) return onDone(false)
        pick(UIDocumentPickerViewController(forExportingURLs = listOf(file), asCopy = true)) { picked ->
            NSFileManager.defaultManager.removeItemAtURL(file, null)
            onDone(picked != null)
        }
    }

    override fun openFile(onOpened: (ByteArray?) -> Unit) {
        pick(UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeData), asCopy = true)) { picked ->
            if (picked == null) return@pick onOpened(null)
            scope.launch { onOpened(withContext(Dispatchers.IO) { readExport(picked) }) }
        }
    }

    private fun pick(
        picker: UIDocumentPickerViewController,
        onPicked: (NSURL?) -> Unit,
    ) {
        val events =
            FilePicks { url ->
                picking = null
                onPicked(url)
            }
        picking = events
        picker.delegate = events
        host.presentViewController(picker, animated = true, completion = null)
    }

    /** The picked copy's bytes, unless it is too big to be an export; the copy is removed either way. */
    private fun readExport(url: NSURL): ByteArray? {
        val path = url.path ?: return null
        val attributes = NSFileManager.defaultManager.attributesOfItemAtPath(path, null)
        val size = (attributes?.get(NSFileSize) as? NSNumber)?.longLongValue
        val fits = size != null && size <= ExportFile.MAX_BYTES
        val bytes = if (fits) NSData.dataWithContentsOfURL(url)?.toByteArray() else null
        NSFileManager.defaultManager.removeItemAtURL(url, null)
        return bytes
    }

    /** Face ID, Touch ID or the phone's passcode. */
    override val canLock: Boolean get() = LAContext().canEvaluatePolicy(LAPolicyDeviceOwnerAuthentication, null)

    override fun authenticate(onResult: (Boolean) -> Unit) {
        // The prompt shows only the app's name on the home screen: nothing says what the app is for.
        val name = infoString("CFBundleDisplayName").ifEmpty { infoString("CFBundleName") }
        LAContext().evaluatePolicy(LAPolicyDeviceOwnerAuthentication, name) { ok, _ ->
            scope.launch { onResult(ok) }
        }
    }

    private fun infoString(key: String): String = NSBundle.mainBundle.objectForInfoDictionaryKey(key) as? String ?: ""

    private companion object {
        const val APPLE_LANGUAGES = "AppleLanguages"
    }
}

/** Whether the phone shows the time on the 24 hour clock, by its own setting or its region's custom. */
internal fun phoneUses24HourClock(): Boolean =
    NSDateFormatter.dateFormatFromTemplate("j", 0u, NSLocale.currentLocale)?.contains('a') == false

/** Opens one of the app's pages in Settings, such as [UIApplicationOpenSettingsURLString]. */
internal fun openSettings(url: String) {
    NSURL.URLWithString(url)?.let { UIApplication.sharedApplication.openURL(it, emptyMap<Any?, Any>(), null) }
}

/** The location manager's answers: a fix, a failure (the last place stays), or a change of permission. */
private class LocationEvents(
    private val onFix: (Double, Double) -> Unit,
    private val onPermission: () -> Unit,
) : NSObject(),
    CLLocationManagerDelegateProtocol {
    @OptIn(ExperimentalForeignApi::class)
    @ObjCSignatureOverride
    override fun locationManager(
        manager: CLLocationManager,
        didUpdateLocations: List<*>,
    ) {
        (didUpdateLocations.lastOrNull() as? CLLocation)?.coordinate?.useContents { onFix(latitude, longitude) }
    }

    @ObjCSignatureOverride
    override fun locationManager(
        manager: CLLocationManager,
        didFailWithError: NSError,
    ) = Unit

    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) = onPermission()
}

/** The file picker's answer: the picked file, or null when the user cancels. */
private class FilePicks(
    private val onPicked: (NSURL?) -> Unit,
) : NSObject(),
    UIDocumentPickerDelegateProtocol {
    override fun documentPicker(
        controller: UIDocumentPickerViewController,
        didPickDocumentsAtURLs: List<*>,
    ) = onPicked(didPickDocumentsAtURLs.firstOrNull() as? NSURL)

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) = onPicked(null)
}
