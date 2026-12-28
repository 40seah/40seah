package app.fortyseah.luach.ui.today

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.fortyseah.design.parts.Chip
import app.fortyseah.design.parts.Drop
import app.fortyseah.design.parts.DropTargets
import app.fortyseah.design.parts.IconAction
import app.fortyseah.design.parts.IconToggle
import app.fortyseah.design.parts.Messages
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.PageHeading
import app.fortyseah.design.parts.PullDown
import app.fortyseah.design.parts.PullDownHandle
import app.fortyseah.design.parts.TileDrag
import app.fortyseah.design.parts.TileGrid
import app.fortyseah.design.parts.heldBy
import app.fortyseah.design.parts.namedActions
import app.fortyseah.design.parts.press
import app.fortyseah.design.parts.rememberMessages
import app.fortyseah.design.parts.rememberTileDrag
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.design.parts.scrollsFor
import app.fortyseah.design.res.remove
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.hebrewDateText
import app.fortyseah.design.text.holidayText
import app.fortyseah.design.text.nightText
import app.fortyseah.design.text.weekdayDateText
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.LocalReduceMotion
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.LuachPage
import app.fortyseah.luach.ui.LuachSetting
import app.fortyseah.luach.ui.LuachTab
import app.fortyseah.luach.ui.model.arranged
import app.fortyseah.luach.ui.rememberHint
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.settings_place
import app.fortyseah.luach.ui.res.tab_luach
import app.fortyseah.luach.ui.res.tile_add
import app.fortyseah.luach.ui.res.tile_added
import app.fortyseah.luach.ui.res.tile_follow
import app.fortyseah.luach.ui.res.tile_follows
import app.fortyseah.luach.ui.res.tile_move_down
import app.fortyseah.luach.ui.res.tile_move_up
import app.fortyseah.luach.ui.res.tile_pin
import app.fortyseah.luach.ui.res.tile_pinned
import app.fortyseah.luach.ui.res.tile_removed
import app.fortyseah.luach.ui.res.tile_stays
import app.fortyseah.luach.ui.res.today_options
import app.fortyseah.luach.ui.res.today_share
import app.fortyseah.luach.ui.res.today_shitos
import app.fortyseah.luach.ui.res.today_stay_on
import app.fortyseah.luach.ui.res.today_your_zmanim
import app.fortyseah.luach.ui.res.undo
import app.fortyseah.luach.ui.text.shareText
import app.fortyseah.luach.ui.text.sunLine
import app.fortyseah.luach.ui.text.tileName
import app.fortyseah.places.Place
import app.fortyseah.zmanim.CardLevel
import app.fortyseah.zmanim.DayZman
import app.fortyseah.zmanim.KiddushLevana
import app.fortyseah.zmanim.NextZman
import app.fortyseah.zmanim.PlacedTile
import app.fortyseah.zmanim.SunKind
import app.fortyseah.zmanim.Tile
import app.fortyseah.zmanim.TileFact
import app.fortyseah.zmanim.Today
import app.fortyseah.zmanim.TodayTile
import app.fortyseah.zmanim.ZmanFact
import app.fortyseah.zmanim.ui.place.placeName
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/**
 * The Today tab at [place]: the date over the banner, and his tiles under it, which he holds to move, pin or remove. Its
 * pull-down shares the day's times and keeps the screen on.
 */
@Composable
internal fun TodayTab(
    model: LuachModel,
    place: Place,
    now: Instant,
    modifier: Modifier,
) {
    val opened = model.returnedAt
    // As it was when the app opened: a card does not go while he looks at it.
    val seen = remember(opened) { model.todays.seen }
    val today = remember(now, model.revision, place, seen) { model.today(now, place, seen) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var staysOn by rememberSaveable { mutableStateOf(false) }
    val messages = rememberMessages()
    val arrange = arranging(model, messages)
    val drag = rememberTileDrag { key, on -> Tile.of(key)?.let { arrange(it, on) } }
    val page = rememberScrollState()
    PullDown(
        strip = {
            Spacer(Modifier.weight(1f))
            IconToggle(LineIcon.LIGHT, stringResource(Res.string.today_stay_on), staysOn) { staysOn = it }
            ShareAction(model, today, place)
        },
        if (staysOn) modifier.keepScreenOn() else modifier,
        // One hint at a time: a new card's comes first.
        model.rememberHint(LuachSetting.TODAY_STRIP_HINTED).takeIf {
            today.cards.none { it.level == CardLevel.ANNOUNCED }
        },
    ) { toggle, _ ->
        PullDownHandle(toggle, stringResource(Res.string.today_options))
        Box(Modifier.weight(1f)) {
            Column(Modifier.scrollsFor(drag, page).scrollingPage(state = page)) {
                DateLine(today, place) { model.pages.push(LuachPage.Card.PLACE) }
                if (today.sun != SunKind.ORDINARY) {
                    val day = remember(today.day, place, model.revision) { model.zmanim(today.day.date, place) }
                    sunLine(day)?.let { Note(it) }
                }
                TodayBanner(today, place, model.shitos.chanukah, opened, model.todays::saw) { matter ->
                    (matter as? TileFact)?.let(model::opens)?.let { (name, open) -> stringResource(name) to open }
                }
                TilesTitle { adding = true }
                Tiles(model, today, place, drag, page, arrange)
            }
            DropTargets(
                drag,
                pin = pinText(drag.held?.let(Tile::of)?.let(model.todays::isPinned) == true),
                remove = stringResource(DesignRes.string.remove),
                Modifier.align(Alignment.BottomCenter),
            )
            messages.Bar(Modifier.align(Alignment.BottomCenter))
        }
    }
    if (adding) AddTileSheet(model, onClose = { adding = false }) { arrange(it, Drop.Pin) }
}

/** What a tap on [fact] opens, and its name: a zman's sheet, or the nights of Kiddush Levana on the Luach tab. */
private fun LuachModel.opens(fact: TileFact): Pair<StringResource, () -> Unit>? =
    when (fact) {
        is ZmanFact -> {
            Res.string.today_shitos to { openZman = fact.zman to fact.date }
        }

        is NextZman -> {
            opens(fact.zman)
        }

        is KiddushLevana -> {
            Res.string.tab_luach to {
                luachDay = fact.nights[fact.tonight ?: 0].first
                selectTab(LuachTab.LUACH)
            }
        }

        else -> {
            null
        }
    }

/** A change he made to his tiles: what is [said] of the [tile], and how they stood [before]. */
private class Arranged(
    val said: StringResource,
    val tile: Tile,
    val before: List<PlacedTile>,
)

/** Puts a tile where he drops it, which adds one he does not have, and says so with an Undo. */
@Composable
private fun arranging(
    model: LuachModel,
    messages: Messages,
): (Tile, Drop) -> Unit {
    val todays = model.todays
    var last by remember { mutableStateOf<Arranged?>(null) }
    last?.let {
        val said = stringResource(it.said, tileName(it.tile))
        val undo = stringResource(Res.string.undo)
        LaunchedEffect(it) { messages.say(said, undo to { todays.put(it.before) }) }
    }
    return { tile, on ->
        val before = todays.tiles
        val said =
            when {
                on is Drop.On -> Res.string.tile_stays
                on == Drop.Remove -> Res.string.tile_removed
                todays.isPinned(tile) -> Res.string.tile_follows
                before.none { it.tile == tile } -> Res.string.tile_added
                else -> Res.string.tile_pinned
            }
        todays.drop(tile, on)
        last = Arranged(said, tile, before)
    }
}

/** What the pin does to a tile. */
@Composable
private fun pinText(isPinned: Boolean): String =
    stringResource(if (isPinned) Res.string.tile_follow else Res.string.tile_pin)

/** The day it is, over its Hebrew date and [place]; from nightfall it says the night. */
@Composable
private fun DateLine(
    today: Today,
    place: Place,
    onPlace: () -> Unit,
) = PageHeading(
    if (today.isNight) nightText(today.evening) else weekdayDateText(today.day.date),
    dateLineText(listOfNotNull(hebrewDateText(today.day.hebrewDate), holidayText(today.day), placeName(place))),
    Modifier.padding(bottom = Space.Medium),
) { IconAction(LineIcon.PIN, stringResource(Res.string.settings_place), onPlace, filled = true) }

@Composable
private fun ShareAction(
    model: LuachModel,
    today: Today,
    place: Place,
) {
    val share = model.phone.share ?: return
    val text = shareText(remember(today.day, place, model.revision) { model.zmanim(today.day.date, place) })
    IconAction(LineIcon.EXPORT, stringResource(Res.string.today_share), { share(text) }, filled = true)
}

@Composable
private fun TilesTitle(onAdd: () -> Unit) =
    Row(
        Modifier.fillMaxWidth().padding(vertical = Space.Medium),
        Arrangement.SpaceBetween,
        Alignment.CenterVertically,
    ) {
        Text(
            stringResource(Res.string.today_your_zmanim),
            Modifier.weight(1f).semantics { heading() },
            color = color(LocalPalette.current.text),
            style = MaterialTheme.typography.titleMedium,
        )
        Chip(stringResource(Res.string.tile_add), onAdd, icon = LineIcon.ADD)
    }

/** His tiles in the order they stand in. A few moments after the app opens, what has passed glides to the foot. */
@Composable
private fun Tiles(
    model: LuachModel,
    today: Today,
    place: Place,
    drag: TileDrag,
    page: ScrollableState,
    arrange: (Tile, Drop) -> Unit,
) {
    val todays = model.todays
    val still = LocalReduceMotion.current
    var settled by remember(model.returnedAt) { mutableStateOf(still) }
    LaunchedEffect(model.returnedAt) {
        delay(SETTLES_AFTER)
        // Nothing moves under his finger.
        snapshotFlow { drag.held == null && !page.isScrollInProgress }.first { it }
        settled = true
    }
    val look = remember(model.revision) { TileLook(todays.size, todays.shows, todays.fades, todays.lifts) }
    val arranged =
        remember(today, settled, model.revision) { today.tiles.arranged(todays.rearranges, settled) }
    var tiles by remember { mutableStateOf(arranged) }
    if (drag.held == null) tiles = arranged
    TileGrid(tiles, { it.placed.tile.key }, look.size, ::isWide) { shown, modifier ->
        val tile = shown.placed.tile
        val at = tiles.indexOf(shown)
        val opens = model.opens(shown.fact)
        val moves =
            listOf(Res.string.tile_move_up to at - 1, Res.string.tile_move_down to at + 1).mapNotNull { (name, to) ->
                tiles.getOrNull(to)?.let { name to Drop.On(it.placed.tile.key) }
            }
        val drops = moves + (DesignRes.string.remove to Drop.Remove)
        TodaysTile(
            shown,
            look,
            place,
            model::now,
            modifier
                .press(opens?.second, label = opens?.first?.let { stringResource(it) })
                .heldBy(drag, tile.key)
                .namedActions(
                    pinText(shown.placed.isPinned) to { arrange(tile, Drop.Pin) },
                    *drops.map { (name, on) -> stringResource(name) to { arrange(tile, on) } }.toTypedArray(),
                ),
        )
    }
}

/** How long what has passed stays at the top once the app opens. */
private val SETTLES_AFTER = 2800.milliseconds
