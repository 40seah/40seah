package app.fortyseah.ui.today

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
import app.fortyseah.ui.model.ReleaseNotes
import app.fortyseah.ui.model.WhatsNew
import app.fortyseah.ui.model.changelog
import app.fortyseah.ui.repositoryFile
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.whats_new
import app.fortyseah.ui.res.whats_new_all
import app.fortyseah.ui.res.whats_new_beta
import app.fortyseah.ui.res.whats_new_in
import org.jetbrains.compose.resources.stringResource

/** The notes of [update] in the app's language, in a card that rises over the page; with none, it closes at once. */
@Composable
fun WhatsNewSheet(
    update: WhatsNew,
    onClose: () -> Unit,
) {
    val language = appLanguageOf(LocalLocale.current.language)
    val notes by produceState<List<ReleaseNotes>?>(null, update, language) {
        value = notesOf(update, language).also { if (it.isEmpty()) onClose() }
    }
    val shown = notes?.takeIf { it.isNotEmpty() } ?: return
    val one = shown.singleOrNull()
    BottomSheet(
        onClose,
        if (one != null) stringResource(Res.string.whats_new_in, one.version) else stringResource(Res.string.whats_new),
    ) { WhatsNewList(shown, language) }
}

/** The card's content: a beta's note, each release's items, under its version when there are several, then a link. */
@Composable
internal fun ColumnScope.WhatsNewList(
    notes: List<ReleaseNotes>,
    language: String,
) {
    if (notes.first().beta) Note(stringResource(Res.string.whats_new_beta))
    notes.forEach { release ->
        Section(release.version.takeIf { notes.size > 1 }) { release.items.forEach { ListRow(it) } }
    }
    val open = linkOpener()
    LinkLine(
        stringResource(Res.string.whats_new_all),
        { val _ = open(repositoryFile(changelog(language))) },
        Modifier.align(Alignment.CenterHorizontally),
    )
}

/** [update]'s notes in [language], from the changelogs the build puts among the app's files (ui/build.gradle.kts). */
internal suspend fun notesOf(
    update: WhatsNew,
    language: String,
): List<ReleaseNotes> = update.notes(Res.readBytes("files/${changelog(language)}").decodeToString())
