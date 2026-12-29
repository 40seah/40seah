package app.fortyseah.luach.ui.text

import app.fortyseah.design.res.date_line
import app.fortyseah.design.res.tonight
import app.fortyseah.design.text.Words
import app.fortyseah.design.text.clockTime
import app.fortyseah.design.text.read
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.alert_before
import app.fortyseah.luach.ui.res.alert_omer_day
import app.fortyseah.luach.ui.res.alert_zman_at
import app.fortyseah.luach.ui.res.alerts
import app.fortyseah.luach.ui.res.omer_count
import app.fortyseah.places.Place
import app.fortyseah.shell.NotificationText
import app.fortyseah.shell.NotificationTime
import app.fortyseah.shell.NotificationTiming
import app.fortyseah.shell.PhoneNotification
import app.fortyseah.zmanim.AlertOf
import app.fortyseah.zmanim.Ring
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.text.minutesWords
import app.fortyseah.zmanim.ui.text.words
import org.jetbrains.compose.resources.getString
import app.fortyseah.design.res.Res as DesignRes

/** What a [ring] says in the phone's [language], whole when it is locked too: the zman, its time, and how it was set. */
suspend fun alertText(
    ring: Ring,
    place: Place,
    language: String,
    uses24HourClock: Boolean,
): NotificationText {
    val alert = ring.alert

    /** With the city it is for, if that has a name. */
    fun there(words: String) = listOfNotNull(words, place.label).joinToString()

    suspend fun Words.read(): String = read(ownZmanNames(language))
    val lines =
        when (val of = alert.of) {
            is AlertOf.OfZman -> {
                val time = clockTime(ring.told, place.timeZone, uses24HourClock)
                val before = Words(Res.string.alert_before, minutesWords(alert.minutes)).takeIf { alert.minutes > 0 }
                val how = listOfNotNull(before, ring.shita?.words)
                listOfNotNull(
                    there(Words(Res.string.alert_zman_at, Words(of.zman.title), time).read()),
                    how.reduceOrNull { line, part -> Words(DesignRes.string.date_line, line, part) }?.read(),
                )
            }

            AlertOf.OfOmer -> {
                val day = checkNotNull(ring.omer).day
                listOf(
                    Words(Res.string.alert_omer_day, Words(Res.string.omer_count), day).read(),
                    there(Words(DesignRes.string.tonight).read()),
                )
            }
        }
    return NotificationText(lines.joinToString("\n"))
}

/** All that the phone is handed for his alerts, in its [language]. Main thread only, as the model is. */
suspend fun alertNotifications(
    model: LuachModel,
    language: String,
    uses24HourClock: Boolean,
): List<PhoneNotification> {
    val place = model.locations.place ?: return emptyList()
    return model.ringsAhead().take(MAX_HELD).map { ring ->
        PhoneNotification(
            key = "${ring.alert.id} ${ring.at.epochSeconds}",
            text = alertText(ring, place, language, uses24HourClock),
            at = NotificationTime.At(ring.at),
            until = ring.until,
            timing = NotificationTiming.EXACT_OR_EARLIER,
        )
    }
}

/** The name of the alerts' channel in the phone's settings. */
suspend fun alertChannelName(): String = getString(Res.string.alerts)

/** Android holds 500 alarms of an app at most. */
private const val MAX_HELD = 400
