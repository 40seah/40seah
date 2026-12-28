package app.fortyseah.zmanim.ui.place

import app.fortyseah.design.phone.openSettings
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CoroutineScope
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLLocationAccuracyReduced
import platform.Foundation.NSError
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.darwin.NSObject

/** Finds the iPhone for [locations], approximately and only while the app is open. It sends nothing off the phone. */
class IosLocator(
    locations: LocationKeeper,
    scope: CoroutineScope,
) : FindingLocator(scope, locations) {
    private val events = LocationEvents(::publish, ::permissionChanged)
    private val manager =
        CLLocationManager().apply {
            delegate = events
            desiredAccuracy = kCLLocationAccuracyReduced
        }

    override val locationAllowed: Boolean
        get() =
            manager.authorizationStatus.let {
                it == kCLAuthorizationStatusAuthorizedWhenInUse || it == kCLAuthorizationStatusAuthorizedAlways
            }

    /** The phone's prompt the first time; after a refusal, only the app's page in Settings can allow it. */
    override fun ask() =
        if (manager.authorizationStatus == kCLAuthorizationStatusNotDetermined) {
            manager.requestWhenInUseAuthorization()
        } else {
            openSettings(UIApplicationOpenSettingsURLString)
        }

    override fun find() = manager.requestLocation()

    /** The manager reports the permission when it is made too; only a change asks for a fix. */
    private var permission = manager.authorizationStatus

    private fun permissionChanged() {
        if (manager.authorizationStatus == permission) return
        permission = manager.authorizationStatus
        onReturn()
    }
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
