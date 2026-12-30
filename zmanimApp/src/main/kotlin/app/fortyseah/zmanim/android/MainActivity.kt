package app.fortyseah.zmanim.android

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.Composable
import app.fortyseah.luach.ui.LuachApp
import app.fortyseah.luach.ui.LuachTab
import app.fortyseah.luach.ui.NoPhone
import app.fortyseah.shell.AppActivity
import app.fortyseah.shell.toFront
import kotlinx.coroutines.CoroutineScope

class MainActivity : AppActivity<AndroidPhone>() {
    override val model get() = (application as ZmanimApplication).model

    override fun givePhone(scope: CoroutineScope) = AndroidPhone(this, model, scope).also { model.phone = it }

    override fun takeBack(phone: AndroidPhone) {
        if (model.phone === phone) model.phone = NoPhone
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openAsAsked(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openAsAsked(intent)
    }

    private fun openAsAsked(intent: Intent) {
        if (!intent.getBooleanExtra(ON_TODAY, false)) return
        model.openZman = null
        model.selectTab(LuachTab.TODAY)
    }

    override fun onStart() {
        super.onStart()
        // The phone may have held back what sets his alerts ahead each day.
        (application as ZmanimApplication).planAhead()
    }

    @Composable
    override fun Screens() = LuachApp(model)

    companion object {
        private const val ON_TODAY = "today"

        /**
         * Opens the app on Today, whatever was open in it, as an extra to what its icon does: with another action the
         * icon would open a second one over it. The phone tells a pending one from an alert's only by its code.
         */
        internal fun onToday(context: Context): Intent =
            context
                .toFront(MainActivity::class.java)
                .putExtra(ON_TODAY, true)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
