package app.fortyseah.testing

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.service.notification.StatusBarNotification
import androidx.test.platform.app.InstrumentationRegistry
import app.fortyseah.zmanim.instantIn
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** An alarm the phone holds: when it goes, for how long after it may, and whether it [wakes] a phone that sleeps. */
data class HeldAlarm(
    val at: Instant,
    /** None for the exact moment. */
    val window: Duration,
    val wakes: Boolean = true,
)

/** A test on an Android phone, run by `docker/dev.sh devicetest`: what the phone holds for the app, and what it shows. */
abstract class PhoneTest {
    private val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
    protected val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val notifications = context.getSystemService(NotificationManager::class.java)
    protected val phoneZone: TimeZone get() = TimeZoneContext.System.currentTimeZone()

    @BeforeTest
    fun allowNotifications() =
        automation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)

    @AfterTest
    fun closeNotifications() = notifications.cancelAll()

    protected fun showing(): List<StatusBarNotification> = notifications.activeNotifications.toList()

    protected fun <T> onMain(block: suspend CoroutineScope.() -> T): T =
        runBlocking { withContext(Dispatchers.Main, block) }

    /** What the phone answers a [command] of its shell. */
    protected fun shell(command: String): String {
        val answer = automation.executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(answer).use { it.reader().readText() }
    }

    /** The alarms the phone holds for [action], in order. Android tells them only in its own report. */
    protected fun alarms(action: String): List<HeldAlarm> {
        val report = shell("dumpsys alarm")
        // A held alarm's tag comes before its type; the lists of past ones have them the other way round.
        return Regex("""tag=\*(w?)alarm\*:${Regex.escape(action)}\s+type=\w+ origWhen=(\S+) (\S+) window=\+?(\S+)""")
            .findAll(report)
            .map { found ->
                val (wakes, date, time, window) = found.destructured
                HeldAlarm(
                    LocalDateTime.parse("${date}T$time").instantIn(phoneZone),
                    if (window == "0") Duration.ZERO else Duration.parse(window),
                    wakes = wakes.isNotEmpty(),
                )
            }.sortedBy { it.at }
            .toList()
    }

    /** The codes of the alarms that the app set last, as it stores them. */
    protected fun codes(): Set<String> =
        context
            .getSharedPreferences("alarms", Context.MODE_PRIVATE)
            .getStringSet("codes", emptySet())
            .orEmpty()

    /** What the phone keeps for [intent] under [code], such as an alarm's; null when it keeps nothing. */
    protected fun kept(
        intent: Intent,
        code: Int,
    ): PendingIntent? =
        PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)

    /** Has [operation] do what the phone would, and waits until the app is done with it. */
    protected fun goOff(operation: PendingIntent) =
        runBlocking {
            val done = CompletableDeferred<Unit>()
            operation.send(context, 0, null, { _, _, _, _, _ -> done.complete(Unit) }, Handler(Looper.getMainLooper()))
            done.await()
        }

    /** Has [alarm] go off as an alarm or a button that the version before an update left on the phone. */
    protected fun goOffFromBefore(alarm: Intent) {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        goOff(PendingIntent.getBroadcast(context, SYNTHETIC, alarm.putExtra("id", SYNTHETIC), flags))
    }

    /** Has the alarm [show] go off once what it is about is over, which shows nothing, and then before that. */
    protected fun assertShowsOnlyUntilItIsOver(show: Intent) {
        fun goOffEnding(ends: Instant) =
            goOffFromBefore(
                Intent(show)
                    .putExtra("text", "Synthetic")
                    .putExtra("public", "Synthetic")
                    .putExtra("ends", ends.toEpochMilliseconds()),
            )
        goOffEnding(Clock.System.now() - 1.hours)
        assertEquals(emptyList(), showing())
        goOffEnding(Clock.System.now() + 1.hours)
        assertEquals(SYNTHETIC, showing().single().id)
    }

    protected companion object {
        /** The code of an alarm that no app plans. */
        const val SYNTHETIC = 2
    }
}
