package app.fortyseah.ui

/** The four tabs of the bottom bar, in order. The spec allows no other top-level navigation. */
enum class Tab(
    val label: String,
) {
    Today("Today"),
    Calendar("Calendar"),
    Zmanim("Zmanim"),
    Settings("Settings"),
}
