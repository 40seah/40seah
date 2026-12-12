package app.fortyseah.engine

/**
 * Entry point of the halachic engine.
 *
 * The engine is pure Kotlin with no platform dependencies: it takes the user's entries and settings
 * and calculates everything else. Zmanim, Hebrew dates, onahs and Shabbos and Yom Tov windows are in
 * [app.fortyseah.engine.time]; M2 adds the timeline calculation.
 */
object Engine {
    /** Version of the engine's calculation rules, raised when a change can alter a past result. */
    const val RULES_VERSION: Int = 1
}
