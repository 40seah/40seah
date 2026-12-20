package app.fortyseah.engine.rules

/**
 * An open question for the rav whose stricter side is a setting's default until he answers, numbered as in the owner's
 * rulings log (ADR 0086); a [FlagKind.STRICTER_DEFAULT] flag carries it for the shared notice.
 */
enum class RavQuestion(
    val number: Int,
) {
    /** An Or Zarua onah on mikvah night keeps her from immersing. */
    OR_ZARUA_ON_MIKVAH_NIGHT(9),

    /** The night of day 31 on mikvah night keeps her from immersing. */
    DAY_31_ON_MIKVAH_NIGHT(10),

    /** A mikvah night moved onto Yom Tov night moves past it. */
    MOVED_ONTO_YOM_TOV(17),

    /** Day 31 as her only day of onah beinonis keeps every rule of it. */
    DAY_31_ALONE(24),
}
