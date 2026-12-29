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
        if (intent.action == ON_TODAY) model.selectTab(LuachTab.TODAY)
    }

    override fun onStart() {
        super.onStart()
        // The phone may have held back what sets his alerts ahead each day.
        (application as ZmanimApplication).planAhead()
    }

    @Composable
    override fun Screens() = LuachApp(model)

    companion object {
        private const val ON_TODAY = "app.fortyseah.zmanim.action.TODAY"

        /** Opens the app on Today, whatever was open in it. */
        internal fun onToday(context: Context): Intent =
            context
                .toFront(MainActivity::class.java)
                .setAction(ON_TODAY)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
