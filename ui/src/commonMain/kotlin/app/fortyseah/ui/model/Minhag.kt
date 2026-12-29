package app.fortyseah.ui.model

import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.ZmanimTable

/** Whether the calendar's times differ between [a] and [b]; dawn, a rule of the preset or of her rav, is not one. */
fun timesDiffer(
    a: TimeRules,
    b: TimeRules,
): Boolean = ZmanimTable.rows(a, b).values.any { it != null }

/** Whether she set a time of the calendar herself: one that differs from her minhag's. */
val HalachicSettings.hasOwnTimes: Boolean
    get() = timesDiffer(time, Presets.of(base).time)

/** Whether Custom [settings] differ from their base by her own edits: a rule or a time, not her rav's answers. */
fun HalachicSettings.editedFromBase(): Boolean {
    val ownRows = SettingsCodec.rows(this) - SettingsCodec.PRESET - SettingsCodec.BASE
    return ownRows.values.any { it != null } || hasOwnTimes
}
