package app.fortyseah.shell

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import app.fortyseah.design.parts.BottomSheet
import app.fortyseah.design.parts.LinkLine
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.linkOpener
import app.fortyseah.design.text.appLanguageOf
import app.fortyseah.shell.res.Res
import app.fortyseah.shell.res.whats_new
import app.fortyseah.shell.res.whats_new_all
import app.fortyseah.shell.res.whats_new_beta
import app.fortyseah.shell.res.whats_new_in
import org.jetbrains.compose.resources.stringResource

/** The notes of [update] in the app's language, in a card that rises over the page; with none, it closes at once. */
@Composable
fun WhatsNewSheet(
    update: WhatsNew,
    changelogs: Changelogs,
    onClose: () -> Unit,
) {
    val language = appLanguageOf(LocalLocale.current.language)
    val notes by produceState<List<ReleaseNotes>?>(null, update, language) {
        value = changelogs.notes(update, language).also { if (it.isEmpty()) onClose() }
    }
    val shown = notes?.takeIf { it.isNotEmpty() } ?: return
    val one = shown.singleOrNull()
    BottomSheet(
        onClose,
        if (one != null) stringResource(Res.string.whats_new_in, one.version) else stringResource(Res.string.whats_new),
    ) { WhatsNewList(shown, changelogs.link(changelog(language))) }
}

/** The card's content: a beta's note, each release's items, under its version when there are several, then [link]. */
@Composable
fun ColumnScope.WhatsNewList(
    notes: List<ReleaseNotes>,
    link: String,
) {
    if (notes.first().beta) Note(stringResource(Res.string.whats_new_beta))
    notes.forEach { release ->
        Section(release.version.takeIf { notes.size > 1 }) { release.items.forEach { ListRow(it) } }
    }
    val open = linkOpener()
    LinkLine(
        stringResource(Res.string.whats_new_all),
        { val _ = open(link) },
        Modifier.align(Alignment.CenterHorizontally),
    )
}
