package app.fortyseah.shell

import app.fortyseah.design.text.ENGLISH

/** One release's section of a changelog: its version and its items, in the file's order. */
data class ReleaseNotes(
    val version: String,
    val items: List<String>,
) {
    /** A beta: its micro release, the third number, is not 0, as in 0.1.3 but not 0.2.0. */
    val beta: Boolean get() = (version.split('.').getOrNull(2)?.toIntOrNull() ?: 0) != 0
}

/** An update to [running] from [seen], the version whose notes were last shown, if known: what "What's new" shows. */
data class WhatsNew(
    val running: String,
    val seen: String? = null,
) {
    /** The sections of [changelog]'s releases since [seen], newest first; only [running]'s when [seen] is unknown. */
    fun notes(changelog: String): List<ReleaseNotes> {
        val all = releases(changelog)
        val from = all.indexOfFirst { it.version == running }
        if (from < 0) return emptyList()
        val upTo = all.indexOfFirst { it.version == seen }.takeIf { it > from } ?: (from + 1)
        return all.subList(from, upTo).filter { it.items.isNotEmpty() }
    }
}

/** What there is to tell of once the app is at [running], when [seen] was last told of; null when nothing is new. */
fun updateSince(
    seen: String?,
    running: String,
): WhatsNew? = WhatsNew(running, seen).takeIf { running.isNotEmpty() && running != seen }

/**
 * Every release in a changelog, newest first: each `## <version>` heading and the `- ` items under it, up to the next.
 * The changelogs are the app's own files, plain enough that no Markdown library is needed for two kinds of line.
 */
fun releases(changelog: String): List<ReleaseNotes> =
    changelog.split(SECTION).drop(1).map { section ->
        val lines = section.lines()
        ReleaseNotes(lines.first().trim(), lines.filter { it.startsWith("- ") }.map { it.removePrefix("- ") })
    }

private val SECTION = Regex("^## ", RegexOption.MULTILINE)

/** A language's changelog, as both the repository and the app's files name it: CHANGELOG.md, CHANGELOG.he.md. */
fun changelog(language: String) = if (language == ENGLISH) "CHANGELOG.md" else "CHANGELOG.$language.md"

/** An app's changelogs: how to [read] the text of one by its file's name, and the [link] to it for the whole list. */
class Changelogs(
    private val read: suspend (file: String) -> String,
    private val linkTo: (file: String) -> String,
) {
    /** What [update] has to show, from the changelog in [language]; nothing when that has no release of it. */
    suspend fun notes(
        update: WhatsNew,
        language: String,
    ): List<ReleaseNotes> = update.notes(read(changelog(language)))

    /** Where all of [language]'s changelog is, for the row that ends the card. */
    fun link(language: String): String = linkTo(changelog(language))
}
