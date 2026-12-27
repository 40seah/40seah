package app.fortyseah.design.phone

/** The app's language, as the phone keeps it; by default it only follows the phone's own. */
interface PhoneLanguage {
    /** Whether the app's language can be chosen apart from the phone's. */
    val canChooseLanguage: Boolean get() = false

    /** The app's chosen language ("en", "he" or "yi"), or null to follow the phone. */
    val language: String? get() = null

    /** Switches the app's language; null follows the phone again. The screens are recreated. */
    fun chooseLanguage(tag: String?) {}
}
