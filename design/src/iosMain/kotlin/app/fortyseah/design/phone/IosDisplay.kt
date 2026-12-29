package app.fortyseah.design.phone

import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

/** What iOS says of how its screens look. */
object IosDisplay : PhoneDisplay {
    override val reduceMotion: Boolean get() = UIAccessibilityIsReduceMotionEnabled()

    /** By the phone's own setting or its region's custom. */
    override val uses24HourClock: Boolean
        get() = NSDateFormatter.dateFormatFromTemplate("j", 0u, NSLocale.currentLocale)?.contains('a') == false
}
