package app.fortyseah.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.linkOpener
import app.fortyseah.design.text.REPOSITORY
import app.fortyseah.design.text.repositoryFile
import app.fortyseah.shell.res.Res
import app.fortyseah.shell.res.about_license
import app.fortyseah.shell.res.about_privacy
import app.fortyseah.shell.res.about_source
import app.fortyseah.shell.res.about_version
import app.fortyseah.shell.res.whats_new
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val LINKS =
    listOf(
        Res.string.about_source to REPOSITORY,
        Res.string.about_privacy to repositoryFile("PRIVACY.md"),
    )

/**
 * About: the version, which hears a tap by [onVersion] if given, What's new from [changelogs], [report] with the app's
 * row to Report a problem, the app's own [links] and every app's, and the license, then what [more] the app adds.
 */
@Composable
fun AboutChoices(
    platform: PhoneApp,
    changelogs: Changelogs,
    report: @Composable () -> Unit,
    onVersion: (() -> Unit)? = null,
    links: List<Pair<StringResource, String>> = emptyList(),
    more: @Composable () -> Unit = {},
) {
    var whatsNew by remember { mutableStateOf(false) }
    val open = linkOpener()
    Section(null) {
        ListRow(
            stringResource(Res.string.about_version),
            value = platform.appVersion,
            onClick = onVersion,
            opens = false,
        )
        if (platform.release.isNotEmpty()) {
            ListRow(stringResource(Res.string.whats_new), onClick = { whatsNew = true })
        }
        report()
        (links + LINKS).forEach { (title, url) -> ListRow(stringResource(title), onClick = { val _ = open(url) }) }
    }
    Note(stringResource(Res.string.about_license))
    more()
    if (whatsNew) WhatsNewSheet(WhatsNew(platform.release), changelogs) { whatsNew = false }
}
