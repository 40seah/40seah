package app.fortyseah.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.use
import app.fortyseah.data.LocalStore
import app.fortyseah.data.openDriver
import app.fortyseah.engine.place.Place
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.ui.calendar.CalendarScreen
import app.fortyseah.ui.settings.SettingCard
import app.fortyseah.ui.settings.SettingsScreen
import app.fortyseah.ui.setup.FirstRun
import app.fortyseah.ui.theme.FortySeahTheme
import app.fortyseah.ui.zmanim.ZmanimScreen
import kotlinx.datetime.LocalDate
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Renders the Calendar, Zmanim and Settings tabs, a setting card and a first-run step, in English and Hebrew, to
 * ui/build/screenshots for a person to look at. Rendering them at all also checks that every text they use
 * exists and every layout measures.
 */
@OptIn(ExperimentalComposeUiApi::class)
class TabsScreenshotTest {
    private val brooklyn = Place(40.6501, -73.9496, "America/New_York", label = "Brooklyn, NY")
    private val out = File(System.getProperty("fortyseah.screenshots") ?: "build/screenshots").also { it.mkdirs() }
    private val savedLocale = Locale.getDefault()
    private val file = File.createTempFile("fortyseah-shots", ".db").also { it.delete() }
    private val now = Instant.parse("2026-12-11T17:00:00Z")
    private val clock =
        object : Clock {
            override fun now(): Instant = now
        }
    private val store = LocalStore(openDriver(file.absolutePath), clock)
    private val platform = object : Platform {}

    @AfterTest
    fun cleanUp() {
        Locale.setDefault(savedLocale)
        file.delete()
    }

    private fun model(): AppModel {
        store.entries.add(EntryType.SIGHTING, Instant.parse("2026-11-29T15:00:00Z"), brooklyn)
        store.entries.add(EntryType.HEFSEK, Instant.parse("2026-12-03T20:00:00Z"), brooklyn)
        store.entries.add(EntryType.MIKVAH, Instant.parse("2026-12-11T01:00:00Z"), brooklyn)
        return AppModel(store, platform, clock).also {
            it.currentPlace = brooklyn
            it.setHomePlace(brooklyn)
        }
    }

    private fun render(
        name: String,
        rtl: Boolean = false,
        dark: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        val image =
            ImageComposeScene(390 * SCALE, 844 * SCALE, Density(SCALE.toFloat())) {
                val direction = if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    FortySeahTheme(dark) { content() }
                }
            }.use { it.render() }
        val bytes = image.encodeToData(EncodedImageFormat.PNG)!!.bytes
        File(out, "$name.png").writeBytes(bytes)
        assertTrue(bytes.isNotEmpty())
    }

    private fun shots(
        suffix: String,
        rtl: Boolean,
    ) {
        val model = model()
        val today = LocalDate(2026, 12, 11)
        render("calendar-$suffix", rtl) {
            CalendarScreen(today, null, 0, { model.month(it, now) }, {})
        }
        render("zmanim-$suffix", rtl) {
            ZmanimScreen(model.zmanim(today, brooklyn, false), now, true, false, false, {}, {}, {}, {}, {})
        }
        render("zmanim-full-$suffix", rtl, dark = true) {
            ZmanimScreen(model.zmanim(today, brooklyn, true), now, true, true, false, {}, {}, {}, {}, {})
        }
        render("settings-$suffix", rtl) { SettingsScreen(model, platform) }
        model.choosePreset(PresetId.CUSTOM)
        model.open(Card(CardKind.CUSTOM))
        render("settings-custom-$suffix", rtl) { SettingCard(Card(CardKind.CUSTOM), model, platform) }
        render("settings-rule-$suffix", rtl) { SettingCard(Card(CardKind.RULE, "time.nightfall"), model, platform) }
        render("settings-past-periods-$suffix", rtl) { SettingCard(Card(CardKind.PAST_PERIODS), model, platform) }
        render("setup-places-$suffix", rtl) { FirstRun(SetupStep.PLACES, model, platform) }
        render("setup-ready-$suffix", rtl, dark = true) { FirstRun(SetupStep.READY, model, platform) }
    }

    @Test
    fun englishScreens() {
        Locale.setDefault(Locale.ENGLISH)
        shots("en", rtl = false)
    }

    @Test
    fun hebrewScreens() {
        Locale.setDefault(Locale.forLanguageTag("he"))
        shots("he", rtl = true)
    }

    private companion object {
        const val SCALE = 2
    }
}
