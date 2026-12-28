package app.fortyseah.shell

import android.content.Context

/** What Android says of the app itself. */
class AndroidApp(
    private val context: Context,
) : PhoneApp {
    override val appVersion: String
        get() =
            context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName
                .orEmpty()
}
