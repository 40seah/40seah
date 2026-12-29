package app.fortyseah.shell

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel

/** Brings an [app] to the front as its icon does, with whatever was open over it, such as a file picker. */
fun Context.toFront(app: Class<out AppActivity<*>>): Intent =
    Intent.makeMainActivity(ComponentName(this, app)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

/** An app's one activity: its [Screens] edge to edge, over a [model] that has this [Phone] while the activity is open. */
abstract class AppActivity<Phone : Any> : ComponentActivity() {
    protected abstract val model: AppState

    private val scope = MainScope()
    private lateinit var phone: Phone

    /** Gives the model what this phone supplies, whose work ends with [scope], as the activity closes. */
    protected abstract fun givePhone(scope: CoroutineScope): Phone

    /** Takes [phone] back from the model, unless a newer activity has given it another. */
    protected abstract fun takeBack(phone: Phone)

    @Composable
    protected abstract fun Screens()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        phone = givePhone(scope)
        setContent { Screens() }
    }

    override fun onStart() {
        super.onStart()
        model.returnToApp()
    }

    override fun onStop() {
        model.leaveApp()
        super.onStop()
    }

    override fun onDestroy() {
        takeBack(phone)
        scope.cancel()
        super.onDestroy()
    }
}
