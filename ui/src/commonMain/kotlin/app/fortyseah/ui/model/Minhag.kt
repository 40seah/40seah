package app.fortyseah.ui.model

import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.Rule
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.ZmanimTable

/** The times of the calendar she set herself: those that differ from her minhag's. */
private val HalachicSettings.ownTimes: List<CalendarTime>
    get() = ZmanimTable.unlike(time, Presets.of(base).time)

/** Whether she changed a rule of Custom, her rav's answers aside. */
private val HalachicSettings.hasOwnRules: Boolean
    get() =
        isEditable &&
            (SettingsCodec.rows(this) - SettingsCodec.PRESET - SettingsCodec.BASE).values.any { it != null }

/** Whether Custom differs from its base by her own edits: a rule or a time, not her rav's answers. */
fun HalachicSettings.editedFromBase(): Boolean = hasOwnRules || ownTimes.isNotEmpty()

/** Whether [rule] does nothing here, as another decides (ADR 0158); a rule she changed may make it count again. */
fun HalachicSettings.isMoot(rule: Rule): Boolean = Presets.table.ruledBy(rule, base) == null && !hasOwnRules

/**
 * What another minhag changes: the times and the rules whose value in [to] is not the one in [from], but for a rule that
 * does nothing in either ([isMoot]).
 */
class MinhagChange(
    val from: HalachicSettings,
    val to: HalachicSettings,
) {
    val times: List<CalendarTime> = ZmanimTable.unlike(from.time, to.time)

    /** Whether Shabbos and Yom Tov end by another rule, and not only as nightfall changes. */
    val changesHavdalah: Boolean = from.time.havdalah != to.time.havdalah
    val rules: List<Rule> = SettingsCodec.unlike(from, to).filterNot { from.isMoot(it) && to.isMoot(it) }
    val size: Int = times.size + rules.size + if (changesHavdalah) 1 else 0

    /** Those of [times] she set herself, which do not come back (ADR 0042). */
    val lostTimes: List<CalendarTime> get() = times.filter { it in from.ownTimes }

    /** Whether rules she changed wait under Custom, for her to go back to. */
    val keepsRules: Boolean get() = from.hasOwnRules
}
