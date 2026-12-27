package app.fortyseah.design.phone

/** The phone's own settings that every screen follows; each default is a phone that has no such setting. */
interface PhoneDisplay {
    /** Whether the user turned animations off on the phone. */
    val reduceMotion: Boolean get() = false

    /** Whether the phone itself shows the time on the 24 hour clock ("16:29"), as its own clock does. */
    val uses24HourClock: Boolean get() = false

    /**
     * The accessibility timeout for content the user must act on: Android's "Time to take action" setting.
     * Takes and returns milliseconds; returns [millis] where the phone has no such setting.
     */
    fun accessibilityTimeout(millis: Long): Long = millis
}
