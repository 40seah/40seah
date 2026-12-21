package app.fortyseah.ui.model

import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RAV_NOTED
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.Rule
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.time.TimeRules
import app.fortyseah.engine.time.ZmanimTable

/** The questions page (ADR 0087): those [raised] now, the others still open for her preset, and his answers. */
data class RavPage(
    val raised: List<RavQuestion>,
    val others: List<RavQuestion>,
    val answered: Map<RavQuestion, String>,
)

/** Whether [question] is open for [settings]: one with no rule always is; one with a rule where the preset leaves it. */
fun isOpen(
    question: RavQuestion,
    settings: HalachicSettings,
): Boolean = SettingsCodec.ruleFor(question) == null || question in settings.awaitingRav

/** The page for [settings], with the questions [raised] now. */
fun ravPage(
    raised: List<RavQuestion>,
    settings: HalachicSettings,
): RavPage {
    val answered = settings.ravAnswers
    val others = RavQuestion.entries.filter { isOpen(it, settings) && it !in raised && it !in answered }
    return RavPage(raised, others, answered)
}

/** What is in force for [question] now: his answer, else its rule's value, else that the app's way stands. */
fun answerInForce(
    question: RavQuestion,
    settings: HalachicSettings,
): String = settings.ravAnswers[question] ?: SettingsCodec.ruleFor(question)?.value(settings) ?: RAV_NOTED

/** Whether his answer to [question] changed a rule from what her preset has. */
fun changedByRav(
    question: RavQuestion,
    settings: HalachicSettings,
): Boolean {
    val rule = SettingsCodec.ruleFor(question) ?: return false
    val answer = settings.ravAnswers[question] ?: return false
    return answer in rule.options && answer != rule.value(Presets.of(settings.base))
}

/** Whether the rav, not Custom's page, sets this rule for [settings]: her preset leaves it to him, or he answered. */
fun Rule.setByRav(settings: HalachicSettings): Boolean =
    question?.let { it in settings.awaitingRav || it in settings.ravAnswers } == true

/** Whether the calendar's times differ between [a] and [b]; dawn, a rule of the preset or of her rav, is not one. */
fun timesDiffer(
    a: TimeRules,
    b: TimeRules,
): Boolean = ZmanimTable.rows(a) != ZmanimTable.rows(b)

/** Whether Custom [settings] differ from their base by her own edits: a rule or a time, not her rav's answers. */
fun HalachicSettings.editedFromBase(): Boolean =
    SettingsCodec.rows(this).any { (key, value) ->
        value != null && key != SettingsCodec.PRESET &&
            key != SettingsCodec.BASE
    } ||
        timesDiffer(time, Presets.custom(base).time)
