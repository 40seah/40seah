package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import app.fortyseah.design.parts.ActionRow
import app.fortyseah.design.parts.CardPage
import app.fortyseah.design.parts.ChoiceRow
import app.fortyseah.design.parts.ChoiceSection
import app.fortyseah.design.parts.Choices
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.MainButton
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.Section
import app.fortyseah.design.parts.askFirst
import app.fortyseah.design.res.two_parts
import app.fortyseah.design.res.zman_havdalah
import app.fortyseah.design.text.title
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.model.MinhagChange
import app.fortyseah.ui.model.editedFromBase
import app.fortyseah.ui.model.isMoot
import app.fortyseah.ui.model.ownCard
import app.fortyseah.ui.model.setByRav
import app.fortyseah.ui.parts.TestingNotice
import app.fortyseah.ui.rememberHalachic
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.custom_base_note
import app.fortyseah.ui.res.custom_based_on
import app.fortyseah.ui.res.custom_reset
import app.fortyseah.ui.res.custom_reset_confirm
import app.fortyseah.ui.res.custom_reset_text
import app.fortyseah.ui.res.custom_reset_title
import app.fortyseah.ui.res.group_times
import app.fortyseah.ui.res.minhag_change
import app.fortyseah.ui.res.minhag_change_moot
import app.fortyseah.ui.res.minhag_change_now
import app.fortyseah.ui.res.minhag_change_then
import app.fortyseah.ui.res.minhag_rule_searched
import app.fortyseah.ui.res.minhag_switch_confirm
import app.fortyseah.ui.res.minhag_switch_kept
import app.fortyseah.ui.res.minhag_switch_more
import app.fortyseah.ui.res.minhag_switch_rules
import app.fortyseah.ui.res.minhag_switch_title
import app.fortyseah.ui.res.minhag_switch_to
import app.fortyseah.ui.res.minhag_times_text
import app.fortyseah.ui.res.zman_custom_confirm
import app.fortyseah.ui.res.zman_custom_title
import app.fortyseah.zmanim.CalendarTime
import app.fortyseah.zmanim.MinhagGroup
import app.fortyseah.zmanim.measure
import app.fortyseah.zmanim.ui.CalendarTimeRows
import app.fortyseah.zmanim.ui.text.measureText
import app.fortyseah.zmanim.ui.text.title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.design.res.Res as DesignRes

/** The Minhag page, which also says where the rule searched for ([rule]) is changed, to her who can change it. */
@Composable
internal fun MinhagPage(
    model: AppModel,
    rule: String? = null,
) {
    val editable = model.rememberHalachic().isEditable
    val pick = rememberMinhagPick(model)
    if (rule != null && !editable && model.canEdit) {
        Note(stringResource(Res.string.minhag_rule_searched, stringResource(ruleTitle(rule))))
    }
    MinhagChoices(model, { model.pages.open(Card.Minhagim(it)) }) { pick(PresetId.CUSTOM) }
    if (editable) CardRows(model, null, listOf(CardKind.CUSTOM))
}

/** The testing notice, the groups of minhagim, each opened by [onGroup], and Custom in a card of its own. */
@Composable
fun MinhagChoices(
    model: AppModel,
    onGroup: (MinhagGroup) -> Unit,
    onCustom: () -> Unit,
) {
    val settings = model.rememberHalachic()
    TestingNotice()
    MinhagGroups(settings.preset, onGroup)
    ChoiceSection {
        ChoiceRow(
            presetName(PresetId.CUSTOM),
            selected = settings.isEditable,
            onClick = onCustom,
            note =
                stringResource(Res.string.custom_based_on, presetName(settings.base)).takeIf { settings.isEditable },
        )
    }
}

/** A row for each group, the one that [selected] is in with its name; a tap opens it. */
@Composable
private fun MinhagGroups(
    selected: PresetId,
    onOpen: (MinhagGroup) -> Unit,
) = Section(null) {
    MinhagGroup.entries.forEach { group ->
        ListRow(
            stringResource(group.title),
            value = presetName(selected).takeIf { selected.group == group },
            onClick = { onOpen(group) },
        )
    }
}

/** The minhagim of [group] to pick from, the [selected] one marked. */
@Composable
internal fun MinhagimOf(
    group: MinhagGroup,
    selected: PresetId,
    onPick: (PresetId) -> Unit,
) = Choices(PresetId.under(group), selected, { presetName(it) }, onPick = onPick)

/** The page of a group in Settings, which stays open after a pick. */
@Composable
internal fun MinhagGroupPage(
    model: AppModel,
    card: Card.Minhagim,
) {
    val settings = model.rememberHalachic()
    if (card.forCustom) {
        val reset = askBeforeReset(model)
        MinhagimOf(card.group, settings.base) { base ->
            if (base != settings.base) {
                if (settings.editedFromBase()) reset(base) else model.settings.startCustomFrom(base)
            }
        }
    } else {
        MinhagimOf(card.group, settings.preset, rememberMinhagPick(model))
    }
}

/** What a tap on a minhag does in Settings: where it changes anything, it says what and asks first (ADR 0161). */
@Composable
private fun rememberMinhagPick(model: AppModel): (PresetId) -> Unit {
    val settings = model.rememberHalachic()
    val ask =
        askFirst<MinhagChange>(
            title = { switchTitle(it.to.preset) },
            stringResource(Res.string.minhag_switch_confirm),
            lines = { switchLines(it) },
            more = stringResource(Res.string.minhag_switch_more),
            onMore = { model.pages.open(Card.MinhagChanges(it.to.preset)) },
        ) { model.switchTo(it.to.preset) }
    return { preset ->
        val change = MinhagChange(settings, model.settings.afterChoosing(preset))
        if (change.size > 0 && model.canEdit) ask(change) else model.switchTo(preset)
    }
}

/** Picks [preset]; Custom opens its page too. */
private fun AppModel.switchTo(preset: PresetId) {
    settings.choosePreset(preset)
    if (preset == PresetId.CUSTOM && !refused) pages.open(CardKind.CUSTOM)
}

@Composable
private fun switchTitle(to: PresetId): String =
    if (to == PresetId.CUSTOM) {
        stringResource(Res.string.zman_custom_title)
    } else {
        stringResource(Res.string.minhag_switch_title, presetName(to))
    }

/** How many rules [change] makes different, the times of her own it loses, and that the rules she changed are kept. */
@Composable
private fun switchLines(change: MinhagChange): List<String> =
    buildList {
        add(pluralStringResource(Res.plurals.minhag_switch_rules, change.size, change.size))
        if (change.lostTimes.isNotEmpty()) {
            add(stringResource(Res.string.minhag_times_text))
            change.lostTimes.forEach {
                add(stringResource(DesignRes.string.two_parts, stringResource(it.title), change.of(it)))
            }
        }
        if (change.keepsRules) add(stringResource(Res.string.minhag_switch_kept))
    }

/** The new value of [time] and the old one: "72 minutes instead of 50 minutes". */
@Composable
private fun MinhagChange.of(time: CalendarTime): String =
    stringResource(Res.string.minhag_change, measureText(time.measure(to.time)), measureText(time.measure(from.time)))

/** A time or rule by its [title], with its [value] before the switch and after it on lines of their own. */
@Composable
private fun MinhagChange.Row(
    title: StringResource,
    value: @Composable (HalachicSettings) -> String,
) = ListRow(
    stringResource(title),
    detail =
        stringResource(Res.string.minhag_change_now, value(from)) + "\n" +
            stringResource(Res.string.minhag_change_then, value(to)),
)

/** What changes: each time and rule that differs, with its value now and after it, and the button to switch. */
@Composable
internal fun MinhagChangesPage(
    model: AppModel,
    card: Card.MinhagChanges,
    onBack: () -> Unit,
) {
    // Read once, so the list does not empty as the page slides away after the switch.
    val change = remember { MinhagChange(model.settings.halachic(), model.settings.afterChoosing(card.to)) }
    CardPage(
        stringResource(card.title),
        onBack,
        bottom = {
            val label =
                if (card.to == PresetId.CUSTOM) {
                    stringResource(Res.string.zman_custom_confirm)
                } else {
                    stringResource(Res.string.minhag_switch_to, presetName(card.to))
                }
            MainButton(label, {
                onBack()
                model.switchTo(card.to)
            })
        },
    ) {
        if (change.times.isNotEmpty() || change.changesHavdalah) {
            Section(stringResource(Res.string.group_times)) {
                change.times.forEach { time -> change.Row(time.title) { measureText(time.measure(it.time)) } }
                if (change.changesHavdalah) {
                    change.Row(DesignRes.string.zman_havdalah) { measureText(it.time.havdalahRule.measure) }
                }
            }
        }
        RulesByTopic(change.rules) { rule ->
            change.Row(shortRuleTitle(rule.key)) {
                stringResource(if (it.isMoot(rule)) Res.string.minhag_change_moot else shortOptionLabel(rule.value(it)))
            }
        }
    }
}

/** Custom's page: the minhag it is based on, then every rule under its topic, and a row that resets them all to it. */
@Composable
internal fun CustomPage(model: AppModel) {
    val settings = model.rememberHalachic()
    val reset = askBeforeReset(model)
    Section(null) {
        CardRow(CardKind.BASED_ON, presetName(settings.base)) { model.pages.open(CardKind.BASED_ON) }
    }
    RuleSections(model, settings)
    ActionRow(stringResource(Res.string.custom_reset, presetName(settings.base))) { reset(settings.base) }
}

/** The groups to pick the minhag that Custom is based on from. */
@Composable
internal fun BasedOnPage(model: AppModel) {
    Note(stringResource(Res.string.custom_base_note))
    MinhagGroups(model.rememberHalachic().base) { model.pages.open(Card.Minhagim(it, forCustom = true)) }
}

/** Starts Custom again from a minhag once she confirms that her changes are lost. */
@Composable
private fun askBeforeReset(model: AppModel): (PresetId) -> Unit =
    askFirst(
        { stringResource(Res.string.custom_reset_title) },
        stringResource(Res.string.custom_reset_confirm),
        { listOf(stringResource(Res.string.custom_reset_text, presetName(it))) },
        onConfirm = model.settings::startCustomFrom,
    )

/**
 * Custom's rules, under each topic's heading, listed from the engine's rules so a new rule appears with no change
 * here; each opens its card.
 */
@Composable
private fun RuleSections(
    model: AppModel,
    settings: HalachicSettings,
) {
    Section(stringResource(Res.string.group_times)) {
        CalendarTimeRows(settings.time) { model.pages.open(Card.Zman(it)) }
    }
    // A rule her rav answered is changed only on the questions page (ADR 0162).
    RulesByTopic(SettingsCodec.rules.filter { !it.setByRav(settings) }) { rule ->
        RuleRow(settings, rule, onClick = rule.ownCard(settings)?.let { { model.pages.open(it) } })
    }
}
