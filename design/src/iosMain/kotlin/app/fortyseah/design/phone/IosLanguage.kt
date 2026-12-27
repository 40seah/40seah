package app.fortyseah.design.phone

import app.fortyseah.design.text.appLanguageOf
import platform.Foundation.NSBundle
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.languageCode

/** iOS keeps a language per app, also set from the app's page in Settings. [recreate] draws the screens again in it. */
class IosLanguage(
    private val recreate: () -> Unit,
) : PhoneLanguage {
    private val defaults = NSUserDefaults.standardUserDefaults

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

    private companion object {
        const val APPLE_LANGUAGES = "AppleLanguages"
    }
}
