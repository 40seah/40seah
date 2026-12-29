package app.fortyseah.design.phone

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import app.fortyseah.design.text.appLanguageOf

/** Android 13 and later keep a language per app; earlier versions follow the phone. */
class AndroidLanguage(
    private val context: Context,
) : PhoneLanguage {
    @get:ChecksSdkIntAtLeast(api = Build.VERSION_CODES.TIRAMISU)
    override val canChooseLanguage: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    override val language: String?
        get() {
            if (!canChooseLanguage) return null
            val locales = context.localeManager().applicationLocales
            if (locales.isEmpty) return null
            return appLanguageOf(locales[0].language)
        }

    override fun chooseLanguage(tag: String?) {
        if (!canChooseLanguage) return
        context.localeManager().applicationLocales =
            if (tag == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal fun Context.localeManager(): LocaleManager = getSystemService(LocaleManager::class.java)
