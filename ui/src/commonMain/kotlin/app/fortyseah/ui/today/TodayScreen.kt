package app.fortyseah.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.coerceIn
import app.fortyseah.design.parts.ChipsBlock
import app.fortyseah.design.parts.ExplainPage
import app.fortyseah.design.parts.Explanation
import app.fortyseah.design.parts.FillOrScroll
import app.fortyseah.design.parts.Hint
import app.fortyseah.design.parts.IconAction
import app.fortyseah.design.parts.LineWithEnd
import app.fortyseah.design.parts.LinkLine
import app.fortyseah.design.parts.LocalExplainer
import app.fortyseah.design.parts.OnOneLine
import app.fortyseah.design.parts.holdOrTap
import app.fortyseah.design.parts.press
import app.fortyseah.design.parts.sayChanges
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.hebrewDateText
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LineIconView
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Sizes
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.WholeWords
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.fadingColor
import app.fortyseah.engine.facts.Action
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.facts.TodayView
import app.fortyseah.engine.facts.Tone
import app.fortyseah.engine.facts.day
import app.fortyseah.engine.facts.tone
import app.fortyseah.ui.DayState
import app.fortyseah.ui.TodayState
import app.fortyseah.ui.extras.Celebration
import app.fortyseah.ui.extras.SecretCountdown
import app.fortyseah.ui.extras.celebrationAllowed
import app.fortyseah.ui.model.BedikahTick
import app.fortyseah.ui.model.tone
import app.fortyseah.ui.parts.RoundButton
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.bedikah_week
import app.fortyseah.ui.res.bedikah_week_day
import app.fortyseah.ui.res.shailos_open
import app.fortyseah.ui.res.show_day
import app.fortyseah.ui.res.status_ask_rav
import app.fortyseah.ui.res.status_permitted_after_bedikah
import app.fortyseah.ui.res.status_permitted_for
import app.fortyseah.ui.res.terms_hint
import app.fortyseah.ui.res.why
import app.fortyseah.ui.text.RecentNotifications
import app.fortyseah.ui.text.Term
import app.fortyseah.ui.text.dayNameText
import app.fortyseah.ui.text.onahName
import app.fortyseah.ui.text.onahText
import app.fortyseah.ui.text.statusText
import app.fortyseah.ui.text.textInPlace
import app.fortyseah.ui.text.typeName
import app.fortyseah.zmanim.ui.res.change_location
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

/** The Today tab: the status, the round button that records an entry, and what comes next. */
@Composable
fun TodayScreen(
    state: TodayState,
    onPress: (Action) -> Unit,
    onLine: (StatusLine) -> Pair<StringResource, () -> Unit>?,
    /** The one card under the date, an [OldShailahCard] or an [OfferCard], if any. */
    card: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    openShailahs: Int = 0,
    onOpenShailahs: () -> Unit = {},
    onShowDay: (LocalDate) -> Unit = {},
    onTick: (BedikahTick) -> Unit = {},
    onWeek: () -> Unit = {},
    termsHint: Boolean = false,
    today: () -> DayState? = { null },
    notifications: (suspend () -> RecentNotifications)? = null,
    /** The sync icon's dot; null, with no icon, while the phone does not share. */
    syncDot: Boolean? = null,
    onOpenSharing: () -> Unit = {},
    onAskRav: () -> Unit = {},
    /** Opens "Where are you?" from under the lines; null with location on. */
    onChangeLocation: (() -> Unit)? = null,
) {
    val p = LocalPalette.current
    val explainer = LocalExplainer.current
    // The hidden countdown: hold an empty spot for five seconds, then tap it down to the celebration.
    val allowed = celebrationAllowed(state.view)
    val countdown = remember { SecretCountdown() }
    var celebrating by remember { mutableStateOf(false) }
    LaunchedEffect(allowed, countdown.left) {
        if (!allowed) countdown.reset()
        if (countdown.left != null) {
            delay(SecretCountdown.IDLE_MILLIS)
            countdown.reset()
        }
    }
    Box(
        modifier.fillMaxSize().holdOrTap(
            SecretCountdown.HOLD_MILLIS,
            onHold = { if (allowed) countdown.arm() },
            onTap = { if (allowed && countdown.tap()) celebrating = true },
        ),
    ) {
        val action = state.view.action
        FillOrScroll(
            floor = Sizes.SmallRoundButton,
            top = {
                DateLine(state, openShailahs, onOpenShailahs) {
                    if (syncDot != null) SyncIcon(syncDot, onOpenSharing)
                    if (notifications != null) NotificationsBell(notifications)
                }
                card()
            },
            above = {
                StatusWord(state.view, explainer?.let { { it.open(whyPage(state, today)) } }, onAskRav)
            },
            below = {
                StatusLines(state, onShowDay, onLine, onTick, onWeek, termsHint, onChangeLocation)
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            BoxWithConstraints {
                RoundButton(
                    action = action,
                    label = typeName(action.type),
                    ring = state.view.ring,
                    onClick = { onPress(action) },
                    modifier = Modifier.statusGlow(state.view.tone),
                    diameter = minOf(maxWidth, maxHeight).coerceIn(Sizes.SmallRoundButton, Sizes.RoundButton),
                )
            }
        }
        countdown.left?.let {
            Text(
                it.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = color(p.textMuted),
                modifier = Modifier.align(Alignment.TopEnd).padding(Space.Section),
            )
        }
        if (celebrating) Celebration(onFinished = { celebrating = false })
    }
}

/**
 * The date and the open-shailos line, beside it or on a line under it when they do not fit, and the [icons] always at
 * the end of the first line; the row is as tall with or without them.
 */
@Composable
private fun DateLine(
    state: TodayState,
    openShailahs: Int,
    onOpenShailahs: () -> Unit,
    icons: @Composable RowScope.() -> Unit,
) = LineWithEnd(
    Modifier
        .fillMaxWidth()
        .padding(start = Space.Section, end = Space.Page, top = Space.Medium),
    Alignment.Top,
    trailing = {
        if (openShailahs > 0) {
            LinkLine(
                pluralStringResource(Res.plurals.shailos_open, openShailahs, openShailahs.toString()),
                onOpenShailahs,
                strong = true,
            )
        }
    },
    end = icons,
) {
    // As tall as an icon, so the date stays level with it.
    Text(
        dateLineText(dayNameText(state.dayName), hebrewDateText(state.hebrewDate)),
        style = MaterialTheme.typography.bodyMedium,
        color = color(LocalPalette.current.textMuted),
        modifier = OnOneLine.heightIn(min = Sizes.Touch).wrapContentHeight(),
    )
}

/** The lines under the round button and the bedikah chips. */
@Composable
private fun StatusLines(
    state: TodayState,
    onShowDay: (LocalDate) -> Unit,
    onLine: (StatusLine) -> Pair<StringResource, () -> Unit>?,
    onTick: (BedikahTick) -> Unit,
    onWeek: () -> Unit,
    termsHint: Boolean,
    onChangeLocation: (() -> Unit)?,
) = Column(
    Modifier.padding(top = Space.End, start = Space.Section, end = Space.Section).heightIn(min = Sizes.Touch),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(Space.Tight),
) {
    state.view.lines.forEachIndexed { i, line ->
        val tap = line.day?.let { day -> Res.string.show_day to { onShowDay(day) } } ?: onLine(line)
        LinkLine(
            statusText(line, state.place.timeZone),
            tap?.second,
            strong = i == 0,
            label = tap?.let { stringResource(it.first) },
        )
    }
    if (onChangeLocation != null) {
        val change = stringResource(ZmanimRes.string.change_location)
        LinkLine(textInPlace(change, state.place, current = state.place), onChangeLocation)
    }
    if (termsHint) Hint(stringResource(Res.string.terms_hint), align = TextAlign.Center)
    if (state.ticks.isNotEmpty()) {
        val ended =
            state.endedDay?.let {
                stringResource(Res.string.bedikah_week_day, it.day.toString(), shortDateText(it.date))
            }
        ChipsBlock(ended, choices = false, centered = true) {
            state.ticks.forEach { BedikahChip(it) { onTick(it) } }
        }
    }
    // The week page is for the seven days' bedikos, also on a day she keeps none.
    if (state.inSevenDays) LinkLine(stringResource(Res.string.bedikah_week), onWeek)
}

/**
 * Permitted and separated differ in shape as well as colour, for anyone who cannot tell crimson from green.
 */
@Composable
internal fun StatusWord(
    view: TodayView,
    onWhy: (() -> Unit)?,
    onAskRav: () -> Unit,
) {
    val p = LocalPalette.current
    val tone = view.tone
    val ink = fadingColor(color(p.tone(tone).text))
    val permitted = tone == Tone.PERMITTED
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.Tight),
        modifier =
            Modifier
                .padding(bottom = Space.Page, start = Space.Section, end = Space.Section)
                .press(onWhy, label = stringResource(Res.string.why))
                .semantics(mergeDescendants = true) { heading() }
                .sayChanges(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.Small),
        ) {
            if (permitted) LineIconView(LineIcon.CHECK, ink, size = Sizes.StatusMark)
            WholeWords(
                tone.word.shownTitle,
                MaterialTheme.typography.displaySmall,
                ink,
            )
            // A question for her rav: the mark opens the questions page, and never takes a line's place.
            if (view.askRav) IconAction(LineIcon.QUESTION, stringResource(Res.string.status_ask_rav), onAskRav)
        }
        val days = view.permittedDays
        val under =
            when {
                view.afterBedikah -> stringResource(Res.string.status_permitted_after_bedikah)
                days != null -> pluralStringResource(Res.plurals.status_permitted_for, days, days.toString())
                else -> null
            }
        if (under != null) {
            Text(
                under,
                style = MaterialTheme.typography.titleMedium,
                color = ink,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** The status word for a tone, Permitted or Apart, as the term it explains. */
private val Tone.word get() = if (this == Tone.PERMITTED) Term.PERMITTED else Term.APART

/** Today's Why, opened from the status word: today's lines and onahs with every reason, then what the word means. */
private fun whyPage(
    state: TodayState,
    today: () -> DayState?,
): ExplainPage {
    val term = state.view.tone.word
    return ExplainPage(term.key) {
        val onahs = remember { today()?.onahs.orEmpty() }
        val lines = state.view.lines.map { statusText(it, state.place.timeZone) }
        val parts =
            listOf(lines.joinToString("\n")) +
                onahs.map { onahName(it) + "\n" + onahText(it, state.place.timeZone) } +
                stringResource(term.about)
        Explanation(term.shownTitle, parts.filter { it.isNotEmpty() }.joinToString("\n\n"))
    }
}

/**
 * A soft wash of the day's calendar tint behind the round button and past its ring, so the reason for being
 * separated reads from the corner of an eye, before any word is read. None when permitted.
 */
@Composable
private fun Modifier.statusGlow(tone: Tone): Modifier {
    val p = LocalPalette.current
    val glow =
        fadingColor(p.tone(tone).glow?.let { color(it).copy(alpha = GLOW_STRENGTH) } ?: Color.Transparent)
    return drawBehind {
        drawCircle(
            Brush.radialGradient(
                0f to glow,
                GLOW_SOLID to glow,
                1f to glow.copy(alpha = 0f),
                radius = size.minDimension * GLOW_REACH,
            ),
            radius = size.minDimension * GLOW_REACH,
        )
    }
}

/** How far the glow reaches, as a share of the button's size: past the ring, faded out before a phone's edges. */
private const val GLOW_REACH = 0.7f

/** The glow is full strength out to just inside the ring, then fades. */
private const val GLOW_SOLID = 0.5f

/** Light enough that the ring's track, which is the same tint, still shows on it. */
private const val GLOW_STRENGTH = 0.55f
