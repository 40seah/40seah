package app.fortyseah.shell

/** What the phone says of the app that runs on it. */
interface PhoneApp {
    /** The app's version as the build names it, CI's test builds with "+" and the build after it; "" where none. */
    val appVersion: String get() = ""
}

/** The version the store lists, without the build CI adds to a test build's name (0.1.2+pr71.57); "" if none. */
val PhoneApp.release: String get() = appVersion.substringBefore('+')
