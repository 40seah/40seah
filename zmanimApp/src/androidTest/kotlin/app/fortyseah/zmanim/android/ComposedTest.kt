package app.fortyseah.zmanim.android

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.platform.LocalLocale
import app.fortyseah.design.text.appLanguageOf
import app.fortyseah.design.text.timeText
import app.fortyseah.luach.ui.text.title
import app.fortyseah.zmanim.AlertOf
import app.fortyseah.zmanim.android.widget.composed
import app.fortyseah.zmanim.ui.text.leftText
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** The app's texts, read as a widget reads them. */
class ComposedTest : ZmanimPhoneTest() {
    private fun <T> read(
        uses24HourClock: Boolean = false,
        content: @Composable () -> T,
    ): T = onMain { composed(context, uses24HourClock, content) }

    @Test
    fun aTextIsReadWithNoScreenOpen() {
        val texts =
            mapOf(
                "en" to listOf("in 42\u00A0min", "Sefiras HaOmer"),
                "he" to listOf("בעוד 42\u00A0דק׳", "ספירת העומר"),
                "yi" to listOf("אין 42\u00A0מינוט", "ספירת העומר"),
            )
        inEveryLanguage { language ->
            val given = read { listOf(leftText(42.minutes, isShort = true), stringResource(AlertOf.OfOmer.title)) }
            assertEquals(texts[language], given)
            assertEquals(language, read { appLanguageOf(LocalLocale.current.language) })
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
}
