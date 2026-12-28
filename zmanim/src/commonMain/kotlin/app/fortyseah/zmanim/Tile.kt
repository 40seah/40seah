package app.fortyseah.zmanim

import kotlin.time.Instant

/** What a tile of the zmanim app's Today can show: a [DayZman] or a [Widget]. Phones store its [key]. */
sealed interface Tile {
    /** It never changes, or his tile is lost. */
    val key: String

    companion object {
        /** The tile stored by [key]; null when this version has none by it. */
        fun of(key: String): Tile? = TileGroup.entries.flatMap { it.tiles }.firstOrNull { it.key == key }
    }
}

/** A zman of a day: one that every list shows ([Zman]), or a luach's ([LuachZman]). */
sealed interface DayZman : Tile {
    /** To the minute, on its strict side. */
    val rounded: (Instant) -> Instant
}

/** The tiles that are not one zman. */
enum class Widget(
    override val key: String,
) : Tile {
    NEXT_ZMAN("next-zman"),
    DAY_BAR("day-bar"),
    SUNRISE_TO_THE_SECOND("sunrise-to-the-second"),
    PARSHA("parsha"),
    MOLAD("molad"),
    KIDDUSH_LEVANA("kiddush-levana"),
    OMER("omer"),
    DAF_YOMI_BAVLI("daf-yomi-bavli"),
    DAF_YOMI_YERUSHALMI("daf-yomi-yerushalmi"),
}

/** Every tile he can have, in the groups and the order they are offered in. A new one is one entry here. */
enum class TileGroup(
    vararg tiles: Tile,
) {
    ZMANIM(
        LuachZman.DAWN,
        LuachZman.MISHEYAKIR,
        Zman.SUNRISE,
        LuachZman.LATEST_SHEMA,
        LuachZman.LATEST_SHACHARIS,
        LuachZman.MIDDAY,
        LuachZman.MINCHA_GEDOLAH,
        LuachZman.MINCHA_KETANAH,
        LuachZman.PLAG_HAMINCHA,
        Zman.CANDLE_LIGHTING,
        Zman.SUNSET,
        LuachZman.RABBEINU_TAM_BEIN_HASHMASHOS,
        Zman.NIGHTFALL,
        Zman.HAVDALAH,
        LuachZman.MIDNIGHT,
        Widget.NEXT_ZMAN,
        Widget.DAY_BAR,
        Widget.SUNRISE_TO_THE_SECOND,
    ),
    CALENDAR(Widget.PARSHA, Widget.MOLAD, Widget.KIDDUSH_LEVANA, Widget.OMER),
    LEARNING(Widget.DAF_YOMI_BAVLI, Widget.DAF_YOMI_YERUSHALMI),
    ;

    val tiles: List<Tile> = tiles.toList()

    companion object {
        /** The zmanim that can be a tile, and so may take the banner too. */
        val DAY_ZMANIM: List<DayZman> = ZMANIM.tiles.filterIsInstance<DayZman>()
    }
}

/** A tile on his page: it follows the day, or stays where he put it once it [isPinned]. */
data class PlacedTile(
    val tile: Tile,
    val isPinned: Boolean = false,
)

/** What Today shows and goes by where he chose nothing (the owner, 27 December 2026). */
object StartingToday {
    val TILES: List<PlacedTile> =
        listOf(
            Zman.SUNRISE,
            LuachZman.LATEST_SHEMA,
            LuachZman.LATEST_SHACHARIS,
            LuachZman.MIDDAY,
            LuachZman.PLAG_HAMINCHA,
            Zman.SUNSET,
            Zman.NIGHTFALL,
            LuachZman.MIDNIGHT,
        ).map(::PlacedTile)

    /** The zmanim that may take the banner when they are next. */
    val MAY_LEAD: Set<DayZman> =
        setOf(
            LuachZman.LATEST_SHEMA,
            LuachZman.LATEST_SHACHARIS,
            LuachZman.MIDDAY,
            Zman.SUNSET,
            Zman.NIGHTFALL,
            LuachZman.MIDNIGHT,
        )
}
