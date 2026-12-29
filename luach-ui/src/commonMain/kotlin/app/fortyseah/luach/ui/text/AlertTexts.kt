package app.fortyseah.luach.ui.text

import androidx.compose.runtime.Composable
import app.fortyseah.design.res.date_line
import app.fortyseah.design.res.tab_today
import app.fortyseah.design.res.tonight
import app.fortyseah.design.text.Words
import app.fortyseah.design.text.clockTime
import app.fortyseah.design.text.nightDateText
import app.fortyseah.design.text.nightText
import app.fortyseah.design.text.read
import app.fortyseah.design.text.weekdayDateText
import app.fortyseah.design.text.weekdayText
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.alert_after_tzeis
import app.fortyseah.luach.ui.res.alert_at_the_time
import app.fortyseah.luach.ui.res.alert_before
import app.fortyseah.luach.ui.res.alert_omer_day
import app.fortyseah.luach.ui.res.alert_zman_at
import app.fortyseah.luach.ui.res.alerts
import app.fortyseah.luach.ui.res.at_tzeis
import app.fortyseah.luach.ui.res.omer_count
import app.fortyseah.places.Place
import app.fortyseah.shell.NotificationText
import app.fortyseah.shell.NotificationTime
import app.fortyseah.shell.NotificationTiming
import app.fortyseah.shell.PhoneNotification
import app.fortyseah.zmanim.Alert
import app.fortyseah.zmanim.AlertOf
import app.fortyseah.zmanim.Ring
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.ui.model.title
import app.fortyseah.zmanim.ui.text.minutesWords
import app.fortyseah.zmanim.ui.text.words
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/** The name of what an alert is of. */
val AlertOf.title: StringResource
    get() =
        when (this) {
            is AlertOf.OfZman -> zman.title
            AlertOf.OfOmer -> Res.string.omer_count
        }

/** How long before its zman an alert is, or after tzeis for the Omer: "20 minutes before", "At the time". */
val Alert.before: Words
    get() {
        val isOmer = of == AlertOf.OfOmer
        return if (minutes == 0) {
            Words(if (isOmer) Res.string.at_tzeis else Res.string.alert_at_the_time)
        } else {
            Words(if (isOmer) Res.string.alert_after_tzeis else Res.string.alert_before, minutesWords(minutes))
        }
    }

/** How an alert was set, with its shita where it has one of its own: "20 minutes before · Gra". */
val Alert.how: Words get() = checkNotNull(inLine(before, (of as? AlertOf.OfZman)?.shita?.words))

private fun inLine(vararg parts: Words?): Words? =
    parts.filterNotNull().reduceOrNull { line, part -> Words(DesignRes.string.date_line, line, part) }

/** The day a ring is on as he would say it [now]: "Today", "Friday", "Motzei Shabbos", or later "Tuesday, Mar 2". */
@Composable
fun ringDayText(
    ring: Ring,
    place: Place,
    now: Instant,
): String {
    val date = place.dateOf(ring.at)
    val today = place.dateOf(now)
    val isSoon = date < today.plusDays(DayOfWeek.entries.size)
    return when {
        date == today -> stringResource(DesignRes.string.tab_today)
        ring.isMotzeiShabbos -> if (isSoon) nightText(date) else nightDateText(date)
        else -> if (isSoon) weekdayText(date.dayOfWeek) else weekdayDateText(date)
    }
}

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
                listOfNotNull(
                    there(Words(Res.string.alert_zman_at, Words(of.title), time).read()),
                    inLine(alert.before.takeIf { alert.minutes > 0 }, ring.shita?.words)?.read(),
                )
            }

            AlertOf.OfOmer -> {
                val day = checkNotNull(ring.omer).day
                listOf(
                    Words(Res.string.alert_omer_day, Words(of.title), day).read(),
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
            notBefore = ring.notBefore,
            timing = NotificationTiming.EXACT_OR_EARLIER,
        )
    }
}

/** The name of the alerts' channel in the phone's settings. */
suspend fun alertChannelName(): String = getString(Res.string.alerts)

/** Android holds 500 alarms of an app at most. */
private const val MAX_HELD = 400
