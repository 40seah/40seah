package app.fortyseah.zmanim

/**
 * Whose shitos a person goes by: a shita for each zman (ADR 0135). It names only what differs from the [GRA]'s, which
 * has KosherKotlin's own times where he has none. Adding one is adding its list.
 */
class ZmanimPreset(
    val authority: Authority,
    /** Where it is listed, which says nothing of its shitos (ADR 0144). */
    val group: MinhagGroup,
    tzeis: String? = null,
    shitos: Map<LuachZman, String> = emptyMap(),
) {
    /** What it names is over this; null for the one all the others start from. */
    private val under: ZmanimPreset? = if (authority == Authority.GRA) null else GRA

    /** The shita of each luach time that is on. */
    val shitos: Map<LuachZman, Shita> =
        under?.shitos.orEmpty() + shitos.mapValues { (zman, key) -> checkNotNull(zman.library.of(key)) { key } }

    /** The [shitos] as a person's own choices are given: some for each time that is on. */
    val chosen: Map<LuachZman, List<Shita>> get() = shitos.mapValues { (_, shita) -> listOf(shita) }

    val tzeis: Shita = tzeis?.let { checkNotNull(TZEIS_SHITOS.of(it)) { it } } ?: checkNotNull(under).tzeis

    /** Tzeis by this preset, [END_OF_SHABBOS], and the usual candle lighting. */
    val rules: TimeRules = TimeRules(nightfall = TwilightRule.ByShita(this.tzeis), havdalah = END_OF_SHABBOS)

    companion object {
        /**
         * Shabbos and Yom Tov end at 8.5 degrees whatever tzeis is, or at tzeis if it is later: the Baal HaTanya's own end
         * of them (ADR 0122), and an early tzeis is not to be relied on for it (ADR 0135).
         */
        val END_OF_SHABBOS: TwilightRule = TwilightRule.ByShita(checkNotNull(TZEIS_SHITOS.of("8.5-degrees")))

        /** The zmanim that go by the hours of the day, which the library has by every preset's name. */
        private val BY_HOURS =
            listOf(
                LuachZman.LATEST_SHEMA,
                LuachZman.LATEST_SHACHARIS,
                LuachZman.MINCHA_GEDOLAH,
                LuachZman.MINCHA_KETANAH,
                LuachZman.PLAG_HAMINCHA,
            )

        /** So do these, which it has not by Ateret Torah's. */
        private val CHAMETZ = listOf(LuachZman.LATEST_EATING_CHAMETZ, LuachZman.LATEST_BURNING_CHAMETZ)

        /** Its alos and tzeis, 16.1 and 8.5 degrees, are the library's plain ones, as is Kiddush Levana. */
        val GRA: ZmanimPreset =
            ZmanimPreset(
                Authority.GRA,
                MinhagGroup.ASHKENAZI,
                tzeis = "8.5-degrees",
                shitos =
                    (BY_HOURS + CHAMETZ).associateWith { "gra" } +
                        mapOf(
                            LuachZman.DAWN to "16.1-degrees",
                            LuachZman.MIDDAY to "chatzos",
                            LuachZman.MIDNIGHT to "chatzos",
                            LuachZman.EARLIEST_KIDDUSH_LEVANA to "7-days",
                            LuachZman.LATEST_KIDDUSH_LEVANA to "between-moldos",
                        ),
            )

        /** Its alos, tzeis and end of Shabbos are 40seah's Chabad preset's too (ADR 0144). */
        val BAAL_HATANYA: ZmanimPreset =
            ZmanimPreset(
                Authority.BAAL_HATANYA,
                MinhagGroup.CHASSIDISH,
                tzeis = "6-degrees",
                shitos = (BY_HOURS + CHAMETZ).associateWith { "baal-hatanya" } + (LuachZman.DAWN to "16.9-degrees"),
            )

        /** The preset stored by [key], or the one all start from when there is none by it. */
        fun of(key: String?): ZmanimPreset = ALL.firstOrNull { it.authority.key == key } ?: GRA

        /** The presets to choose from, in their order: what KosherKotlin labels with each one's name (ADR 0135). */
        val ALL: List<ZmanimPreset> =
            listOf(
                GRA,
                BAAL_HATANYA,
                ZmanimPreset(
                    Authority.ATERET_TORAH,
                    MinhagGroup.SEPHARDI,
                    tzeis = "ateret-torah",
                    shitos = BY_HOURS.associateWith { "ateret-torah" },
                ),
            )
    }
}

/** The shitos of this zman to show first, where it has a choice: the usual ones, and whatever a preset goes by. */
val DayZman.common: List<Shita>
    get() =
        when (this) {
            is LuachZman -> library.common + ZmanimPreset.ALL.mapNotNull { it.shitos[this] }
            Zman.NIGHTFALL -> TZEIS_SHITOS.common + ZmanimPreset.ALL.map { it.tzeis }
            else -> emptyList()
        }.distinct()

/** Every shita of this zman, where it has a choice. */
val DayZman.allShitos: List<Shita>
    get() =
        when (this) {
            is LuachZman -> library.all
            Zman.NIGHTFALL -> TZEIS_SHITOS.all
            else -> emptyList()
        }
