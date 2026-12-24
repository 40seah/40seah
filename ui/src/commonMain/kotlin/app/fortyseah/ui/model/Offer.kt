package app.fortyseah.ui.model

import app.fortyseah.ui.Flag
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.notif_allow
import app.fortyseah.ui.res.offer_past_add
import app.fortyseah.ui.res.offer_past_body
import app.fortyseah.ui.res.offer_past_title
import app.fortyseah.ui.res.offer_reminders_body
import app.fortyseah.ui.res.offer_reminders_title
import org.jetbrains.compose.resources.StringResource

/** What the card at the top of Today can say, one at a time, the first that applies; [take] is on its button. None is offered without its [flag]. */
enum class Offer(
    val title: StringResource,
    val body: StringResource,
    val take: StringResource,
    val flag: Flag,
) {
    /** The phone let reminders come, and no longer does. */
    REMINDERS_OFF(
        Res.string.offer_reminders_title,
        Res.string.offer_reminders_body,
        Res.string.notif_allow,
        Flag.REMINDERS_CAME,
    ),

    /** Past start dates, once, after the first run. */
    PAST_PERIODS(
        Res.string.offer_past_title,
        Res.string.offer_past_body,
        Res.string.offer_past_add,
        Flag.PAST_PERIODS_OFFER,
    ),
}
