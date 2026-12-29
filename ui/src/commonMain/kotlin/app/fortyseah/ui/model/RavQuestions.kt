package app.fortyseah.ui.model

import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.MissingBedikah
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RAV_NOTED
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.Rule
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.ui.Card

/** The questions page (ADR 0087): those [raised] now, the others still open for her preset, and his answers. */
data class RavPage(
    val raised: List<RavQuestion>,
    val others: List<RavQuestion>,
    val answered: Map<RavQuestion, String>,
) {
    val isEmpty get() = raised.isEmpty() && others.isEmpty() && answered.isEmpty()
}

/**
 * Lists the questions [raised] now, then every rule [settings] leave to her rav not yet answered; a question with no
 * rule of its own is listed only when it is raised.
 */
fun ravPage(
    raised: List<RavQuestion>,
    settings: HalachicSettings,
): RavPage {
    val answered = settings.ravAnswers
    val left = SettingsCodec.rules.mapNotNull { it.question }.filter { it in settings.leftToRav }
    val others = left - raised.toSet() - answered.keys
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

/** Whether her rav, not Custom's page, sets this rule for [settings]: her preset leaves it to him, or he answered. */
fun Rule.setByRav(settings: HalachicSettings): Boolean =
    question?.let { it in settings.leftToRav || it in settings.ravAnswers } == true

/** The card to change this rule in, for [settings]: only Custom has one, and not for a rule [setByRav]. */
fun Rule.ownCard(settings: HalachicSettings): Card? =
    Card.Rule(key).takeIf { settings.isEditable && !setByRav(settings) }

/** The day Today's [line] asks her whether she checked on, which a tap opens the question for; else null. */
fun askedAbout(line: StatusLine): MissingBedikah? = (line as? StatusLine.BedikahMissing)?.missing?.takeIf { it.asked }
