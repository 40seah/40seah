package app.fortyseah.design.phone

import platform.Foundation.NSURL
import platform.UIKit.UIApplication

/** Opens one of the app's pages in Settings, such as `UIApplicationOpenSettingsURLString`. */
fun openSettings(url: String) {
    NSURL.URLWithString(url)?.let { UIApplication.sharedApplication.openURL(it, emptyMap<Any?, Any>(), null) }
}
