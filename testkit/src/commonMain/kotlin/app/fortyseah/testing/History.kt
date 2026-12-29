package app.fortyseah.testing

import app.fortyseah.data.LocalStore
import app.fortyseah.data.ShailahKind
import app.fortyseah.engine.Engine
import app.fortyseah.engine.facts.Occasion
import app.fortyseah.engine.facts.Snapshot
import app.fortyseah.engine.facts.TodayView
import app.fortyseah.engine.rules.BedikahPlan
import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.engine.rules.Entry
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.FlagKind
import app.fortyseah.engine.rules.HalachicSettings
import app.fortyseah.engine.rules.KavuaKind
import app.fortyseah.engine.rules.KavuaUprooting
import app.fortyseah.engine.rules.PresetId
import app.fortyseah.engine.rules.Presets
import app.fortyseah.engine.rules.RAV_EACH_TIME
import app.fortyseah.engine.rules.RavQuestion
import app.fortyseah.engine.rules.Reason
import app.fortyseah.engine.rules.SeparationRules
import app.fortyseah.engine.rules.SettingsCodec
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.rules.Status
import app.fortyseah.engine.rules.Timeline
import app.fortyseah.engine.rules.VesesOnah
import app.fortyseah.engine.rules.VestosRules
import app.fortyseah.places.Place
import app.fortyseah.zmanim.HalachicClock
import app.fortyseah.zmanim.TimeRules
import app.fortyseah.zmanim.TwilightRule
import app.fortyseah.zmanim.instantIn
import app.fortyseah.zmanim.monthLength
import app.fortyseah.zmanim.plusDays
import app.fortyseah.zmanim.plusHebrewMonths
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewLocalDate
import io.github.kdroidfilter.kosherkotlin.hebrewcalendar.HebrewMonth
import kotlinx.datetime.LocalDate
import kotlinx.datetime.atTime
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Builds a list of entries for a test, one line per entry, in local time at [place]. */
class History(
    val place: Place = TestPlaces.brooklyn,
) {
    val entries = mutableListOf<Entry>()

    fun at(localDateTime: String): Instant = place.at(localDateTime)

    fun add(
        type: EntryType,
        localDateTime: String,
        outcome: ShailahOutcome = ShailahOutcome.PENDING,
        countsForVestos: Boolean = true,
        aboutBedikah: Boolean = false,
        aboutSpotting: Boolean = false,
    ): Entry = add(type, at(localDateTime), outcome, countsForVestos, aboutBedikah, aboutSpotting)

    /** An entry at [at], recorded [where] she was: by default this history's place. */
    fun add(
        type: EntryType,
        at: Instant,
        outcome: ShailahOutcome = ShailahOutcome.PENDING,
        countsForVestos: Boolean = true,
        aboutBedikah: Boolean = false,
        aboutSpotting: Boolean = false,
        where: Place = place,
    ): Entry {
        val entry =
            Entry(
                "${type.name.lowercase()}-${entries.size + 1}",
                type,
                at,
                where,
                outcome = outcome,
                countsForVestos = countsForVestos,
                aboutBedikah = aboutBedikah,
                aboutSpotting = aboutSpotting,
            )
        entries += entry
        return entry
    }

    fun sighting(
        t: String,
        countsForVestos: Boolean = true,
    ) = add(EntryType.SIGHTING, t, countsForVestos = countsForVestos)

    /** A sighting [minutes] after sunset on [date], at [place]. */
    fun sightingAfterSunset(
        date: LocalDate,
        minutes: Int,
    ) = add(EntryType.SIGHTING, sunset(date, place) + minutes.minutes)

    /** Sightings at the same local time on each of [dates] ("2027-01-03"). */
    fun sightings(
        time: String,
        vararg dates: String,
    ) = sightings(time, dates.map(LocalDate::parse))

    fun sightings(
        time: String,
        dates: List<LocalDate>,
    ) = dates.forEach { sighting("${it}T$time") }

    fun hefsek(t: String) = add(EntryType.HEFSEK, t)

    fun bedikah(t: String) = add(EntryType.BEDIKAH, t)

    /** Blood found on a bedikah: a shailah about it, answered niddah. */
    fun bloodOnBedikah(t: String) = add(EntryType.SHAILAH, t, ShailahOutcome.NIDDAH, aboutBedikah = true)

    /** A spot or a stain: a shailah about it, waiting for its answer unless given one. */
    fun spotting(
        t: String,
        outcome: ShailahOutcome = ShailahOutcome.PENDING,
    ) = add(EntryType.SHAILAH, t, outcome, aboutSpotting = true)

    fun mikvah(t: String) = add(EntryType.MIKVAH, t)

    fun shailah(
        t: String,
        outcome: ShailahOutcome = ShailahOutcome.PENDING,
    ) = add(EntryType.SHAILAH, t, outcome)

    /** A whole cycle: sighting, hefsek on the earliest day at 13:00, mikvah on the night after day 7. */
    fun cycle(sightingAt: String) {
        sighting(sightingAt)
        val c = timeline(sightingAt.take(10), sightingAt.take(10)).cycles.last()
        hefsek("${c.earliestHefsekDate}T13:00")
        val after = timeline("${c.earliestHefsekDate}", "${c.earliestHefsekDate}").cycles.last()
        mikvah("${after.sevenDays.last()}T23:30")
    }

    /** The timeline from [from] to [to], worked out [where] she is now: by default this history's place. */
    fun timeline(
        settings: HalachicSettings = Presets.of(PresetId.CHASSIDISH),
        from: LocalDate,
        to: LocalDate,
        where: Place = place,
    ): Timeline = Engine.computeTimeline(entries, settings, where, from, to)

    fun timeline(
        from: String,
        to: String,
        settings: HalachicSettings = Presets.of(PresetId.CHASSIDISH),
    ): Timeline = timeline(settings, LocalDate.parse(from), LocalDate.parse(to))

    fun status(
        now: String,
        settings: HalachicSettings = Presets.of(PresetId.CHASSIDISH),
    ): Status = status(at(now), settings)

    fun status(
        now: Instant,
        settings: HalachicSettings = Presets.of(PresetId.CHASSIDISH),
    ): Status = Engine.status(entries, settings, place, now)

    /** What Today shows at [now], a local time in its place. */
    fun todayView(
        now: String,
        settings: HalachicSettings = Presets.of(PresetId.CHASSIDISH),
    ): TodayView = snapshot(at(now), settings).today.view

    /** The engine's snapshot at [now], worked out [where] she is then. */
    fun snapshot(
        now: Instant,
        settings: HalachicSettings = Presets.of(PresetId.CHASSIDISH),
        where: Place = place,
    ): Snapshot = Engine.snapshot(entries, settings, where, now)
}

/** Saves [history] in this store as she would enter it: the type, time and place of each entry, and a shailah's own. */
fun LocalStore.add(history: History) =
    history.entries.forEach {
        require(it.countsForVestos) { "add() saves no sighting that counts for no vest" }
        val kind =
            when {
                it.aboutBedikah -> ShailahKind.BEDIKAH
                it.aboutSpotting -> ShailahKind.SPOTTING
                else -> null
            }
        entries.add(it.type, it.at, it.place, kind = kind, outcome = it.outcome)
    }

/** The synthetic sample, in Brooklyn by default: a sighting on Sunday 2026-11-29 at 10 AM, by day. */
fun sampleSighting(place: Place = TestPlaces.brooklyn) = History(place).apply { sighting("2026-11-29T10:00") }

/** The sample sighting and a hefsek, by default on Thursday Dec 3 at 3 PM. */
fun sampleSeparation(
    hefsekAt: String = "2026-12-03T15:00",
    place: Place = TestPlaces.brooklyn,
) = sampleSighting(place).apply { hefsek(hefsekAt) }

/** Synthetic: a period by day, at 10 AM, on each of [dates]. */
fun byDay(dates: List<LocalDate>) = History().apply { sightings("10:00", dates) }

fun byDay(vararg dates: LocalDate) = byDay(dates.toList())

/** Synthetic: a mikvah due on [night], after a sighting twelve days before it and a hefsek seven, at [place]. */
fun mikvahDue(
    night: LocalDate,
    place: Place = TestPlaces.brooklyn,
) = History(place).apply {
    sighting("${night.plusDays(-12)}T10:00")
    hefsek("${night.plusDays(-7)}T15:00")
}

/** Synthetic: a hefsek on 8 January 2027, day 1 the 9th and day 7 the 15th, with bedikos on the [checked] days. */
fun sevenDaysCheckedOn(
    vararg checked: String,
    hefsekAt: String = "15:00",
) = History().apply {
    sighting("2027-01-03T10:00")
    hefsek("2027-01-08T$hefsekAt")
    checked.forEach { bedikah("${it}T09:00") }
}

/** Synthetic: blood on a bedikah on each of [dates] at [time], each followed by its hefsek and mikvah. */
fun findings(
    dates: List<LocalDate>,
    time: String = "10:00",
) = History().apply {
    dates.forEach {
        bloodOnBedikah("${it}T$time")
        hefsek("${it.plusDays(5)}T13:00")
        mikvah("${it.plusDays(12)}T23:30")
    }
}

/** The 10th of [months] months in a row from Shevat 5787, a leap year: 18 January 2027 and on. */
fun tenthsFromShevat(months: Int): List<LocalDate> = List(months) { LocalDate(2027, 1, 18).plusHebrewMonths(it) }

/** Synthetic: both bedikos on every day of the seven, lechatchilah (SA YD 196:4). */
val EVERY_BEDIKAH = BedikahPlan(BedikahPlan.DAYS.associateWith { BedikahTime.entries.toSet() })

/** The Chassidish preset for a woman reminded of [EVERY_BEDIKAH]. */
val REMINDED = Presets.of(PresetId.CHASSIDISH).copy(bedikos = EVERY_BEDIKAH)

/** Synthetic: days 1, 4 and 7 at [time], as a rav may tell a woman with sensitive skin (ADR 0088). */
fun days147(time: BedikahTime = BedikahTime.MORNING) = BedikahPlan(listOf(1, 4, 7).associateWith { setOf(time) })

/**
 * Synthetic: day 7 is Sunday 2027-10-10, the eve of Yom Kippur 5788, so mikvah night is postponed to Monday the 11th
 * (Code of Jewish Family Purity, p. 49).
 */
fun postponedSeparation() = mikvahDue(LocalDate(2027, 10, 10))

/**
 * Synthetic: Fairbanks in June 2026, where the sun sets at about 12:45 AM. The hefsek is on Monday the 15th, so the
 * seven days run from Tuesday the 16th to Monday the 22nd, whose nightfall is at about 2 AM.
 */
fun lateSunsetSeparation() =
    History(TestPlaces.fairbanks).apply {
        sighting("2026-06-10T10:00")
        hefsek("2026-06-15T23:00")
    }

/** The sample separation, then mikvah on Thursday Dec 10 at 8 PM. */
fun sampleCycle() = sampleSeparation().apply { mikvah("2026-12-10T20:00") }

/** [hour]:[minute] on this date at [place]. */
fun LocalDate.at(
    hour: Int,
    minute: Int = 0,
    place: Place = TestPlaces.brooklyn,
): Instant = atTime(hour, minute).instantIn(place.timeZone)

/** When the one mikvah night of the two weeks from [now] begins, by this store's entries with [settings] at [place]. */
fun LocalStore.mikvahNightStart(
    settings: HalachicSettings,
    place: Place,
    now: Instant,
): Instant =
    Engine
        .snapshot(entries.forEngine(), settings, place, now)
        .occasions(days = 14)
        .filterIsInstance<Occasion.Mikvah>()
        .single()
        .at

/** A clock by the starting rules, for a test that works a time or a date out itself. */
val startingClock = HalachicClock()

/** A clock with the Chassidish preset's times, for a test that works one out itself. */
val chassidishClock = HalachicClock(Presets.of(PresetId.CHASSIDISH).time)

/** A clock with the Chabad preset's times: nightfall at 6°, Shabbos ending at 8.5° and dawn at 16.9°. */
val chabadClock = HalachicClock(Presets.of(PresetId.CHABAD).time)

/** A clock with nightfall at 8.5°. */
val degreesClock = HalachicClock(TimeRules(nightfall = TwilightRule.DegreesBelowHorizon(8.5)))

/** When the Shabbos or Yom Tov whose daytime is [date] ends at [place]. */
fun HalachicClock.restEnd(
    date: LocalDate,
    place: Place = TestPlaces.brooklyn,
): Instant = restWindows(date, date, place).single().end

/** The Shabbos and Yom Tov occasions of the next [days]. */
fun Snapshot.rests(days: Int = 7): List<Occasion.Rest> = occasions(days).filterIsInstance<Occasion.Rest>()

/** Sunset on [date] at [place], to the second; the app's screens say it to the minute. */
fun sunset(
    date: LocalDate,
    place: Place = TestPlaces.brooklyn,
): Instant = startingClock.boundaries(date, place).sunset

/** Nightfall of the evening of [date] at [place], 72 minutes after sunset, by [chassidishClock]. */
fun nightfall(
    date: LocalDate,
    place: Place = TestPlaces.brooklyn,
): Instant = chassidishClock.boundaries(date, place).nightfall

/** The mikvah of [night] entered before it, which the app saves at its nightfall. */
fun History.mikvahAhead(night: LocalDate) = apply { add(EntryType.MIKVAH, nightfall(night)) }

/** The civil date whose daytime is day [day] of [month] in the Hebrew [year]. */
fun hebrewDay(
    year: Int,
    month: HebrewMonth,
    day: Int,
): LocalDate = HebrewLocalDate(year, month, day).toLocalDateGregorian()

/** The first civil date from [from] on whose daytime is day [day] of a Hebrew month. */
fun hebrewDay(
    day: Int,
    from: LocalDate,
): LocalDate {
    var d = from
    while (startingClock.hebrewDate(d).dayOfMonth != day) d = d.plusDays(1)
    return d
}

/** The first 30th of a Hebrew month from [from] on that is followed by a month of 29 days. */
fun thirtiethBeforeAShortMonth(from: LocalDate): LocalDate {
    var d = hebrewDay(30, from)
    while (startingClock.hebrewDate(d.plusDays(1)).monthLength == 30) d = hebrewDay(30, d.plusDays(1))
    return d
}

/** Custom settings: [base], Chassidish unless given, with the vestos rules changed by [change]. */
fun customVestos(
    base: PresetId = PresetId.UNSTORED,
    change: (VestosRules) -> VestosRules,
): HalachicSettings = Presets.custom(base).let { it.copy(vestos = change(it.vestos)) }

/** The rules of these settings that [other]'s have another value for, by key, as they are stored. */
fun HalachicSettings.rulesUnlike(other: HalachicSettings): Map<String, String> {
    val theirs = SettingsCodec.encode(other)
    return (SettingsCodec.encode(this) - SettingsCodec.PRESET - SettingsCodec.BASE)
        .filter { (key, value) -> theirs[key] != value }
}

/** These settings with a vest kavua uprooted by its onahs passing alone, with no bedikah in them. */
fun HalachicSettings.uprootedByPasses(): HalachicSettings =
    copy(vestos = vestos.copy(kavuaUprooting = KavuaUprooting.BY_ITSELF))

/** Custom settings: [base], Chassidish unless given, with the separation rules changed by [change]. */
fun customSeparation(
    base: PresetId = PresetId.UNSTORED,
    change: (SeparationRules) -> SeparationRules,
): HalachicSettings = Presets.custom(base).let { it.copy(separation = change(it.separation)) }

/** [settings] for a woman whose rav is asked [question] each time (ADR 0087), whose rule may have a stricter side. */
fun askedEachTime(
    question: RavQuestion,
    settings: HalachicSettings,
): HalachicSettings = SettingsCodec.withRavAnswers(settings, mapOf(question to RAV_EACH_TIME))

/** [preset] with [question] asked each time. */
fun askedEachTime(
    question: RavQuestion,
    preset: PresetId = PresetId.CHASSIDISH,
): HalachicSettings = askedEachTime(question, Presets.of(preset))

/** Onah slots as readable strings, such as "night of 2027-01-31" or "day of 2027-02-01". */
fun Timeline.slots(): List<String> = onahs.map { it.slot.toString() }

fun Timeline.onah(slot: String): VesesOnah? = onahs.firstOrNull { it.slot.toString() == slot }

/** A vest kavua's kind as the golden fixtures name it. */
val KavuaKind.key: String
    get() =
        when (this) {
            KavuaKind.HAFLAGAH -> "haflagah"
            KavuaKind.EQUAL_ONAHS -> "equal-onahs"
            KavuaKind.YOM_HACHODESH -> "hachodesh"
            KavuaKind.ROSH_CHODESH -> "rosh-chodesh"
            KavuaKind.DAY_OF_WEEK -> "weekday"
            KavuaKind.SIRUG -> "sirug"
            KavuaKind.DILUG_HAFLAGAH -> "dilug-haflagah"
            KavuaKind.DILUG_YOM_HACHODESH -> "dilug-hachodesh"
        }

/** A short code for a reason, as the golden fixtures write it: "beinonis30", "haflagah26", "or-zarua" and so on. */
fun Reason.code(): String =
    when (this) {
        is Reason.OnahBeinonis -> {
            "beinonis$day"
        }

        is Reason.Haflagah -> {
            "haflagah$interval" + if (inOnahs) "-onahs" else ""
        }

        is Reason.YomHachodesh -> {
            when {
                carried -> "hachodesh-carried"
                movedFromMissingDay -> "hachodesh-moved"
                else -> "hachodesh"
            }
        }

        is Reason.Kavua -> {
            "kavua-${pattern.kind.key}" +
                when (pattern.kind) {
                    KavuaKind.HAFLAGAH -> "${pattern.value}" + if (pattern.inOnahs) "-onahs" else ""
                    KavuaKind.YOM_HACHODESH -> "${pattern.value}"
                    else -> ""
                }
        }

        is Reason.OrZarua -> {
            "or-zarua"
        }

        is Reason.BedikahOnah -> {
            "bedikah-onah"
        }

        is Reason.FromEntry -> {
            type.name.lowercase()
        }

        is Reason.SevenDaysEnded -> {
            "seven-days-ended"
        }

        Reason.NoEntries -> {
            "no-entries"
        }
    }

fun VesesOnah.kinds(): List<String> = reasons.map { it.code() }

/** The onahs kept for a vest of their own, leaving out those kept only before a vest. */
fun Timeline.vestSlots(): List<String> =
    onahs.filter { onah -> onah.reasons.any { it !is Reason.Before } }.map { it.slot.toString() }

/** The kinds of the flags, in time order. */
fun Timeline.flagKinds(): List<FlagKind> = flags.map { it.kind }

/** The calendar date whose evening the last cycle's mikvah night begins on. */
fun Timeline.mikvahNightDate(): LocalDate? = cycles.lastOrNull()?.mikvahNightDate

/** The reason codes on [slot], none when no onah is kept there. */
fun Timeline.kinds(slot: String): List<String> = onah(slot)?.kinds().orEmpty()
