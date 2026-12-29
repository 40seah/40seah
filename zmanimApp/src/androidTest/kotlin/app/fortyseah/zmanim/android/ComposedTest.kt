package app.fortyseah.zmanim.android

import android.content.ComponentCallbacks
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.platform.LocalLocale
import app.fortyseah.design.phone.AndroidLanguage
import app.fortyseah.design.text.appLanguageOf
import app.fortyseah.design.text.timeText
import app.fortyseah.luach.ui.text.title
import app.fortyseah.testing.PhoneTest
import app.fortyseah.zmanim.AlertOf
import app.fortyseah.zmanim.android.widget.composed
import app.fortyseah.zmanim.ui.text.leftText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The app's texts, read as a widget reads them. The phone is in English. */
class ComposedTest : PhoneTest() {
    private val phone = AndroidLanguage(context)

    private fun <T> read(
        uses24HourClock: Boolean = false,
        content: @Composable () -> T,
    ): T = onMain { composed(context, uses24HourClock, content) }

    /** Chooses the app's language, null for the phone's own, and waits until the phone has told the app. */
    private fun choose(language: String?) {
        if (language == phone.language) return
        val told = CompletableDeferred<Unit>()
        val listener =
            object : ComponentCallbacks {
                override fun onConfigurationChanged(newConfig: Configuration) {
                    told.complete(Unit)
                }

                @Deprecated("Deprecated in Java")
                override fun onLowMemory() = Unit
            }
        context.registerComponentCallbacks(listener)
        phone.chooseLanguage(language)
        val wasTold = runBlocking { withTimeoutOrNull(LIMIT) { told.await() } }
        context.unregisterComponentCallbacks(listener)
        assertNotNull(wasTold, "the phone did not tell the app of its language, $language, in $LIMIT")
    }

    @Test
    fun aTextIsReadWithNoScreenOpen() {
        val texts =
            mapOf(
                "en" to listOf("in 42\u00A0min", "Sefiras HaOmer"),
                "he" to listOf("בעוד 42\u00A0דק׳", "ספירת העומר"),
                "yi" to listOf("אין 42\u00A0מינוט", "ספירת העומר"),
            )
        val before = phone.language
        try {
            for ((language, expected) in texts) {
                choose(language)
                val given = read { listOf(leftText(42.minutes, isShort = true), stringResource(AlertOf.OfOmer.title)) }
                assertEquals(expected, given)
                assertEquals(language, read { appLanguageOf(LocalLocale.current.language) })
            }
        } finally {
            choose(before)
        }
    }

    @Test
    fun aTimeGoesByTheClockItIsGiven() {
        val time = LocalTime(16, 29)
        assertEquals("16:29", read(uses24HourClock = true) { timeText(time) })
        assertEquals("4:29\u00A0PM", read(uses24HourClock = false) { timeText(time) })
    }

    @Test
    fun itLeavesNothingRunning() {
        val state = mutableIntStateOf(0)
        var runs = 0
        var isOver = false
        read {
            DisposableEffect(Unit) { onDispose { isOver = true } }
            runs++
            state.intValue
        }
        onMain {
            state.intValue = 1
            Snapshot.sendApplyNotifications()
        }
        // A second turn of the main thread, for whatever the first one set off.
        onMain { }
        assertEquals(1, runs)
        assertTrue(isOver)
    }

    private companion object {
        val LIMIT = 30.seconds
    }
}
