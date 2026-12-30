package app.fortyseah.zmanim.android

import app.fortyseah.shell.AlarmReceiver
import app.fortyseah.shell.AlarmStyle
import app.fortyseah.shell.toFront

/** What Android wakes for an alert, and for what the manifest lists. */
class AlertReceiver : AlarmReceiver()

/**
 * The alerts' alarms and notifications. What they say is no secret, so a locked phone shows them whole. Yesterday's
 * would say "Tonight", so one leaves once its zman has passed.
 */
internal val ALERTS =
    AlarmStyle(
        receiver = AlertReceiver::class.java,
        show = "app.fortyseah.zmanim.action.SHOW_ALERT",
        renew = "app.fortyseah.zmanim.action.RENEW_ALERTS",
        button = null,
        channel = "alerts",
        icon = { R.drawable.ic_stat_alert },
        color = R.color.notification,
        isPrivate = false,
        leavesWhenOver = true,
        open = { it.toFront(MainActivity::class.java) },
    )
