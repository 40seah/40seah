package app.fortyseah.zmanim.android

import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import app.fortyseah.testing.HeldAlarm
import app.fortyseah.testing.PhoneTest
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.zmanim.Alert
import app.fortyseah.zmanim.AlertOf
import app.fortyseah.zmanim.LuachZman
import app.fortyseah.zmanim.Zman
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * What the phone is given of synthetic alerts. The names that an update has to find again on his phone are written out
 * here, never read from the code.
 */
class AlertDeliveryTest : PhoneTest() {
    private val app = context.applicationContext as ZmanimApplication
    private val show = Intent(SHOW).setClassName(context, RECEIVER)
    private val shema = Alert("synthetic-a", AlertOf.OfZman(LuachZman.LATEST_SHEMA), 20)
    private val sunset = Alert("synthetic-b", AlertOf.OfZman(Zman.SUNSET), 0)

    @BeforeTest
    fun start() {
        onMain {
            app.model.pickPlace(brooklyn)
            listOf(shema, sunset).forEach(app.model.alerts::save)
        }
        plan()
    }

    @AfterTest
    fun forget() {
        onMain { app.model.alerts.run { alerts.forEach(::remove) } }
        plan()
    }

    private fun plan() = runBlocking { app.planAhead().join() }

    private fun rings() = onMain { app.model.ringsAhead() }

    /** The exact alarms that the phone should hold. */
    private fun expected() = rings().map { HeldAlarm(it.at, window = Duration.ZERO) }

    @Test
    fun everyRingOfEightDaysHasAnExactAlarm() {
        assertTrue(rings().map { it.alert }.toSet() == setOf(shema, sunset) && rings().size > 8, "${rings()}")
        assertEquals(expected(), alarms(SHOW))
    }

    @Test
    fun oneTurnedOffOrDeletedHasNone() {
        onMain { app.model.alerts.save(shema.copy(isOn = false)) }
        plan()
        assertEquals(setOf(sunset), rings().map { it.alert }.toSet())
        assertEquals(expected(), alarms(SHOW))
        onMain { app.model.alerts.remove(sunset) }
        plan()
        assertEquals(emptyList(), alarms(SHOW))
    }

    @Test
    fun anAlertShowsWholeOnALockedPhone() {
        // One at its zman has no second line.
        val alert = onMain { app.notifications() }.first { it.text.body.isNotEmpty() }
        goOff(assertNotNull(kept(show, alert.key.hashCode())))
        val shown = showing().single()
        assertEquals(alert.key.hashCode(), shown.id)
        val notification = shown.notification
        assertEquals(Notification.VISIBILITY_PUBLIC, notification.visibility)
        assertEquals(alert.text.title, notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(alert.text.body, notification.extras.getString(Notification.EXTRA_TEXT))
        assertEquals("alerts", notification.channelId)
        assertNull(notification.publicVersion)
        assertNull(notification.actions)
        assertEquals(context.packageName, notification.contentIntent.creatorPackage)
        assertTrue(notification.contentIntent.isActivity)
    }

    @Test
    fun oneThatComesAfterTheZmanShowsNothing() {
        fun goOffEnding(ends: Instant) {
            val alarm = Intent(show).putExtra("text", "Synthetic").putExtra("ends", ends.toEpochMilliseconds())
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            goOff(PendingIntent.getBroadcast(context, SYNTHETIC, alarm.putExtra("id", SYNTHETIC), flags))
        }
        goOffEnding(Clock.System.now() - 1.hours)
        assertEquals(emptyList(), showing())
        goOffEnding(Clock.System.now() + 1.hours)
        assertEquals(SYNTHETIC, showing().single().id)
    }

    /** Only the phone itself may send what [WAKES] has, so this asks who gets each, then wakes the app as its own does. */
    @Test
    fun afterARestartOrATimeZoneChangeTheyAreSetAgain() {
        for (action in WAKES) {
            val woken =
                context.packageManager.queryBroadcastReceivers(
                    Intent(action).setPackage(context.packageName),
                    0,
                )
            assertEquals(listOf(RECEIVER), woken.map { it.activityInfo.name }, action)
        }
        runBlocking { app.alarms.replace { emptyList() } }
        assertEquals(emptyList(), alarms(SHOW))
        val renew = Intent("app.fortyseah.zmanim.action.RENEW_ALERTS").setClassName(context, RECEIVER)
        goOff(PendingIntent.getBroadcast(context, SYNTHETIC, renew, PendingIntent.FLAG_IMMUTABLE))
        assertEquals(expected(), alarms(SHOW))
    }

    private companion object {
        const val RECEIVER = "app.fortyseah.zmanim.android.AlertReceiver"
        const val SHOW = "app.fortyseah.zmanim.action.SHOW_ALERT"

        /** The code of an alert that he does not have. */
        const val SYNTHETIC = 2

        val WAKES =
            listOf(
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
                Intent.ACTION_TIMEZONE_CHANGED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_LOCALE_CHANGED,
                "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
            )
    }
}
