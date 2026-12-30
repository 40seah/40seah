package app.fortyseah.shell

import android.content.Context
import app.fortyseah.store.openDriver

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

    override val memoryDriver = { openDriver(context, name = null) }
}
