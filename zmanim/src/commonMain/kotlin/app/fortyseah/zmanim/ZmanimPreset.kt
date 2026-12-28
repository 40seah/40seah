package app.fortyseah.zmanim

/**
 * Whose shitos a person goes by: a shita for each zman (ADR 0135). It names only what differs from the preset it is
 * [within], or from the [GRA]'s, which has KosherKotlin's own times where he has none. Adding one is adding its list.
 */
class ZmanimPreset(
    val authority: Authority,
    /** The group it is in, itself a preset; null at the top. */
    val within: ZmanimPreset? = null,
    tzeis: String? = null,
    shitos: Map<LuachZman, String> = emptyMap(),
) {
    /** What it names is over this; null for the one all the others start from. */
    private val under: ZmanimPreset? = within ?: if (authority == Authority.GRA) null else GRA

    /** The shita of each luach time that is on. */
    val shitos: Map<LuachZman, Shita> =
        under?.shitos.orEmpty() + shitos.mapValues { (zman, key) -> checkNotNull(zman.library.of(key)) { key } }

    val tzeis: Shita = tzeis?.let { checkNotNull(TZEIS_SHITOS.of(it)) { it } } ?: checkNotNull(under).tzeis

    /** Tzeis by this preset, and the usual candle lighting. */
    val rules: TimeRules = TimeRules(nightfall = TwilightRule.ByShita(this.tzeis))

    companion object {
        /** Its alos and tzeis, 16.1 and 8.5 degrees, are the library's plain ones, as is Kiddush Levana. */
        val GRA: ZmanimPreset =
            ZmanimPreset(
                Authority.GRA,
                tzeis = "8.5-degrees",
                shitos =
                    mapOf(
                        LuachZman.DAWN to "16.1-degrees",
                        LuachZman.LATEST_SHEMA to "gra",
                        LuachZman.LATEST_SHACHARIS to "gra",
                        LuachZman.LATEST_EATING_CHAMETZ to "gra",
                        LuachZman.LATEST_BURNING_CHAMETZ to "gra",
                        LuachZman.MIDDAY to "chatzos",
                        LuachZman.MINCHA_GEDOLAH to "gra",
                        LuachZman.MINCHA_KETANAH to "gra",
                        LuachZman.PLAG_HAMINCHA to "gra",
                        LuachZman.MIDNIGHT to "chatzos",
                        LuachZman.EARLIEST_KIDDUSH_LEVANA to "7-days",
                        LuachZman.LATEST_KIDDUSH_LEVANA to "between-moldos",
                    ),
            )

        /** The preset stored by [key], or the one all start from when there is none by it. */
        fun of(key: String?): ZmanimPreset = ALL.firstOrNull { it.authority.key == key } ?: GRA

        /** The presets to choose from, in their order: what KosherKotlin labels with each one's name (ADR 0135). */
        val ALL: List<ZmanimPreset> =
            listOf(
                GRA,
                ZmanimPreset(
                    Authority.BAAL_HATANYA,
                    tzeis = "6-degrees",
                    shitos =
                        mapOf(LuachZman.DAWN to "16.9-degrees") +
                            listOf(
                                LuachZman.LATEST_SHEMA,
                                LuachZman.LATEST_SHACHARIS,
                                LuachZman.LATEST_EATING_CHAMETZ,
                                LuachZman.LATEST_BURNING_CHAMETZ,
                                LuachZman.MINCHA_GEDOLAH,
                                LuachZman.MINCHA_KETANAH,
                                LuachZman.PLAG_HAMINCHA,
                            ).associateWith { "baal-hatanya" },
                ),
                ZmanimPreset(
                    Authority.ATERET_TORAH,
                    tzeis = "40-minutes",
                    shitos =
                        listOf(
                            LuachZman.LATEST_SHEMA,
                            LuachZman.LATEST_SHACHARIS,
                            LuachZman.MINCHA_GEDOLAH,
                            LuachZman.MINCHA_KETANAH,
                            LuachZman.PLAG_HAMINCHA,
                        ).associateWith { "ateret-torah" },
                ),
            )
    }
}
