package app.fortyseah.ui.model

import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.MissingBedikah
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.Rule
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.ui.Card

/** Whether his answer to [question], also that he is asked each time, changed a rule from what her preset has. */
fun changedByRav(
    question: RavQuestion,
    settings: HalachicSettings,
): Boolean {
    val rule = SettingsCodec.ruleFor(question) ?: return false
    val base = Presets.of(settings.base)
    val his = rule.value(SettingsCodec.withRavAnswers(base, settings.ravAnswers))
    return his != rule.value(base) && his == rule.value(settings)
}

/** Whether her rav's answer, not Custom's page, sets this rule for [settings]. */
fun Rule.setByRav(settings: HalachicSettings): Boolean = question in settings.ravAnswers

/** The card to change this rule in, for [settings]: only Custom has one, and not for a rule [setByRav]. */
fun Rule.ownCard(settings: HalachicSettings): Card? =
    Card.Rule(key).takeIf { settings.isEditable && !setByRav(settings) }

/** The day Today's [line] asks her whether she checked on, which a tap opens the question for; else null. */
fun askedAbout(line: StatusLine): MissingBedikah? = (line as? StatusLine.BedikahMissing)?.missing?.takeIf { it.asked }
