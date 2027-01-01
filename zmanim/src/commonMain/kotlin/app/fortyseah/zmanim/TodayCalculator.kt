package app.fortyseah.zmanim

import app.fortyseah.places.Place
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewMonth
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.JewishDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atStartOfDayIn
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Everything the zmanim app's Today shows at [now] in [place], by this clock and the user's [choices]. */
fun HalachicClock.today(
    now: Instant,
    place: Place,
    choices: TodayChoices,
): Today = TodayCalculator(ZmanTimes(this, place, now, choices.shitos), choices).today()

/** What the zmanim app's home screen widgets show at [now] in [place], worked out with [today]. */
fun HalachicClock.atAGlance(
    now: Instant,
    place: Place,
    choices: TodayChoices,
): AtAGlance = TodayCalculator(ZmanTimes(this, place, now, choices.shitos), choices).atAGlance()

private class TodayCalculator(
    private val times: ZmanTimes,
    private val choices: TodayChoices,
) {
    private val clock = times.clock
    private val place = times.place
    private val now = times.now

    /** The civil date whose daytime is of the day it is now. */
    private val date: LocalDate = dayOf(now)
    private val evening: LocalDate = date.eveningBefore()

    /** The day before, the day it is and the next: what is on now or comes next is of one of them. */
    private val days = listOf(evening, date, date.dayOfNightAfter())
    private val alos: Shita = dawnOf(choices.shitos)
    private val isNight: Boolean = morningOf(date)?.let { now < it } == true
    private val day: CalendarDay = clock.calendarDay(date, place)
    private val mayBeNext: List<ZmanFact> = mayBeNext()
    private val next: ZmanFact =
        checkNotNull(mayBeNext.firstToEnd { it.openUntil }) { "Chatzos comes every day" }

    fun today(): Today {
        val cards = cards()
        val facts = choices.tiles.mapNotNull { placed -> factOf(placed.tile)?.let { placed to it } }
        val arc = arc()
        return Today(
            day,
            isNight,
            stillOn(),
            times.sun(date).kind,
            sky(arc),
            arc,
            cards,
            tiles(facts, underNextZman = cards.first { it.level == CardLevel.LEADS }.matter is NextZman),
            tiles(facts, underNextZman = false),
        )
    }

    fun atAGlance(): AtAGlance {
        val today = today()
        val leading =
            when (val leader = today.cards[today.leader].matter) {
                is NextZman -> leader.zman
                is Candles -> leader.zman
                else -> null
            }
        val zmanim = zmanim()
        return AtAGlance(
            today = today,
            passed = mayBeNext.filter { it.state == ZmanState.PASSED }.maxByOrNull { checkNotNull(it.at) },
            after = mayBeNext.filter { it != leading }.firstToEnd { it.openUntil },
            zmanim = zmanim,
            next = zmanim.firstToEnd { it.openUntil },
            rest = comingRest(),
        )
    }

    // The day.

    /** When the day of [date] is over: at nightfall, or at chatzos halaylah where there is none. */
    private fun endOf(date: LocalDate): Instant =
        Zman.NIGHTFALL.on(times.sun(date).times) ?: checkNotNull(times.timeOf(LuachZman.MIDNIGHT, date))

    /** The civil date whose daytime is of the day [instant] is in. In the far north a day can go on past 12 AM. */
    private fun dayOf(instant: Instant): LocalDate {
        val civil = place.dateOf(instant)
        return listOf(civil.eveningBefore(), civil).firstOrNull { instant < endOf(it) } ?: civil.dayOfNightAfter()
    }

    /** When the night before [date]'s daytime ends, by the user's alos. */
    private fun morningOf(date: LocalDate): Instant? = clock.nightEndOf(date, place, alos, endOf(date.eveningBefore()))

    /** The Shabbos of the [evening], or the Yom Tov that ends on it, until its own end is over. */
    private fun stillOn(): RestEnd? {
        val rest = clock.calendarDay(evening, place).takeIf { it.isShabbos || it.endsTonight }
        return rest
            ?.let { RestEnd(it, Zman.HAVDALAH.on(times.sun(evening).times)) }
            ?.takeIf { (_, at) -> isNight && at != null && now < at }
    }

    /** The first day of the month after [date]'s. */
    private fun monthAfter(date: LocalDate): LocalDate = hebrewMonthDays(date).endInclusive.dayOfNightAfter()

    private fun stretch(
        from: Instant,
        until: Instant,
    ): Stretch {
        val whole = Stretch(from, until, passed = 0f)
        return whole.copy(passed = whole.placeOf(now).coerceIn(0f, 1f))
    }

    /** The moon's place in its month in the night of [date], at 12 AM. */
    private fun moonOn(date: LocalDate): Float = moonAt(date.atStartOfDayIn(place.timeZone))

    // The zman that is next.

    /** The zmanim of [days] that may lead, or all that are on where none of those can still be made. */
    private fun mayBeNext(): List<ZmanFact> {
        val on = TileGroup.DAY_ZMANIM.filter(times::isOn)

        fun onDays(zmanim: List<DayZman>) = days.flatMap { day -> zmanim.map { times.fact(it, day) } }
        return onDays(on.filter { it in choices.mayLead }).takeIf { may -> may.any { it.openUntil != null } }
            ?: onDays(on)
    }

    // The banner's cards.

    /** The cards of now, each with what names its coming, in their fixed order. */
    private fun cards(): List<BannerCard> {
        val year = day.hebrewDate.year
        val matters =
            listOfNotNull(
                NextZman(next) to "next-zman",
                chametz()?.let { it to "chametz-$year" },
                fast()?.let { it to "fast-${it.day.date}" },
                candles()?.let { it to "candles-$date" },
                chanukah()?.let { it to "chanukah-$year" },
                omer()?.let { it to "omer-$year" },
                kiddushLevana(date)?.takeIf(::isInTheRow)?.let { it to "kiddush-levana-${it.nights.first().first}" },
                veseinTalUmatar()?.let { it to comingOf(it.evening) },
                shabbosMevorchim()?.let { it to "shabbos-mevorchim-${it.shabbos}" },
            )
        val leader = leaderOf(matters.map { it.first })
        return matters.map { (matter, coming) ->
            val level =
                when {
                    matter === leader -> CardLevel.LEADS
                    coming in choices.seen -> CardLevel.QUIET
                    else -> CardLevel.ANNOUNCED
                }
            BannerCard(matter, coming, level)
        }
    }

    /** The first rule that holds decides: today's soonest deadline, any other fast, tonight's count, the last night. */
    private fun leaderOf(matters: List<Matter>): Matter =
        matters.firstToEnd(::deadlineOf)
            ?: matters.firstOrNull { it is Fast }
            ?: matters.firstOrNull { (it is OmerCount && isNight) || (it is Chanukah && it.leads()) }
            ?: matters.firstOrNull { it is KiddushLevana && it.isLast && it.left != null }
            ?: matters.first()

    /** When what has to be done today by a [matter] is over; null where nothing has. */
    private fun deadlineOf(matter: Matter): Instant? =
        when (matter) {
            is Chametz -> {
                matter.soonest?.openUntil
            }

            is Fast -> {
                matter.at.takeIf { matter.hasBegun || matter.day.isTishaBav }
            }

            is Candles -> {
                matter.zman.at
            }

            else -> {
                null
            }
        }

    /** From an hour before the candles are lit, on Friday until shkiah. */
    private fun Chanukah.leads(): Boolean {
        val isShabbos = candles.evening == ChanukahEvening.BEFORE_SHABBOS && (isNight || isOver(Zman.SUNSET))
        return !isShabbos && candles.at?.let { now >= it - CHANUKAH_LEADS_BEFORE } == true
    }

    private fun isOver(zman: Zman) = times.timeOf(zman, date)?.let { now >= it } == true

    /** On Erev Pesach by day, until candles are lit, or shkiah where they are lit later. */
    private fun chametz(): Chametz? {
        if (isNight || !day.isErevPesach) return null
        val until = times.timeOf(Zman.CANDLE_LIGHTING, date) ?: times.timeOf(Zman.SUNSET, date)
        val netz = times.timeOf(Zman.SUNRISE, date)
        if (netz == null || until == null || now >= until) return null
        val deadlines =
            listOf(LuachZman.LATEST_EATING_CHAMETZ, LuachZman.LATEST_BURNING_CHAMETZ)
                .map { times.fact(it, date) }
                .mapNotNull { zman -> zman.at?.let { zman to stretch(netz, it) } }
        return Chametz(deadlines).takeIf { deadlines.isNotEmpty() }
    }

    /**
     * From nightfall before a fast until it ends, or without an end until the day does, and all of the day before Tisha
     * B'Av, which begins at shkiah.
     */
    private fun fast(): Fast? {
        val (day, span) =
            fastOf(date)
                ?: fastOf(date.dayOfNightAfter())?.takeIf { (day, span) ->
                    !isNight && day.isTishaBav && span.from != null
                }
                ?: return null
        val (from, until) = span
        val hasBegun = from == null || now >= from
        if (from == null && until == null) return null
        return Fast(
            day = day,
            span = span,
            stretch = if (from == null || until == null || !hasBegun) null else stretch(from, until),
            hasBegun = hasBegun,
            left = (if (hasBegun) until else from)?.let(times::away),
            dawn =
                alos.takeUnless {
                    day.isTishaBav || times.timesOf(
                        LuachZman.DAWN,
                        day.date,
                        listOf(it),
                    )[it] == null
                },
        )
    }

    private fun fastOf(date: LocalDate): Pair<CalendarDay, ToldSpan>? =
        clock.fastOn(date, place, alos)?.let { clock.calendarDay(date, place) to it }

    private fun candles(): Candles? {
        val zman = times.fact(Zman.CANDLE_LIGHTING, date)
        if (isNight || zman.at == null || zman.state != ZmanState.AHEAD) return null
        val rest = date.dayOfNightAfter()
        val (_, ends) = restFrom(rest)
        return Candles(zman, isForShabbos = clock.calendarDay(rest, place).isShabbos, ends = ends)
    }

    /** The first Shabbos or Yom Tov on [from] or after it that is not over, days in a row as one, and its end. */
    private fun restFrom(from: LocalDate): Pair<RestWindow, RestEnd> =
        clock
            .restWindows(from, from.plusDays(DateTimeUnit.WEEK.days), place)
            .first { now < times.endOf(it) }
            .let { it to RestEnd(it.days.last(), times.timeOf(Zman.HAVDALAH, it.last)) }

    private fun comingRest(): ComingRest {
        val (window, ends) = restFrom(evening)
        val lightings =
            (listOf(window.eve) + window.days.map { it.date }).filter { clock.lightsCandlesBeforeSunsetOn(it, place) }
        // By shkiah as it is told, or where the sun never sets by what stands in its place, which no list has.
        val lighting =
            lightings.firstOrNull { day -> Zman.SUNSET.on(times.sun(day).times)?.let { now < it } ?: true }
                ?: lightings.last()
        return ComingRest(
            days = window.days,
            candles = times.fact(Zman.CANDLE_LIGHTING, lighting),
            ends = ends,
            parsha = window.days.firstNotNullOfOrNull { it.parsha },
        )
    }

    private fun chanukah(): Chanukah? {
        val evening = if (isNight) evening else date
        val candles = clock.chanukahLitOn(evening, place, choices.chanukah) ?: return null
        return Chanukah(
            night = checkNotNull(clock.calendarDayOfNightAfter(evening, place).dayOfChanukah),
            candles = candles,
            isTimeToLight = candles.at?.let { now >= it } == true,
            away = candles.at?.let(times::away),
        )
    }

    private fun omer(): OmerCount? {
        val count = day.omer ?: return null
        val (from, until) = clock.omerCountedOn(evening, place, alos) ?: return null
        val isCounted = from != null && until != null && now >= from && now < until
        val tonight = clock.calendarDay(date.dayOfNightAfter(), place).omer
        return OmerCount(count, isCounted, tonight.takeUnless { isCounted })
    }

    /** The next 16th of Nisan, the first day of the Omer (Orach Chaim 489:1). */
    private fun firstOmer(): LocalDate {
        val year = day.hebrewDate.year
        return listOf(year, year + 1)
            .map { JewishDate(HebrewLocalDate(it, HebrewMonth.NISSAN, OMER_BEGINS)).gregorianLocalDate }
            .first { it > date }
    }

    /** The Kiddush Levana of the Hebrew month of [date]; null where the sun gives it no beginning or no end. */
    private fun kiddushLevana(date: LocalDate): KiddushLevana? {
        val earliest = times.shitaOf(LuachZman.EARLIEST_KIDDUSH_LEVANA) ?: return null
        val latest = times.shitaOf(LuachZman.LATEST_KIDDUSH_LEVANA) ?: return null
        val span = clock.kiddushLevanaIn(date, place, earliest, latest, alos)
        val (from, until) = span
        if (from == null || until == null || from >= until) return null
        val nights = (dayOf(from)..dayOf(until)).toList()
        val tonight = if (isNight) this.date else this.date.dayOfNightAfter()
        return KiddushLevana(
            span = span,
            nights = nights.map { it.eveningBefore() to moonOn(it) },
            tonight = nights.indexOf(tonight).takeIf { it >= 0 && now < until },
            isLast = tonight == nights.last() && now < until,
            left = times.away(until).takeIf { isNight && now >= from && now < until },
        )
    }

    /** At night while it is open, and by day only before its last night. */
    private fun isInTheRow(month: KiddushLevana) = month.left != null || (month.isLast && !isNight)

    /** The day it begins with its night, and the days after it until it was seen. */
    private fun veseinTalUmatar(): VeseinTalUmatar? {
        val today = if (isNight) evening else date
        val began =
            (0..<VESEIN_TAL_UMATAR_DAYS)
                .map { today.plusDays(-it) }
                .firstOrNull { clock.calendarDay(it, place).isVeseinTalUmatarStartingTonight }
        return began
            ?.takeIf { it == today || comingOf(it) !in choices.seen }
            ?.let { VeseinTalUmatar(it, isTonight = it == today) }
    }

    private fun comingOf(veseinTalUmatar: LocalDate) = "vesein-tal-umatar-$veseinTalUmatar"

    /** On that Shabbos and the day before it, by day. */
    private fun shabbosMevorchim(): ShabbosMevorchim? {
        val shabbos =
            listOf(date, date.dayOfNightAfter())
                .map { clock.calendarDay(it, place) }
                .firstOrNull { it.isShabbosMevorchim && !isNight } ?: return null
        val first = monthAfter(shabbos.date)
        val days = (shabbos.date..first).toList()
        return ShabbosMevorchim(
            shabbos = shabbos.date,
            month = first.hebrewDate(),
            roshChodesh = days.filter { clock.calendarDay(it, place).isRoshChodesh },
            molad = shabbos.comingMolad.announced(),
            moons = days.map { it to moonOn(it) },
            moladDay = days.indexOf(shabbos.comingMolad.announced().day()).takeIf { it >= 0 },
        )
    }

    /** A molad KosherKotlin has by the civil date and from 12 AM, as it is announced. */
    private fun JewishDate.announced(): Molad {
        val afterMidnight = moladHours < MOLAD_DAY_HOUR
        return Molad(
            date = if (afterMidnight) gregorianLocalDate.eveningBefore() else gregorianLocalDate,
            isAtNight = afterMidnight || moladHours >= MOLAD_NIGHT_HOUR,
            time = LocalTime(moladHours, moladMinutes),
            chalakim = moladChalakim,
        )
    }

    /** The civil date whose daytime is of a molad's day. */
    private fun Molad.day(): LocalDate = if (isAtNight) date.dayOfNightAfter() else date

    // The sky and the arc.

    private fun arc(): Arc? =
        days.firstNotNullOfOrNull { day ->
            val netz = times.timeOf(Zman.SUNRISE, day)
            val shkiah = times.timeOf(Zman.SUNSET, day)
            val next = times.timeOf(Zman.SUNRISE, day.dayOfNightAfter())
            when {
                shkiah == null -> {
                    null
                }

                netz != null && now >= netz && now < shkiah -> {
                    arc(isNight = false, netz, shkiah, listOf(day))
                }

                next != null && now >= shkiah && now < next -> {
                    arc(
                        isNight = true,
                        shkiah,
                        next,
                        listOf(day, day.dayOfNightAfter()),
                    )
                }

                else -> {
                    null
                }
            }
        }

    private fun arc(
        isNight: Boolean,
        from: Instant,
        until: Instant,
        days: List<LocalDate>,
    ): Arc {
        val stretch = stretch(from, until)
        val zmanim = (zmanimOf(choices.tiles) + next.zman).distinct()
        val dots =
            days.flatMap { day -> zmanim.map { it to day } }.mapNotNull { (zman, day) ->
                times.timeOf(zman, day)?.takeIf { it > from && it < until }?.let {
                    ArcDot(stretch.placeOf(it), it <= now, zman == next.zman && day == next.date)
                }
            }
        return Arc(isNight, stretch, dots, moonAt(now))
    }

    private fun sky(arc: Arc?): Sky =
        when {
            arc != null && !arc.isNight -> {
                val (netz, shkiah) = arc.stretch
                when {
                    now < netz + LOW_SUN -> Sky.SUNRISE
                    now >= shkiah - LOW_SUN -> Sky.SUNSET
                    else -> Sky.DAY
                }
            }

            times.sun(date).kind == SunKind.NEVER_SETS -> {
                Sky.DAY
            }

            days.any { isBetween(times.timeOf(Zman.SUNSET, it) ?: middayOf(it), times.timeOf(Zman.NIGHTFALL, it)) } -> {
                Sky.DUSK
            }

            days.any {
                isBetween(
                    clock.morningOf(it, place, alos),
                    times.timeOf(Zman.SUNRISE, it) ?: middayOf(it),
                )
            } -> {
                Sky.DAWN
            }

            else -> {
                Sky.NIGHT
            }
        }

    private fun middayOf(date: LocalDate) = times.timeOf(LuachZman.MIDDAY, date)

    private fun isBetween(
        from: Instant?,
        until: Instant?,
    ) = from != null && until != null && now >= from && now < until

    // The tiles.

    /** The tiles of [facts] as they are [underNextZman]'s card on the banner, or under another. */
    private fun tiles(
        facts: List<Pair<PlacedTile, TileFact>>,
        underNextZman: Boolean,
    ): List<TodayTile> {
        val shown =
            facts.filterNot { (placed, fact) -> underNextZman && !placed.isPinned && fact.repeatsTheBanner() }
        val soonest =
            shown
                .mapNotNull { (_, fact) ->
                    (fact as? ZmanFact)?.takeIf { it.at != null && it.state == ZmanState.AHEAD }
                }.takeUnless { underNextZman }
                ?.minByOrNull { checkNotNull(it.at) }
        return shown.map { (placed, fact) -> TodayTile(placed, fact, isNext = fact === soonest) }
    }

    private fun TileFact.repeatsTheBanner() = this is ZmanFact && zman == next.zman && date == next.date

    /** The zmanim among [tiles] that are on. */
    private fun zmanimOf(tiles: List<PlacedTile>): List<DayZman> =
        tiles.map { it.tile }.filterIsInstance<DayZman>().filter(times::isOn)

    /** The user's own, or where the tiles have none, those they start with. */
    private fun zmanim(): List<ZmanFact> =
        zmanimOf(choices.tiles)
            .ifEmpty { zmanimOf(StartingToday.TILES) }
            .map(::factOf)
            .sortedWith(compareBy(nullsLast<Instant>()) { it.at })

    /** What [tile] shows; null for a zman that is off. */
    private fun factOf(tile: Tile): TileFact? =
        when (tile) {
            is DayZman -> {
                tile.takeIf(times::isOn)?.let(::factOf)
            }

            is Limud -> {
                DailyReading(day, tile, isOfAnotherDay = times.isOfAnotherDay(day.date))
            }

            Widget.NEXT_ZMAN -> {
                NextZman(next)
            }

            Widget.DAY_BAR -> {
                dayBar()
            }

            Widget.SUNRISE_TO_THE_SECOND -> {
                sunriseToTheSecond()
            }

            Widget.PARSHA -> {
                // While Shabbos is on it is that Shabbos's, though tzeis was before.
                (stillOn()?.day ?: day).run { ComingParsha(parsha ?: comingParsha) }
            }

            Widget.MOLAD -> {
                ComingMolad(
                    monthAfter(date).hebrewDate(),
                    day.comingMolad.announced(),
                )
            }

            Widget.KIDDUSH_LEVANA -> {
                comingKiddushLevana()
            }

            Widget.OMER -> {
                omer() ?: OmerToCome(firstOmer().eveningBefore())
            }
        } ?: noTime().takeIf { tile is Widget }

    private fun noTime() = NoTime(times.sun(date).kind)

    /** A zman of the day it is, or the next one there is of a zman that is not of every day. */
    private fun factOf(zman: DayZman): ZmanFact {
        val on =
            when {
                zman == LuachZman.MIDNIGHT && isNight -> evening
                zman.isOccasional -> comingOf(zman)
                else -> date
            }
        return times.fact(zman, on)
    }

    private fun comingOf(zman: DayZman): LocalDate =
        (0..OCCASIONAL_DAYS_AHEAD)
            .map(evening::plusDays)
            .firstOrNull { day -> times.timeOf(zman, day)?.let { it > now } == true } ?: date

    /** This month's until it is over, and then the next one's. */
    private fun comingKiddushLevana(): KiddushLevana? =
        listOf(date, monthAfter(date))
            .mapNotNull(::kiddushLevana)
            .firstOrNull { month -> month.span.until?.let { it > now } == true }

    /** The first netz that is still to come. */
    private fun sunriseToTheSecond(): SunriseToTheSecond? =
        listOf(date, date.dayOfNightAfter())
            .mapNotNull { times.sun(it).times.seenSunrise }
            .firstOrNull { it > now }
            ?.let { SunriseToTheSecond(it, isOfAnotherDay = times.isOfAnotherDay(it)) }

    /**
     * Krias Shema from the user's misheyakir, or netz without one (Orach Chaim 58:1), the morning's tefillah from netz
     * (89:1), and mincha from mincha gedolah to shkiah (233:1): of today, or once shkiah has passed, of the next day.
     */
    private fun dayBar(): DayBar? {
        val day = if (isOver(Zman.SUNSET)) date.dayOfNightAfter() else date

        fun at(zman: DayZman) = times.timeOf(zman, day)
        val netz = at(Zman.SUNRISE)
        val windows =
            listOf(
                Triple(DayTefillah.SHEMA, at(LuachZman.MISHEYAKIR) ?: netz, at(LuachZman.LATEST_SHEMA)),
                Triple(DayTefillah.SHACHARIS, netz, at(LuachZman.LATEST_SHACHARIS)),
                Triple(DayTefillah.MINCHA, at(LuachZman.MINCHA_GEDOLAH), at(Zman.SUNSET)),
            ).mapNotNull { (tefillah, from, until) ->
                if (from == null || until == null || from >= until) null else Triple(tefillah, from, until)
            }
        if (windows.isEmpty()) return null
        val whole = stretch(windows.minOf { it.second }, windows.maxOf { it.third })
        return DayBar(
            windows.map { (tefillah, start, end) ->
                DayWindow(tefillah, start, end, whole.placeOf(start), whole.placeOf(end))
            },
            whole,
            isOfAnotherDay = times.isOfAnotherDay(whole.from),
        )
    }

    private companion object {
        /** Chanukah leads from this long before the candles are lit (the owner, 27 December 2026). */
        val CHANUKAH_LEADS_BEFORE = 1.hours

        /** How long after netz and before shkiah the sky has the low sun's colors. */
        val LOW_SUN = 1.hours

        /** The days Vesein Tal Umatar stays up until it was seen (the owner, 27 December 2026). */
        const val VESEIN_TAL_UMATAR_DAYS = 3

        const val OMER_BEGINS = 16

        /** As a molad is announced, its night is from 6 PM and its day from 6 AM. */
        const val MOLAD_NIGHT_HOUR = 18
        const val MOLAD_DAY_HOUR = 6

        /** From Motzei Shabbos to the end of the next one, when a Yom Tov of two days follows it. */
        const val OCCASIONAL_DAYS_AHEAD = 9
    }
}
