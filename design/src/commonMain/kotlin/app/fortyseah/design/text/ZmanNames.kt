package app.fortyseah.design.text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import app.fortyseah.design.res.Res
import app.fortyseah.design.res.allStringResources
import app.fortyseah.design.res.zman_candle_lighting
import app.fortyseah.design.res.zman_havdalah
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.RestTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** A calendar time's name, named by its zmanim table row (`zman_nightfall`). */
val CalendarTime.title: StringResource
    get() = Res.allStringResources.named(key)

/** The name of the time Shabbos or Yom Tov begins or ends. */
val RestTime.title: StringResource
    get() = if (begins) Res.string.zman_candle_lighting else Res.string.zman_havdalah

/** An app's own words for some of the zmanim, by the shared text each stands in for: none unless the app has any. */
val LocalZmanNames = staticCompositionLocalOf<Map<StringResource, String>> { emptyMap() }

/** The shared text [title] of a zman, its name or what it is, in the app's own words for the language on screen. */
@Composable
fun zmanName(title: StringResource): String = wordsText(Words(title))

/** The shared [text] of how a zman is found with its [value], such as "%1$s after sunset", in the app's own words. */
@Composable
fun zmanText(
    text: StringResource,
    value: String,
): String = wordsText(Words(text, value))

/** A shared [text] with its [values], each a String or [Words] of its own, for a screen or for where none is open. */
class Words(
    val text: StringResource,
    vararg val values: Any,
)

/** The [words] in the language on screen, and in the app's own where it has them. */
@Composable
fun wordsText(words: Words): String {
    val values = words.values.map { if (it is Words) wordsText(it) else "$it" }
    return LocalZmanNames.current[words.text]?.filledWith(values) ?: stringResource(words.text, *values.toTypedArray())
}

/** These words with no screen open, in the phone's language, and in the app's [own] where it has them. */
suspend fun Words.read(own: Map<StringResource, String>): String {
    val values = values.map { if (it is Words) it.read(own) else "$it" }
    return own[text]?.filledWith(values) ?: getString(text, *values.toTypedArray())
}

/** An app's own text with its [values], as the resources' own function, which is not public, fills theirs. */
private fun String.filledWith(values: List<String>): String =
    values.foldIndexed(this) { i, text, value -> text.replace("%${i + 1}\$s", value) }
