package app.fortyseah.zmanim

/** What many learn together, a piece a day, each a tile: [CalendarDay.reading] has the day's. */
enum class Limud(
    override val key: String,
) : Tile {
    DAF_YOMI_BAVLI("daf-yomi-bavli"),
    DAF_YOMI_YERUSHALMI("daf-yomi-yerushalmi"),

    /** Dirshu's, an amud of the Bavli. */
    AMUD_YOMI("amud-yomi"),
    MISHNA_YOMIS("mishna-yomis"),
    RAMBAM_ONE_PEREK("rambam-1"),
    RAMBAM_THREE_PERAKIM("rambam-3"),
}
