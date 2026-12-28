package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.Day31OnMikvahNight
import app.fortyseah.engine.rules.Flag
import app.fortyseah.engine.rules.FlagKind
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.OrZaruaOnMikvahNight
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.Reason
import app.fortyseah.engine.rules.SeparationRules
import app.fortyseah.engine.rules.VestosRules
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.plusDays

/** What a vest's onah does on mikvah night: whether it keeps her from immersing, and what it notes and asks. */
internal class MikvahNightOnahs(
    private val sep: SeparationRules,
    private val ves: VestosRules,
    private val beinonis: BeinonisCount,
    private val flags: MutableSet<Flag>,
) {
    /** Whether [reason] keeps her from immersing on its night: a vest's own onah, the night of day 30 (18:5). */
    private fun blocksMikvahNight(reason: Reason): Boolean =
        when (reason) {
            is Reason.OrZarua -> ves.orZaruaOnMikvahNight == OrZaruaOnMikvahNight.KEPT
            is Reason.BedikahOnah -> blocksMikvahNight(reason.of)
            is Reason.OnahBeinonis -> !beinonis.isSecondDay(reason) || keepsDay31(reason)
            else -> true
        }

    /** Whether day 31, the second day of onah beinonis [reason], is kept on its night as day 30 is. */
    private fun keepsDay31(reason: Reason.OnahBeinonis): Boolean =
        when (sep.day31OnMikvahNight) {
            Day31OnMikvahNight.KEPT -> true
            Day31OnMikvahNight.KEPT_AFTER_NIGHT_ONSET -> reason.from.onah == Onah.NIGHT
            Day31OnMikvahNight.ASK_RAV, Day31OnMikvahNight.WAIVED -> false
        }

    /** Whether [reason], which keeps her from immersing on no night, is still for her rav there. */
    private fun asksRav(reason: Reason): Boolean =
        when (reason) {
            is Reason.OrZarua -> ves.orZaruaOnMikvahNight == OrZaruaOnMikvahNight.ASK_RAV
            is Reason.BedikahOnah -> asksRav(reason.of)
            else -> sep.day31OnMikvahNight == Day31OnMikvahNight.ASK_RAV
        }

    /** [found] without the onahs that the settings set aside for a mikvah night of [cycles]: they are permitted then. */
    fun withoutSetAside(
        cycles: List<Cycle>,
        found: Map<OnahSlot, List<Reason>>,
    ): Map<OnahSlot, List<Reason>> {
        val nights = cycles.filterNot { it.endedBySighting }.mapNotNull { it.mikvahNightSlot }
        return found - nights.filter { night -> found[night].orEmpty().none { blocksMikvahNight(it) || asksRav(it) } }
    }

    /** The question whose stricter side has [reason], an onah on mikvah night, keep her from immersing. */
    private fun stricterBlock(reason: Reason): RavQuestion? =
        when {
            reason is Reason.OrZarua -> RavQuestion.OR_ZARUA_ON_MIKVAH_NIGHT
            reason is Reason.BedikahOnah -> stricterBlock(reason.of)
            reason !is Reason.OnahBeinonis || !beinonis.isDay31(reason) -> null
            beinonis.isSecondDay(reason) -> RavQuestion.DAY_31_ON_MIKVAH_NIGHT
            else -> RavQuestion.DAY_31_ALONE
        }

    /**
     * The questions whose stricter side alone keeps her from immersing on a night of [reasons]: none when another
     * of them would anyway, so a notice comes only where the question changes the night.
     */
    fun blockingQuestions(reasons: List<Reason>): List<RavQuestion> {
        val questions = reasons.filter(::blocksMikvahNight).map(::stricterBlock)
        return if (null in questions) emptyList() else questions.filterNotNull().distinct()
    }

    /** The nights a vest's own onah keeps her from immersing on, from the mikvah night still ahead, if any. */
    fun blockedNights(
        cycles: List<Cycle>,
        projection: VestosProjection,
        kavuahs: KavuaResult,
    ): Map<OnahSlot, List<Reason>> {
        val ahead = cycles.lastOrNull()?.takeIf { it.mikvahNightAhead }?.mikvahNightSlot ?: return emptyMap()
        return projection
            .project(ahead.dayDate, ahead.dayDate.plusDays(MAX_MOVE_DAYS), kavuahs)
            .filterKeys { it.onah == Onah.NIGHT }
            .mapValues { (_, reasons) -> reasons.filter(::blocksMikvahNight) }
            .filterValues { it.isNotEmpty() }
    }

    /** A note on each mikvah night of [cycles] in an onah of [found], by what the onah is and what the settings do. */
    fun flag(
        cycles: List<Cycle>,
        found: Map<OnahSlot, List<Reason>>,
    ) {
        for (c in cycles) {
            val night = c.mikvahNight ?: continue
            if (c.endedBySighting) continue
            val reasons = c.mikvahNightSlot?.let(found::get) ?: continue
            val orZarua =
                when (ves.orZaruaOnMikvahNight) {
                    OrZaruaOnMikvahNight.ASK_RAV -> FlagKind.ONAH_ON_MIKVAH_NIGHT
                    OrZaruaOnMikvahNight.WAIVED_AFTER_BEDIKAH -> FlagKind.OR_ZARUA_ON_MIKVAH_NIGHT_BEDIKAH
                    OrZaruaOnMikvahNight.KEPT, OrZaruaOnMikvahNight.WAIVED -> null
                }
            // A vest's onah that stays on mikvah night: apart that night, or a rav is asked, by the setting.
            val onVest =
                sep.vestOnahOnMikvahNight.run {
                    note.takeIf { reasons.any { blocksMikvahNight(it) && (!kavuaOnly || it.ofKavua) } }
                }
            val kinds =
                if (onVest != null) {
                    listOf(onVest)
                } else {
                    listOfNotNull(
                        FlagKind.DAY_31_ON_MIKVAH_NIGHT.takeIf {
                            sep.day31OnMikvahNight == Day31OnMikvahNight.ASK_RAV &&
                                reasons.any { it is Reason.OnahBeinonis && beinonis.isSecondDay(it) }
                        },
                        orZarua?.takeIf { reasons.any { it is Reason.OrZarua } },
                    )
                }
            flags += kinds.map { Flag(it, night, c.hefsekId) }
            // A vest's onah that stays apart on mikvah night by a stricter default: a question for her rav too.
            if (onVest != null) {
                val at = c.hefsekAt ?: night
                flags += blockingQuestions(reasons).map { Flag.ask(it, at, c.hefsekId) }
            }
        }
    }

    companion object {
        /** How many nights past the planned one a mikvah night can move. */
        const val MAX_MOVE_DAYS = 7
    }
}

/** The onah of the cycle's mikvah night, as the hefsek planned it at its place. */
internal val Cycle.mikvahNightSlot: OnahSlot? get() = mikvahNightDate?.let(OnahSlot::nightAfter)
