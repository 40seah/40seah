package app.fortyseah.engine.calculator

import app.fortyseah.engine.rules.Cycle
import app.fortyseah.engine.rules.Day31OnMikvahNight
import app.fortyseah.engine.rules.Flag
import app.fortyseah.engine.rules.FlagKind
import app.fortyseah.engine.rules.LeftToRav
import app.fortyseah.engine.rules.OnahSlot
import app.fortyseah.engine.rules.OrZaruaOnMikvahNight
import app.fortyseah.engine.rules.RavLine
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
    private val openForRav: Set<LeftToRav>,
    private val flags: MutableSet<Flag>,
) {
    /** Whether [reason] is kept on mikvah night, by moving it or staying apart: of a kavua alone, by the setting. */
    private fun blocksMikvahNight(reason: Reason): Boolean =
        (!sep.vestOnahOnMikvahNight.kavuaOnly || reason.ofKavua) && isKept(reason)

    /** Whether [reason]'s onah is kept on its night: a vest's own onah, the night of day 30 (18:5). */
    private fun isKept(reason: Reason): Boolean =
        when (reason) {
            is Reason.OrZarua -> ves.orZaruaOnMikvahNight == OrZaruaOnMikvahNight.KEPT
            is Reason.BedikahOnah -> isKept(reason.of)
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
            is Reason.OrZarua -> {
                ves.orZaruaOnMikvahNight == OrZaruaOnMikvahNight.ASK_RAV
            }

            is Reason.BedikahOnah -> {
                asksRav(reason.of)
            }

            is Reason.OnahBeinonis -> {
                beinonis.isSecondDay(reason) && sep.day31OnMikvahNight == Day31OnMikvahNight.ASK_RAV
            }

            else -> {
                false
            }
        }

    /**
     * [found] without the onahs that the settings set aside for the night she immersed in each of [cycles], or else the
     * planned one. One set aside only with a condition, which [flag] says ahead, stays on a night not planned.
     */
    fun withoutSetAside(
        cycles: List<Cycle>,
        found: Map<OnahSlot, List<Reason>>,
    ): Map<OnahSlot, List<Reason>> {
        val setAside =
            cycles.filterNot { it.endedBySighting }.mapNotNull { c ->
                val planned = c.mikvahNightSlot
                val night = c.mikvahDay?.let { OnahSlot(it, Onah.NIGHT) } ?: planned
                night?.takeIf {
                    found[it].orEmpty().none { reason ->
                        blocksMikvahNight(reason) || asksRav(reason) || (it != planned && noteOf(reason) != null)
                    }
                }
            }
        return found - setAside
    }

    /** The question whose stricter side has [reason], an onah on mikvah night, keep her from immersing. */
    private fun stricterBlock(reason: Reason): RavQuestion? =
        when (reason) {
            is Reason.OrZarua -> RavQuestion.OR_ZARUA_ON_MIKVAH_NIGHT
            is Reason.BedikahOnah -> stricterBlock(reason.of)
            is Reason.OnahBeinonis -> RavQuestion.DAY_31_ON_MIKVAH_NIGHT.takeIf { beinonis.isSecondDay(reason) }
            else -> null
        }

    /**
     * The questions whose stricter side alone keeps her from immersing on a night of [reasons]: none when another
     * of them would anyway, so a notice comes only where the question changes the night.
     */
    fun blockingQuestions(reasons: List<Reason>): List<RavQuestion> {
        val questions = reasons.filter(::blocksMikvahNight).map(::stricterBlock)
        return if (null in questions) emptyList() else questions.filterNotNull().distinct()
    }

    /** The note that [reasons] moved mikvah night: for her rav where only day 30's night after a day onset did. */
    fun moveNote(reasons: List<Reason>): FlagKind =
        if (RavLine.DAY_30_AFTER_A_DAY_ONSET in openForRav &&
            reasons.all { it is Reason.OnahBeinonis && beinonis.isDay30(it) && it.from.onah == Onah.DAY }
        ) {
            FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH_ASK_RAV
        } else {
            FlagKind.MIKVAH_NIGHT_MOVED_FOR_ONAH
        }

    /** The nights a vest's own onah keeps her from immersing on, from the mikvah night still ahead, if any. */
    fun blockedNights(
        cycles: List<Cycle>,
        projection: VestosProjection,
        kavuahs: List<SetKavua>,
    ): Map<OnahSlot, List<Reason>> {
        val ahead = cycles.lastOrNull()?.takeIf { it.mikvahNightAhead }?.mikvahNightSlot ?: return emptyMap()
        return projection
            .project(ahead.dayDate, ahead.dayDate.plusDays(MAX_MOVE_DAYS), kavuahs)
            .onahs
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
            // A vest's onah that stays on mikvah night: apart that night, or a rav is asked, by the setting.
            val onVest = sep.vestOnahOnMikvahNight.note.takeIf { reasons.any(::blocksMikvahNight) }
            val kinds = if (onVest != null) listOf(onVest) else reasons.mapNotNull(::noteOf)
            flags += kinds.map { Flag(it, night, c.hefsekId) }
            // A vest's onah that stays apart on mikvah night until her rav answers: his question too.
            if (onVest != null) {
                val at = c.hefsekAt ?: night
                flags += blockingQuestions(reasons).map { Flag.ask(it, at, c.hefsekId) }
            }
        }
    }

    /** The note on [reason], an onah that does not keep her from immersing, if it has one. */
    private fun noteOf(reason: Reason): FlagKind? =
        when {
            reason is Reason.OrZarua && ves.orZaruaOnMikvahNight == OrZaruaOnMikvahNight.WAIVED_AFTER_BEDIKAH -> {
                FlagKind.OR_ZARUA_ON_MIKVAH_NIGHT_BEDIKAH
            }

            !asksRav(reason) -> {
                null
            }

            reason is Reason.OrZarua -> {
                FlagKind.ONAH_ON_MIKVAH_NIGHT
            }

            else -> {
                FlagKind.DAY_31_ON_MIKVAH_NIGHT
            }
        }

    companion object {
        /** How many nights past the planned one a mikvah night can move. */
        const val MAX_MOVE_DAYS = 7
    }
}

/** The onah of the cycle's mikvah night, as the hefsek planned it at its place. */
internal val Cycle.mikvahNightSlot: OnahSlot? get() = mikvahNightDate?.let(OnahSlot::nightAfter)
