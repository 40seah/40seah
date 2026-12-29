package app.fortyseah.zmanim

/** What a tile of the zmanim app's Today can show: a [DayZman] or a [Widget]. Phones store its [key]. */
sealed interface Tile {
    /** It never changes, or the user's tile is lost. */
    val key: String

    companion object {
        /** The tile stored by [key]; null when this version has none by it. */
        fun of(key: String): Tile? = TileGroup.entries.flatMap { it.tiles }.firstOrNull { it.key == key }
    }
}

/** A zman of a day: one that every list shows ([Zman]), or a luach's ([LuachZman]). */
sealed interface DayZman : Tile {
    /** It comes on some days only, and is not listed on the others. */
    val isOccasional: Boolean

    /** The shita of a time that has one alone; else null. */
    val only: Shita? get() = null
}

/** The tiles that are not one zman. */
enum class Widget(
    override val key: String,
    val group: TileGroup,
) : Tile {
    NEXT_ZMAN("next-zman", TileGroup.ZMANIM),
    DAY_BAR("day-bar", TileGroup.ZMANIM),
    SUNRISE_TO_THE_SECOND("sunrise-to-the-second", TileGroup.ZMANIM),
    PARSHA("parsha", TileGroup.CALENDAR),
    MOLAD("molad", TileGroup.CALENDAR),
    KIDDUSH_LEVANA("kiddush-levana", TileGroup.CALENDAR),
    OMER("omer", TileGroup.CALENDAR),
    DAF_YOMI_BAVLI("daf-yomi-bavli", TileGroup.LEARNING),
    DAF_YOMI_YERUSHALMI("daf-yomi-yerushalmi", TileGroup.LEARNING),
}

/** Every tile there is, in the groups and the order they are offered in: some of the [zmanim], then the [Widget]s. */
enum class TileGroup(
    private vararg val zmanim: DayZman,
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
    ),
    CALENDAR,
    LEARNING,
    ;

    val tiles: List<Tile> get() = zmanim.toList() + Widget.entries.filter { it.group == this }

    companion object {
        /** The zmanim that can be a tile, and so may take the banner too. */
        val DAY_ZMANIM: List<DayZman> = ZMANIM.zmanim.toList()
    }
}

/** A tile on the user's page: it follows the day, or once it [isPinned] keeps its place in the list. */
data class PlacedTile(
    val tile: Tile,
    val isPinned: Boolean = false,
)

/** What Today shows and goes by where the user chose nothing (the owner, 27 December 2026). */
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
