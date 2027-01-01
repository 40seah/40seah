package app.fortyseah.luach.ui.today

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.fortyseah.design.parts.BesideOrUnder
import app.fortyseah.design.parts.Chip
import app.fortyseah.design.parts.Drop
import app.fortyseah.design.parts.DropTargets
import app.fortyseah.design.parts.IconAction
import app.fortyseah.design.parts.IconToggle
import app.fortyseah.design.parts.Messages
import app.fortyseah.design.parts.Note
import app.fortyseah.design.parts.OnTabTappedAgain
import app.fortyseah.design.parts.PageHeading
import app.fortyseah.design.parts.PullDown
import app.fortyseah.design.parts.TileDrag
import app.fortyseah.design.parts.TileGrid
import app.fortyseah.design.parts.heldBy
import app.fortyseah.design.parts.namedActions
import app.fortyseah.design.parts.rememberMessages
import app.fortyseah.design.parts.rememberTileDrag
import app.fortyseah.design.parts.scrollingPage
import app.fortyseah.design.parts.scrollsFor
import app.fortyseah.design.res.add
import app.fortyseah.design.res.remove
import app.fortyseah.design.res.show
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.hebrewDateText
import app.fortyseah.design.text.holidayText
import app.fortyseah.design.theme.LineIcon
import app.fortyseah.design.theme.LocalPalette
import app.fortyseah.design.theme.Space
import app.fortyseah.design.theme.color
import app.fortyseah.design.theme.movingSpec
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.LuachPage
import app.fortyseah.luach.ui.LuachSetting
import app.fortyseah.luach.ui.LuachTab
import app.fortyseah.luach.ui.model.arranged
import app.fortyseah.luach.ui.model.pageFrom
import app.fortyseah.luach.ui.model.placeAt
import app.fortyseah.luach.ui.res.Res
import app.fortyseah.luach.ui.res.alerts
import app.fortyseah.luach.ui.res.compass
import app.fortyseah.luach.ui.res.settings_place
import app.fortyseah.luach.ui.res.tab_luach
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
import app.fortyseah.luach.ui.text.dayText
import app.fortyseah.luach.ui.text.shareText
import app.fortyseah.luach.ui.text.sunLine
import app.fortyseah.luach.ui.text.tileName
import app.fortyseah.places.Place
import app.fortyseah.shell.rememberHint
import app.fortyseah.zmanim.CardLevel
import app.fortyseah.zmanim.KiddushLevana
import app.fortyseah.zmanim.NextZman
import app.fortyseah.zmanim.PlacedTile
import app.fortyseah.zmanim.SunKind
import app.fortyseah.zmanim.Tile
import app.fortyseah.zmanim.TileFact
import app.fortyseah.zmanim.Today
import app.fortyseah.zmanim.TodayTile
import app.fortyseah.zmanim.Widget
import app.fortyseah.zmanim.ZmanFact
import app.fortyseah.zmanim.ui.place.placeName
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes

/**
 * The Today tab at [place]: the date over the banner, and his tiles under it, which he holds to move, pin or remove.
 * Its pull-down opens the alerts and the compass, keeps the screen on and shares the day's times.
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
    val seen = remember(opened) { model.seenBefore(now, place) }
    val today = remember(now, model.revision, place, seen) { model.today(now, place, seen) }
    var adding by rememberSaveable { mutableStateOf(false) }
    // Only until he leaves the page: nothing on it says so once the pull-down is closed.
    var staysOn by remember { mutableStateOf(false) }
    val messages = rememberMessages()
    val onPage = remember { mutableStateOf(emptyList<TodayTile>()) }
    val arrange = arranging(model, messages) { onPage.value.map { it.placed.tile } }
    val drag = rememberTileDrag { key, on -> Tile.of(key)?.let { arrange(it, on) } }
    val (page, pager) =
        key(model.todayOpening) {
            rememberScrollState() to
                rememberPagerState(today.pageFrom(model.bannerPlace)) { today.cards.size }
        }
    KeepsHisCard(model, today, pager)
    val moving = movingSpec()
    OnTabTappedAgain { page.animateScrollTo(0, moving) }
    // Not at each swipe, which would move the tiles: only once there is another to leave out.
    val isOnLeader =
        remember(model.todayOpening, today.cards[today.leader].coming, today.next.zman, today.next.date) {
            today.pageFrom(model.bannerPlace) == today.leader
        }
    val tiles = if (isOnLeader) today.tiles else today.tilesUnderAnother
    PullDown(
        stringResource(Res.string.today_options),
        strip = {
            val alerts = stringResource(Res.string.alerts)
            IconAction(LineIcon.BELL, alerts, { model.pages.push(LuachPage.Card.ALERTS) }, filled = true)
            val compass = stringResource(Res.string.compass)
            IconAction(LineIcon.COMPASS, compass, { model.pages.push(LuachPage.Card.COMPASS) }, filled = true)
            Spacer(Modifier.weight(1f))
            IconToggle(LineIcon.LIGHT, stringResource(Res.string.today_stay_on), staysOn) { staysOn = it }
            ShareAction(model, today, place)
        },
        if (staysOn) modifier.keepScreenOn() else modifier,
        // One hint at a time: a new card's comes first.
        model.rememberHint { model.hint(LuachSetting.TODAY_STRIP_HINTED) }.takeIf {
            today.cards.none { it.level == CardLevel.ANNOUNCED }
        },
    ) { handle, _ ->
        handle()
        Box(Modifier.weight(1f)) {
            Column(Modifier.scrollsFor(drag, page).scrollingPage(state = page)) {
                DateLine(today, place) { model.pages.push(LuachPage.Card.PLACE) }
                if (today.sun != SunKind.ORDINARY) {
                    val day = remember(today.day, place, model.revision) { model.zmanim(today.day.date, place) }
                    sunLine(day)?.let { Note(it, Modifier.padding(bottom = Space.Medium)) }
                }
                TodayBanner(today, place, model.shitos.chanukah, pager, opened, model.todays::saw) { matter ->
                    (matter as? TileFact)?.let { model.opens(it) }
                }
                TilesTitle { adding = true }
                Tiles(model, tiles, place, onPage, drag, page, arrange)
            }
            val isPinned = drag.held?.let(Tile::of)?.let(model.todays::isPinned) == true
            DropTargets(
                drag,
                isPinned,
                pin = pinText(isPinned),
                remove = stringResource(DesignRes.string.remove),
                Modifier.align(Alignment.BottomCenter),
            )
            messages.Bar(Modifier.align(Alignment.BottomCenter))
        }
    }
    if (adding) AddTileSheet(model, onClose = { adding = false }) { arrange(it, Drop.Pin) }
}

/** Keeps the banner on the card he left it on, and brings it to the one that leads when [pageFrom] says so. */
@Composable
private fun KeepsHisCard(
    model: LuachModel,
    today: Today,
    pager: PagerState,
) = LaunchedEffect(pager, today.day.date, today.leader, today.cards.map { it.coming }) {
    if (pager.isScrollInProgress) {
        snapshotFlow { pager.isScrollInProgress }.first { !it }
        model.bannerPlace = model.bannerPlace?.copy(card = today.cards[pager.currentPage].coming)
    }
    pager.scrollToPage(today.pageFrom(model.bannerPlace))
    snapshotFlow { pager.currentPage }.collect { model.bannerPlace = today.placeAt(it) }
}

/** What a tap on [fact] opens, by its name: a zman's sheet, or the nights of Kiddush Levana on the Luach tab. */
@Composable
private fun LuachModel.opens(fact: TileFact): Pair<String, () -> Unit>? =
    when (fact) {
        is ZmanFact -> {
            val words = if (fact.hasChoice) Res.string.today_shitos else DesignRes.string.show
            stringResource(words) to { openZman = fact.zman to fact.date }
        }

        is NextZman -> {
            opens(fact.zman)
        }

        is KiddushLevana -> {
            stringResource(Res.string.tab_luach) to {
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

/** Puts a tile where he drops it on the [page], which adds one he does not have, and says so with an Undo. */
@Composable
private fun arranging(
    model: LuachModel,
    messages: Messages,
    page: () -> List<Tile>,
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
        todays.put(todays.dropped(tile, on, page()))
        last = Arranged(said, tile, before)
    }
}

/** What the pin does to a tile. */
@Composable
private fun pinText(isPinned: Boolean): String =
    stringResource(if (isPinned) Res.string.tile_follow else Res.string.tile_pin)

/** The day it is, over its Hebrew date and [place]; at night it says the night, or when what is not over yet ends. */
@Composable
private fun DateLine(
    today: Today,
    place: Place,
    onPlace: () -> Unit,
) = PageHeading(
    dayText(today, place.timeZone),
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
    BesideOrUnder(
        Modifier.fillMaxWidth().padding(vertical = Space.Medium),
        trailing = { Chip(stringResource(DesignRes.string.add), onAdd, icon = LineIcon.ADD) },
    ) {
        Text(
            stringResource(Res.string.today_your_zmanim),
            Modifier.semantics { heading() },
            color = color(LocalPalette.current.text),
            style = MaterialTheme.typography.titleMedium,
        )
    }

/** [his] tiles in the order they stand in, which [onPage] keeps while he holds one and the others make way for it. */
@Composable
private fun Tiles(
    model: LuachModel,
    his: List<TodayTile>,
    place: Place,
    onPage: MutableState<List<TodayTile>>,
    drag: TileDrag,
    page: ScrollableState,
    arrange: (Tile, Drop) -> Unit,
) {
    val todays = model.todays
    val icons = his.groupingBy { it.placed.tile.icon }.eachCount()
    val look = remember(model.revision) { TileLook(todays.size, todays.shows, todays.fades, todays.lifts) }
    val arranged = remember(his, model.revision) { his.arranged(todays.tiles, todays.rearranges) }
    var tiles by onPage
    // Nothing but what he moves himself moves under his finger.
    if (tiles.isEmpty() || (drag.held == null && !page.isScrollInProgress)) tiles = arranged
    val held = drag.held?.let(Tile::of)
    val over = drag.over as? Drop.On
    val standing =
        remember(tiles, held, over) {
            if (held == null || over == null) {
                tiles
            } else {
                val kept = todays.dropped(held, over, tiles.map { it.placed.tile })
                tiles.arranged(kept, todays.rearranges)
            }
        }
    TileGrid(standing, { it.placed.tile.key }, look.size, ::isWide, drag) { shown, modifier ->
        val tile = shown.placed.tile
        val at = tiles.indexOf(shown)
        val moves =
            listOf(Res.string.tile_move_up to at - 1, Res.string.tile_move_down to at + 1).mapNotNull { (name, to) ->
                tiles.getOrNull(to)?.let { name to Drop.On(it.placed.tile.key) }
            }
        val drops = moves + (DesignRes.string.remove to Drop.Remove)
        TodaysTile(
            shown,
            // The next zman is another each time, so its icon alone says nothing.
            isAlone = tile != Widget.NEXT_ZMAN && icons[tile.icon] == 1,
            look,
            place,
            model::now,
            modifier
                .heldBy(drag, tile.key, look.size.shape, model.opens(shown.fact))
                .namedActions(
                    pinText(shown.placed.isPinned) to { arrange(tile, Drop.Pin) },
                    *drops.map { (name, on) -> stringResource(name) to { arrange(tile, on) } }.toTypedArray(),
                ),
        )
    }
}
