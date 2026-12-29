package app.fortyseah.design.parts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color

/** What a tapped term or line opens: a [title] over a [body], whose own marked terms open further pages. */
data class Explanation(
    val title: String,
    val body: String,
)

/** One page of the explanation card. [term] is the term it explains, which its body never marks again. */
class ExplainPage(
    val term: String? = null,
    val explanation: @Composable () -> Explanation,
)

/** An app's terms by key: a term's page, or null for a key it does not know, whose words then show plain. */
fun interface Glossary {
    fun page(term: String): ExplainPage?
}

/** Opens a page of explanation: over the app in a bottom card, or in place of a bottom card's content. */
fun interface Explainer {
    fun open(page: ExplainPage)
}

/** The explainer where a piece is drawn, to open a page from a tap of its own, such as Today's status word. */
val LocalExplainer = staticCompositionLocalOf<Explainer?> { null }

private val LocalGlossary = staticCompositionLocalOf { Glossary { null } }

/** Told whenever a page opens, in a card of its own or in place. */
private val LocalOnOpen = staticCompositionLocalOf { {} }

/** A term in text: `[the words shown](term_key)`. Not `AnnotatedString.fromHtml`, which only Android has. */
private val MARK = Regex("""\[([^\]]+)]\(([a-z0-9_]+)\)""")

/** [text] with its marks taken out, the words alone, for what is read aloud or shown outside a [TermText]. */
fun plainTerms(text: String): String = text.replace(MARK, "$1")

/** The terms [text] marks, by key, for checking every mark against a [Glossary]. */
fun markedTerms(text: String): List<String> = MARK.findAll(text).map { it.groupValues[2] }.toList()

/** The words [text] marks as [term], if it marks it, such as a term's name inside a longer line. */
fun termWords(
    text: String,
    term: String,
): String? =
    MARK
        .findAll(text)
        .firstOrNull { it.groupValues[2] == term }
        ?.groupValues
        ?.get(1)

/**
 * Which terms a page has underlined: each only where it first appears, so a page never fills with links. A text
 * claims a term while it shows it; when one lets go, [freed] has every text on the page claim again.
 */
private class TermClaims(
    page: String?,
) {
    private val owners = HashMap<String, Any>().apply { page?.let { put(it, Unit) } }
    var freed by mutableIntStateOf(0)
        private set

    fun claim(
        term: String,
        owner: Any,
    ): Boolean = owners.getOrPut(term) { owner } === owner

    fun release(owner: Any) = owners.values.removeAll { it === owner }

    fun leave(owner: Any) {
        if (release(owner)) freed++
    }
}

private val LocalTermClaims = staticCompositionLocalOf { TermClaims(null) }

/** [content] as a page of its own, whose terms are underlined where they first appear on it, whatever is under it. */
@Composable
fun TermPage(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalTermClaims provides remember { TermClaims(null) }, content = content)

/**
 * [content], whose marked terms open their [glossary] pages in a bottom card over the app, telling [onOpen]. The
 * app's root has one; a bottom card shows its pages in place of its content.
 */
@Composable
fun Explained(
    glossary: Glossary,
    onOpen: () -> Unit,
    content: @Composable () -> Unit,
) {
    var shown by remember { mutableStateOf<ExplainPage?>(null) }
    val opened by rememberUpdatedState(onOpen)
    val explainer =
        remember {
            Explainer {
                shown = it
                opened()
            }
        }
    CompositionLocalProvider(
        LocalGlossary provides glossary,
        LocalExplainer provides explainer,
        LocalOnOpen provides { opened() },
    ) {
        TermPage(content)
        shown?.let { start -> ExplainingSheet({ shown = null }, start) {} }
    }
}

/**
 * A bottom card's content, or the page a term in it opened, with Back to the one before. Started on [start], it is
 * the card of explanations itself, and the first page's Close sends the card away by [onClose].
 */
@Composable
internal fun ExplanationHost(
    start: ExplainPage?,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    val pages = remember { mutableStateListOf<ExplainPage>().apply { start?.let(::add) } }
    val opened by rememberUpdatedState(LocalOnOpen.current)
    val explainer =
        remember {
            Explainer {
                pages.add(it)
                opened()
            }
        }
    // Keeps what the content saved, such as its scroll and an open row, for when Back comes back to it.
    val saved = rememberSaveableStateHolder()
    CompositionLocalProvider(LocalExplainer provides explainer) {
        val page = pages.lastOrNull()
        if (page == null) {
            saved.SaveableStateProvider(CONTENT) { TermPage(content) }
        } else {
            val closes = start != null && pages.size == 1
            ExplanationPage(page, closes) { if (closes) onClose() else pages.removeAt(pages.lastIndex) }
        }
    }
}

/** One page of explanation: its title under Close or Back, then its body, its own term never underlined. */
@Composable
private fun ExplanationPage(
    page: ExplainPage,
    closes: Boolean,
    onBack: () -> Unit,
) {
    val explanation = page.explanation()
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).pagePadding(),
        verticalArrangement = Arrangement.spacedBy(Space.Medium),
    ) {
        PageHeader(explanation.title, onBack, sheet = true, closes = closes)
        CompositionLocalProvider(LocalTermClaims provides remember(page) { TermClaims(page.term) }) {
            TermText(
                explanation.body,
                MaterialTheme.typography.bodyLarge,
                color(LocalPalette.current.text),
                Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Text whose marked terms are underlined where they first appear on the page, each opening its explanation when
 * tapped. A term the glossary does not know, or one underlined already, shows as plain words.
 */
@Composable
fun TermText(
    text: String,
    style: TextStyle,
    ink: Color,
    modifier: Modifier = Modifier,
    align: TextAlign? = null,
) {
    val explainer = LocalExplainer.current
    val glossary = LocalGlossary.current
    val claims = LocalTermClaims.current
    val owner = remember { Any() }
    DisposableEffect(claims) { onDispose { claims.leave(owner) } }
    // Claimed again each time, after any text let go, so a term goes to the first text on the page that shows it.
    claims.freed
    claims.release(owner)
    val links =
        TextLinkStyles(linkStyle, pressedStyle = SpanStyle(background = color(LocalPalette.current.surfaceMuted)))
    val linked = mutableSetOf<String>()
    val shown =
        buildAnnotatedString {
            var at = 0
            MARK.findAll(text).forEach { mark ->
                append(text, at, mark.range.first)
                val (words, term) = mark.destructured
                val page = explainer?.let { glossary.page(term) }
                if (page != null && term !in linked && claims.claim(term, owner)) {
                    linked += term
                    withLink(LinkAnnotation.Clickable(term, links) { explainer.open(page) }) { append(words) }
                } else {
                    append(words)
                }
                at = mark.range.last + 1
            }
            append(text, at, text.length)
        }
    // Read only by a showcase's finger, so a text that moves is not drawn again for it.
    var laidOut by remember { mutableStateOf<TextLayoutResult?>(null) }
    val tapped =
        shown.getLinkAnnotations(0, shown.length).fold(modifier) { words, link ->
            val term = link.item as LinkAnnotation.Clickable
            words.showcased(term.tag, area = { laidOut?.startOf(link) }) { term.linkInteractionListener?.onClick(term) }
        }
    Text(shown, tapped, color = ink, style = style, textAlign = align, onTextLayout = { laidOut = it })
}

/** Where [words] are, or as many of them as fit on the line they start on. */
private fun TextLayoutResult.startOf(words: AnnotatedString.Range<*>): Rect {
    val end = minOf(words.end, getLineEnd(getLineForOffset(words.start), visibleEnd = true))
    return getPathForRange(words.start, end).getBounds()
}

/** A term's plain underline, in the text's own color. */
private val linkStyle = SpanStyle(textDecoration = TextDecoration.Underline)

/** The key of what a card saved under its explanations, a type the phone can save. */
private const val CONTENT = "content"
