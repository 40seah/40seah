package app.fortyseah.ui

import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.PresetTable
import app.fortyseah.engine.rules.Presets

/** docs/presets/<preset>.md, one preset's view of the table in docs/presets/presets.md (ADR 0081). */
internal object PresetDocs {
    fun path(preset: PresetId): String = "docs/presets/${preset.key}.md"

    /** [preset]'s rows, its own cells or its root's, marking **override** where its value differs from its root's. */
    fun render(
        table: PresetTable,
        preset: PresetId,
    ): String =
        buildString {
            val column = table.columns.first { it.preset == preset }
            appendLine("<!-- Written from presets.md by docker/dev.sh gradle :ui:presetDocs; edit that, not this. -->")
            appendLine()
            appendLine("# ${column.title}")
            paragraphs(column.intro)
            table.topics.forEach { topic ->
                appendLine()
                appendLine("## ${topic.heading}")
                appendLine()
                appendLine("| Rule | Key | ${column.name} | Who holds it | Who holds otherwise |")
                appendLine("|---|---|---|---|---|")
                topic.rows.forEach { row ->
                    val cell = table.cell(row, preset) ?: return@forEach
                    val overrides = preset.root?.let { table.cell(row, it)?.option != cell.option } ?: false
                    val value = if (overrides) "**override** ${cell.value}" else cell.value
                    val key = row.rule?.let { "`${it.key}`" } ?: "fixed in code"
                    appendLine(
                        listOf(row.label, key, value, cell.holds, cell.otherwise).joinToString(" | ", "| ", " |"),
                    )
                }
                topic.notes[preset]?.let { paragraphs(it) }
            }
        }

    private fun StringBuilder.paragraphs(lines: List<String>) {
        appendLine()
        lines.forEach(::appendLine)
    }
}

/** Writes every preset's doc from the table: `docker/dev.sh gradle :ui:presetDocs`. */
fun main() =
    PresetId.bases.forEach {
        SourceScan.file(PresetDocs.path(it)).writeText(PresetDocs.render(Presets.table, it))
    }
