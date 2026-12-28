package app.fortyseah.shell

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import app.fortyseah.design.model.Palette
import app.fortyseah.design.phone.PhoneDisplay
import app.fortyseah.design.text.LocalUses24HourClock
import app.fortyseah.design.theme.FortySeahTheme
import app.fortyseah.design.theme.LocalReduceMotion

/** What an app draws its screens in: its theme, [dark] or as the phone is if null, and what the phone's [display] sets. */
@Composable
fun AppTheme(
    display: PhoneDisplay,
    inFront: Boolean,
    dark: Boolean? = null,
    palette: (dark: Boolean) -> Palette = Palette::of,
    content: @Composable () -> Unit,
) {
    // The phone's clock setting can change while another app is in front, so it is read again on the way back.
    val uses24HourClock = remember(inFront) { display.uses24HourClock }
    CompositionLocalProvider(
        LocalReduceMotion provides display.reduceMotion,
        LocalUses24HourClock provides uses24HourClock,
    ) { FortySeahTheme(dark ?: isSystemInDarkTheme(), palette, content) }
}
