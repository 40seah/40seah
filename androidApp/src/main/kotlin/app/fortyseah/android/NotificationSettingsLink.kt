package app.fortyseah.android

import android.app.Activity
import android.os.Bundle
import app.fortyseah.shell.toFront
import app.fortyseah.ui.CardKind

/** The link in the phone's notification settings for the app: opens the app at its own. */
class NotificationSettingsLink : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (application as FortySeahApplication).model.pages.open(CardKind.NOTIFICATIONS)
        startActivity(toFront(FortySeahActivity::class.java))
        finish()
    }
}
