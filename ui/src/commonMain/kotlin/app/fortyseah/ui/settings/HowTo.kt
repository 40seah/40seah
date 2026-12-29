package app.fortyseah.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import app.fortyseah.calendar.ui.res.tab_calendar
import app.fortyseah.design.parts.ListRow
import app.fortyseah.design.parts.LocalExplainer
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.NumberTile
import app.fortyseah.design.parts.RowFrame
import app.fortyseah.design.parts.Section
import app.fortyseah.ui.AppModel
import app.fortyseah.ui.Card
import app.fortyseah.ui.CardKind
import app.fortyseah.ui.Tab
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.how_to_every_day
import app.fortyseah.ui.res.how_to_setting_up
import app.fortyseah.ui.res.how_to_tap_button
import app.fortyseah.ui.res.how_to_tap_day
import app.fortyseah.ui.res.how_to_your_phone
import app.fortyseah.ui.res.offer_past_add
import app.fortyseah.ui.text.termsByTitle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.calendar.ui.res.Res as CalendarRes

/** The headings of Help, FAQ, in order. */
enum class HowToGroup(
    val title: StringResource,
) {
    EVERY_DAY(Res.string.how_to_every_day),
    CALENDAR(CalendarRes.string.tab_calendar),
    SETTING_UP(Res.string.how_to_setting_up),
    YOUR_PHONE(Res.string.how_to_your_phone),
}

/**
 * A page of Help, FAQ (ADR 0096): `how_to_<name>`, its steps `_1` and on, each with a `_detail` if any, its `_note`,
 * and `_parts` over the steps where it has other sections. It ends with rows to its [tab] and [cards].
 */
enum class HowTo(
    val group: HowToGroup,
    val tab: Tab? = null,
    val cards: List<CardKind> = emptyList(),
    /** The first step, where several pages begin the same way. */
    private val start: StringResource? = null,
    /** Drawn over the steps, which then name the parts of what it shows and are not numbered. */
    val picture: (@Composable () -> Unit)? = null,
    title: StringResource? = null,
) {
    TODAY(HowToGroup.EVERY_DAY, Tab.Today, picture = { TodayPicture() }),
    ENTRY(HowToGroup.EVERY_DAY, Tab.Today, listOf(CardKind.AUTO_SAVE), Res.string.how_to_tap_button),
    EARLIER_DAY(HowToGroup.EVERY_DAY, Tab.Calendar, listOf(CardKind.PAST_PERIODS), Res.string.how_to_tap_day),
    FIX_ENTRY(HowToGroup.EVERY_DAY, Tab.Calendar, listOf(CardKind.DELETED), Res.string.how_to_tap_day),
    BEDIKOS(HowToGroup.EVERY_DAY, Tab.Today, listOf(CardKind.BEDIKOS)),
    SHAILAH(HowToGroup.EVERY_DAY, Tab.Today, start = Res.string.how_to_tap_button),
    PREGNANCY(HowToGroup.EVERY_DAY, Tab.Today, start = Res.string.how_to_tap_button),
    CALENDAR(HowToGroup.CALENDAR, Tab.Calendar, picture = { CalendarPicture() }),
    WHY_ONAH(
        HowToGroup.CALENDAR,
        Tab.Calendar,
        listOf(CardKind.SOURCES, CardKind.TERMS),
        Res.string.how_to_tap_day,
    ),
    HEBREW_DATES(HowToGroup.CALENDAR, Tab.Calendar, listOf(CardKind.CALENDAR)),
    PAST_PERIODS(HowToGroup.SETTING_UP, cards = listOf(CardKind.PAST_PERIODS), title = Res.string.offer_past_add),
    MINHAG(HowToGroup.SETTING_UP, cards = listOf(CardKind.MINHAG, CardKind.RAV)),
    CITY(HowToGroup.SETTING_UP, cards = listOf(CardKind.WHERE)),
    REMINDERS(
        HowToGroup.SETTING_UP,
        cards = listOf(CardKind.NOTIFICATIONS, CardKind.SHABBOS, CardKind.BEDIKOS),
    ),
    PRIVACY(HowToGroup.YOUR_PHONE, cards = listOf(CardKind.APP_LOCK, CardKind.DISCREET)),
    SHARING(HowToGroup.YOUR_PHONE, cards = listOf(CardKind.SHARING)),
    NEW_PHONE(HowToGroup.YOUR_PHONE, cards = listOf(CardKind.EXPORT, CardKind.BACKUP)),
    ;

    private val key = "how_to_${name.lowercase()}"
    val title: StringResource = title ?: textNamed(key)

    /** Each step in order, with its detail if it has one. */
    val steps: List<Pair<StringResource, StringResource?>>
        get() =
            listOfNotNull(start?.let { it to null }) +
                generateSequence(1) { it + 1 }
                    .map { "${key}_$it" }
                    .takeWhile { textNamedOrNull(it) != null }
                    .map { textNamed(it) to textNamedOrNull("${it}_detail") }

    /** What stands under the steps, if anything. */
    val note: StringResource? get() = textNamedOrNull("${key}_note")

    /** The heading over the steps, if the page has other sections too. */
    val heading: StringResource? get() = textNamedOrNull("${key}_parts")
}

/** Help, FAQ: every page this phone has a use for, under its heading. */
@Composable
internal fun HowToList(model: AppModel) {
    HowTo.entries
        .filter { it.tab != null || it.cards.any(model::offers) }
        .groupBy { it.group }
        .forEach { (group, topics) ->
            CardRows(model, stringResource(group.title), topics.map(Card::Topic))
        }
}

/** A row that only tells, one stop for a screen reader: its [start], what it is and the [detail]. */
@Composable
internal fun ShownRow(
    title: String,
    detail: String?,
    start: (@Composable () -> Unit)?,
) = RowFrame(title, Modifier.semantics(mergeDescendants = true) {}, detail = detail, start = start)

/** One page of the FAQ: its picture if any, its steps, and a row to each place it speaks of. */
@Composable
internal fun HowToPage(
    model: AppModel,
    topic: HowTo,
) {
    topic.picture?.invoke()
    Section(topic.heading?.let { stringResource(it) }) {
        topic.steps.forEachIndexed { i, (step, detail) ->
            ShownRow(
                stringResource(step),
                detail?.let { stringResource(it) },
                start = if (topic.picture == null) ({ NumberTile(i + 1) }) else null,
            )
        }
    }
    topic.note?.let { Note(stringResource(it)) }
    Section(null) {
        topic.tab?.let { tab ->
            ListRow(
                stringResource(textNamed("how_to_open_${tab.name.lowercase()}")),
                icon = tab.icon,
                onClick = { model.pages.selectTab(tab) },
            )
        }
        topic.cards.filter(model::offers).forEach { CardRow(it) { model.pages.open(it) } }
    }
}

/** Help, Terms: every term the app explains, by its title, each opening its explanation. */
@Composable
fun TermsList() {
    val explainer = LocalExplainer.current
    Section(null) {
        termsByTitle().forEach { (term, title) ->
            ListRow(title, onClick = explainer?.let { { it.open(term.page) } })
        }
    }
}
