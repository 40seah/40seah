package app.fortyseah.zmanim.android.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.fortyseah.shell.finishLater
import app.fortyseah.zmanim.android.ZmanimApplication

/** The widgets' alarm at each minute. It only draws them: [app.fortyseah.zmanim.android.AlertReceiver] sets alerts. */
class MinuteReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) = redraw(context)
}

/** Draws every widget again, or only the one that was [resized]. */
internal fun BroadcastReceiver.redraw(
    context: Context,
    resized: Int? = null,
) = finishLater { (context.applicationContext as ZmanimApplication).widgets.redraw(resized) }
