package app.fortyseah.zmanim.android.widget

import android.content.Context
import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Recomposer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocaleList
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.Density
import app.fortyseah.design.text.LocalUses24HourClock
import kotlinx.coroutines.Dispatchers

/**
 * What [content] gives, composed once on the main thread with no screen open, so that every text of the app can be used.
 * [context] is the app's or a receiver's: the language of the texts is the process's own.
 */
internal fun <T> composed(
    context: Context,
    uses24HourClock: Boolean,
    content: @Composable () -> T,
): T {
    // Never run, so nothing is composed again. An effect waits for the main thread, and is cancelled before it is free.
    val recomposer = Recomposer(Dispatchers.Main)
    val composition = Composition(NoNodes, recomposer)
    val configuration = context.resources.configuration
    // Only a screen gives the language, and Compose's public type hides that it can be given.
    val languages = LocalLocaleList as ProvidableCompositionLocal
    return try {
        buildList<T> {
            composition.setContent {
                CompositionLocalProvider(
                    LocalContext provides context,
                    LocalConfiguration provides configuration,
                    LocalDensity provides Density(context),
                    languages provides LocaleList(configuration.locales.toLanguageTags()),
                    LocalUses24HourClock provides uses24HourClock,
                ) { add(content()) }
            }
        }.single()
    } finally {
        composition.dispose()
        recomposer.cancel()
    }
}

/** What a composition of texts is built into: nothing, as they place nothing on a screen. */
private object NoNodes : AbstractApplier<Unit>(Unit) {
    override fun insertTopDown(
        index: Int,
        instance: Unit,
    ) = Unit

    override fun insertBottomUp(
        index: Int,
        instance: Unit,
    ) = Unit

    override fun remove(
        index: Int,
        count: Int,
    ) = Unit

    override fun move(
        from: Int,
        to: Int,
        count: Int,
    ) = Unit

    override fun onClear() = Unit
}
