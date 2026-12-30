package app.fortyseah.ui

import app.fortyseah.ui.model.HomeIcon
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import platform.UIKit.UIApplication
import platform.UIKit.alternateIconName
import platform.UIKit.setAlternateIconName
import platform.UIKit.supportsAlternateIcons

/** The app's icon on the iPhone, which says itself that it changed: its own is the App Store's, and the rest are sets. */
internal class IosIcon(
    private val scope: CoroutineScope,
    private val onChanged: () -> Unit,
) : PhoneIcon {
    private val app get() = UIApplication.sharedApplication

    override val homeIcon: HomeIcon?
        get() =
            if (app.supportsAlternateIcons) {
                HomeIcon.entries.firstOrNull { it.phoneName == app.alternateIconName } ?: HomeIcon.LETTERS
            } else {
                null
            }

    override fun changeIcon(to: HomeIcon) =
        app.setAlternateIconName(to.phoneName.takeIf { to != HomeIcon.LETTERS }) { scope.launch { onChanged() } }
}
