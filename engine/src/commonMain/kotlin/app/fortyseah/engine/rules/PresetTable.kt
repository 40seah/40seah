package app.fortyseah.engine.rules

/**
 * Every preset's ruling on every rule, with its sources: docs/presets/presets.md, built in as [PRESET_TABLE] (ADR
 * 0083). A row is a rule, a cell a preset's ruling; a child leaves out a cell its root gives.
 */
class PresetTable private constructor(
    /** The presets, in the table's order. */
    val columns: List<Column>,
    val topics: List<Topic>,
) {
    /** A preset's column: its [name] heads its cells, and [title] and [intro] open its own doc. */
    class Column(
        val preset: PresetId,
        val name: String,
        val title: String,
        val intro: List<String>,
    )

    /** A heading over rows, with each preset's [notes] after them. */
    class Topic(
        val heading: String,
        val rows: List<Row>,
        val notes: Map<PresetId, List<String>>,
    )

    /**
     * A rule's row, or one of a ruling fixed in code when [rule] is null; [cells] holds only the cells written, and
     * [leaves] is what a cell of it may leave to her rav: its rule's question, or what the heading of a fixed row names.
     */
    class Row(
        val label: String,
        val rule: Rule?,
        val leaves: LeftToRav?,
        val cells: Map<PresetId, Cell>,
    )

    /** A preset's ruling: its [value] in words, naming in code the [option] it has, and its sources. */
    class Cell(
        val value: String,
        val option: String?,
        val holds: String,
        val otherwise: String,
    )

    /** [preset]'s cell in [row]: its own, or else its root's; null where neither has one. */
    fun cell(
        row: Row,
        preset: PresetId,
    ): Cell? = row.cells[preset] ?: preset.root?.let { cell(row, it) }

    private val rows = topics.flatMap { it.rows }

    /**
     * Whose ruling [preset] has on [rule]: its own, or its root's where it has no cell or one that [AS_THE_ROOT] opens;
     * null where its value is [MOOT].
     */
    fun ruledBy(
        rule: Rule,
        preset: PresetId,
    ): PresetId? {
        val row = rows.first { it.rule == rule }
        if (MOOT in checkNotNull(cell(row, preset)).value) return null
        return generateSequence(preset) { it.root }.first { row.cells[it]?.value?.startsWith(AS_THE_ROOT) == false }
    }

    /** What [preset]'s cells leave to her rav ([LEFT_TO_HER_RAV]). */
    fun leftToRav(preset: PresetId): Set<LeftToRav> = left.getValue(preset)

    private val left: Map<PresetId, Set<LeftToRav>> by lazy {
        PresetId.entries.associateWith { preset ->
            rows
                .filter { row -> cell(row, preset)?.value?.contains(LEFT_TO_HER_RAV) == true }
                .mapNotNull { it.leaves }
                .toSet()
        }
    }

    /** [preset]'s value of every rule, by [SettingsCodec.rules]' stored names. */
    fun values(preset: PresetId): Map<Rule, String> =
        rows
            .mapNotNull { row -> row.rule?.let { it to checkNotNull(cell(row, preset)?.option) } }
            .toMap()

    companion object {
        private val presetHeading = Regex("## Preset `([a-z-]+)`: (.+)")
        private val ruleRow = Regex("### `([a-z0-9.-]+)`: (.+)")

        /** A fixed ruling's row; the key at its end, in backticks, names what its cells may leave to her rav. */
        private val fixedRow = Regex("### Fixed in code: (.+?)(?: \\(`([a-z0-9-]+)`\\))?")
        private val note = Regex("### Note: `([a-z-]+)`")
        private val cellStart = Regex("- `([a-z-]+)`: (.+)")
        private const val TITLE = "Title: "
        private const val HOLDS = "  - Who holds it:"
        private const val OTHERWISE = "  - Who holds otherwise:"

        /** A cell's words for a ruling left to her rav, the stricter side kept meanwhile where it is a question. */
        internal const val LEFT_TO_HER_RAV = "left to her rav"

        /** How a child's cell opens that has no ruling of its own, only a note, such as of a search that found none. */
        private const val AS_THE_ROOT = "As the root"

        /** A cell's word for a value that does nothing in its preset, where another rule decides. */
        private const val MOOT = "moot"

        /** An option as the code names it, in backticks: `DAY_30`. */
        private val optionCode = Regex("`([A-Z][A-Z0-9_]*)`")

        /** The table in [lines]; throws [IllegalArgumentException] at a rule, preset or option the code lacks. */
        fun parse(lines: List<String>): PresetTable = Reader(lines).read()

        private fun preset(key: String): PresetId =
            PresetId.of(key).also { require(it != PresetId.CUSTOM) { "Custom has no column" } }

        /** The question or the line a fixed row names by [key]. */
        private fun leftToRav(key: String): LeftToRav =
            requireNotNull((RavQuestion.entries + RavLine.entries).find { SettingsCodec.optionKey(it.name) == key }) {
                "Nothing is left to her rav as $key"
            }

        /** The one option of [rule] that [value] names; every code it names must be one of the rule's options. */
        private fun option(
            rule: Rule,
            value: String,
        ): String {
            val named = optionCode.findAll(value).map { SettingsCodec.optionKey(it.groupValues[1]) }.toList()
            named.forEach { require(it in rule.options) { "${rule.key}: no option $it" } }
            return requireNotNull(named.distinct().singleOrNull()) { "${rule.key}: names no one option: $value" }
        }
    }

    /** Reads the lines in order: columns, then topics. Hand-written, as no library the app has reads this Markdown. */
    private class Reader(
        lines: List<String>,
    ) {
        private val lines = lines.dropWhile { presetHeading.matchEntire(it) == null }
        private var at = 0

        fun read(): PresetTable {
            val columns = generateSequence { column() }.toList()
            val topics = generateSequence { topic() }.toList()
            require(at == lines.size) { "Not a heading of the table: ${lines[at]}" }
            val presets = columns.map { it.preset }
            require(presets.sorted() == PresetId.bases.sorted()) { "The columns are not the presets: $presets" }
            val rows = topics.flatMap { it.rows }
            val rules = rows.mapNotNull { it.rule }
            require(rules.sortedBy { it.key } == SettingsCodec.rules.sortedBy { it.key }) {
                "Every rule needs one row: ${rules.map { it.key }}"
            }
            rows.filter { it.rule != null }.forEach { row ->
                presets.filter { it.root == null }.forEach { root ->
                    require(root in row.cells) { "${root.key} has no cell for ${row.rule?.key}" }
                }
            }
            return PresetTable(columns, topics)
        }

        private fun column(): Column? {
            val heading = presetHeading.matchEntire(lines.getOrNull(at) ?: return null) ?: return null
            at++
            val title = skipBlank()
            require(title != null && title.startsWith(TITLE)) { "No title under ${heading.value}" }
            at++
            return Column(preset(heading.groupValues[1]), heading.groupValues[2], title.removePrefix(TITLE), text())
        }

        private fun topic(): Topic? {
            val heading = lines.getOrNull(at)?.takeIf { it.startsWith("## ") } ?: return null
            at++
            val rows = generateSequence { row() }.toList()
            val notes = generateSequence { topicNote() }.toMap()
            require(rows.isNotEmpty()) { "No rows under $heading" }
            return Topic(heading.removePrefix("## "), rows, notes)
        }

        private fun row(): Row? {
            val line = skipBlank() ?: return null
            val keyed = ruleRow.matchEntire(line)
            val rule = keyed?.let { SettingsCodec.rule(it.groupValues[1]) }
            val fixed = fixedRow.matchEntire(line)
            val label = (keyed?.groupValues?.get(2) ?: fixed?.groupValues?.get(1)) ?: return null
            val named = fixed?.run { groupValues[2] }.orEmpty()
            val leaves = rule?.question ?: named.ifEmpty { null }?.let(::leftToRav)
            at++
            val cells = generateSequence { cell(rule) }.toList()
            require(cells.isNotEmpty()) { "No cells: $line" }
            require(cells.map { it.first }.distinct().size == cells.size) { "A preset with two cells: $line" }
            return Row(label, rule, leaves, cells.toMap())
        }

        private fun cell(rule: Rule?): Pair<PresetId, Cell>? {
            val start = cellStart.matchEntire(skipBlank() ?: return null) ?: return null
            val value = start.groupValues[2]
            val where = "${rule?.key ?: "fixed"} ${start.groupValues[1]}"
            at++
            val holds = part(HOLDS, where)
            val otherwise = part(OTHERWISE, where)
            require(holds.isNotEmpty() && (rule == null || otherwise.isNotEmpty())) { "$where: its sources" }
            return preset(start.groupValues[1]) to Cell(value, rule?.let { option(it, value) }, holds, otherwise)
        }

        /** The text after [label] on the next line, which must start with it. */
        private fun part(
            label: String,
            where: String,
        ): String {
            val line = lines.getOrNull(at)
            require(line != null && line.startsWith(label)) { "$where: no \"${label.trim()}\" line" }
            at++
            return line.removePrefix(label).trim()
        }

        private fun topicNote(): Pair<PresetId, List<String>>? {
            val match = note.matchEntire(skipBlank() ?: return null) ?: return null
            at++
            return preset(match.groupValues[1]) to text()
        }

        /** The lines up to the next heading, without the blank lines around them. */
        private fun text(): List<String> {
            val end = (at until lines.size).firstOrNull { lines[it].startsWith("#") } ?: lines.size
            return lines
                .subList(at, end)
                .also { at = end }
                .dropWhile(String::isBlank)
                .dropLastWhile(String::isBlank)
        }

        /** The next line that is not blank, or null at the end; [at] stays on it. */
        private fun skipBlank(): String? {
            while (at < lines.size && lines[at].isBlank()) at++
            return lines.getOrNull(at)
        }
    }
}
