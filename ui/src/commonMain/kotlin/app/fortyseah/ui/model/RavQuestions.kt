package app.fortyseah.ui.model

import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.MissingBedikah
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RAV_NOTED
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.Rule
import app.fortyseah.engine.rules.SettingsCodec

/** The questions page (ADR 0087): those [raised] now, the others still open for her preset, and his answers. */
data class RavPage(
    val raised: List<RavQuestion>,
    val others: List<RavQuestion>,
    val answered: Map<RavQuestion, String>,
)

/**
 * Lists the questions [raised] now, then every rule [settings] leave to the rav not yet answered; a notice only is
 * listed when it is raised.
 */
fun ravPage(
    raised: List<RavQuestion>,
    settings: HalachicSettings,
): RavPage {
    val answered = settings.ravAnswers
    val others = RavQuestion.entries.filter { it in settings.awaitingRav && it !in raised && it !in answered }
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

/** The page or dialog a line on Today opens, worked out here so a test can check it. */
sealed interface LineTap {
    /** The "Questions for your rav" page in Settings. */
    data object RavQuestions : LineTap

    /** The question whether she checked on a day of the seven days. */
    data class AskMissing(
        val missing: MissingBedikah,
    ) : LineTap
}

/** What a tap on Today's [line] opens, if anything, for a line not about a day (a dated line opens its day). */
fun lineTap(line: StatusLine): LineTap? =
    when (line) {
        StatusLine.AskRav -> LineTap.RavQuestions
        is StatusLine.BedikahMissing -> line.missing.takeIf { it.asked }?.let(LineTap::AskMissing)
        else -> null
    }
