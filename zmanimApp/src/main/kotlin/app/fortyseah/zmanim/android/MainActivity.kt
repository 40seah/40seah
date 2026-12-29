package app.fortyseah.zmanim.android

import androidx.compose.runtime.Composable
import app.fortyseah.luach.ui.LuachApp
import app.fortyseah.luach.ui.NoPhone
import app.fortyseah.shell.AppActivity
import kotlinx.coroutines.CoroutineScope

class MainActivity : AppActivity<AndroidPhone>() {
    override val model get() = (application as ZmanimApplication).model

    override fun givePhone(scope: CoroutineScope) = AndroidPhone(this, model, scope).also { model.phone = it }

    override fun takeBack(phone: AndroidPhone) {
        if (model.phone === phone) model.phone = NoPhone
    }

    override fun onStart() {
        super.onStart()
        // The phone may have held back what sets his alerts ahead each day.
        (application as ZmanimApplication).planAhead()
    }

    @Composable
    override fun Screens() = LuachApp(model)
}
