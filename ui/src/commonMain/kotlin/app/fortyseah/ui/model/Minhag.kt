package app.fortyseah.ui.model

import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.Rule
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.TimeRules

/** The calendar's times that differ between the two; dawn, a rule of the preset or of her rav, is not one. */
private fun TimeRules.timesUnlike(other: TimeRules): List<CalendarTime> =
    CalendarTime.entries.filter { it.stored(this) != it.stored(other) }

/** The times of the calendar she set herself: those that differ from her minhag's. */
private val HalachicSettings.ownTimes: List<CalendarTime>
    get() = time.timesUnlike(Presets.of(base).time)

/** Whether she changed a rule of Custom, her rav's answers aside. */
private val HalachicSettings.hasOwnRules: Boolean
    get() =
        isEditable &&
            (SettingsCodec.rows(this) - SettingsCodec.PRESET - SettingsCodec.BASE).values.any { it != null }

/** Whether Custom differs from its base by her own edits: a rule or a time, not her rav's answers. */
fun HalachicSettings.editedFromBase(): Boolean = hasOwnRules || ownTimes.isNotEmpty()

/** What another minhag changes: the calendar's times and the rules whose value in [to] is not the one in [from]. */
class MinhagChange(
    val from: HalachicSettings,
    val to: HalachicSettings,
) {
    val times: List<CalendarTime> = from.time.timesUnlike(to.time)
    val rules: List<Rule> = SettingsCodec.rules.filter { it.value(from) != it.value(to) }
    val size: Int get() = times.size + rules.size

    /** Those of [times] she set herself, which do not come back (ADR 0042). */
    val lostTimes: List<CalendarTime> get() = times.filter { it in from.ownTimes }

    /** Whether rules she changed wait under Custom, for her to go back to. */
    val keepsRules: Boolean get() = from.hasOwnRules && !to.isEditable
}
