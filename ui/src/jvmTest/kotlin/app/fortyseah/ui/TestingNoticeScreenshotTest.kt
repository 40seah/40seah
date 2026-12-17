package app.fortyseah.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.testing.TestClock
import app.fortyseah.testing.TestPlaces.brooklyn
import app.fortyseah.testing.freshStore
import app.fortyseah.ui.parts.TestingNotice
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.testing_notice_title
import app.fortyseah.ui.settings.SettingCard
import org.jetbrains.compose.resources.stringResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

/** The testing notice on the Minhag card in each language, and that it draws nothing once a rav has reviewed. */
class TestingNoticeScreenshotTest : ScreenshotTests() {
    private val clock = TestClock(Instant.parse("2026-12-11T17:00:00Z"))

    private fun model() =
        AppModel(freshStore(clock), NoPlatform, clock).also {
            it.currentPlace = brooklyn
            it.setHomePlace(brooklyn)
            it.choosePreset(PresetId.CHASSIDISH)
        }

    /** The notice's title and the height in px of the column holding it, drawn with [reviewed]. */
    private fun noticeHeight(reviewed: Boolean): Pair<String, Int> =
        composed(300, 600, Density(1f)) { keep ->
            val title = stringResource(Res.string.testing_notice_title)
            Column(Modifier.onGloballyPositioned { keep(title to it.size.height) }) {
                TestingNotice(reviewed = reviewed)
            }
        }

    @Test
    fun theMinhagCardShowsTheNoticeInEveryLanguageLightAndDark() {
        for (tag in listOf("en", "he", "yi")) {
            inLanguage(tag) { suffix, rtl ->
                val model = model()
                lightAndDark("settings-minhag-notice-$suffix", rtl) {
                    SettingCard(Card(CardKind.MINHAG), model, NoPlatform)
                }
                val (title, height) = noticeHeight(reviewed = false)
                assertTrue(title.isNotBlank() && height > 0, "the notice is on screen in $tag")
            }
        }
    }

    @Test
    fun theNoticeDrawsNothingOnceARavHasReviewedThePresets() {
        assertEquals(0, noticeHeight(reviewed = true).second)
    }
}
