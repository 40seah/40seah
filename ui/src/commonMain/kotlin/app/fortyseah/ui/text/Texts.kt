package app.fortyseah.ui.text

import androidx.compose.runtime.Composable
import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.ShailahKind
import app.fortyseah.data.StoredEntry
import app.fortyseah.data.slot
import app.fortyseah.design.res.motzei_shabbos
import app.fortyseah.design.res.night_of
import app.fortyseah.design.res.tonight
import app.fortyseah.design.res.two_parts
import app.fortyseah.design.text.dateLineText
import app.fortyseah.design.text.dateTimeText
import app.fortyseah.design.text.dayMonthText
import app.fortyseah.design.text.nightDateText
import app.fortyseah.design.text.nightText
import app.fortyseah.design.text.shortDateText
import app.fortyseah.design.text.timeText
import app.fortyseah.design.text.weekdayText
import app.fortyseah.design.text.weekdayTimeText
import app.fortyseah.engine.facts.Caution
import app.fortyseah.engine.facts.DayName
import app.fortyseah.engine.facts.MikvahNights
import app.fortyseah.engine.facts.OnahDetail
import app.fortyseah.engine.facts.OnahReason
import app.fortyseah.engine.facts.StatusLine
import app.fortyseah.engine.facts.WhyLine
import app.fortyseah.engine.rules.BedikahTime
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.KavuaKind
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.places.Place
import app.fortyseah.ui.model.BedikahTick
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.answer_ask_rav
import app.fortyseah.ui.res.answer_niddah
import app.fortyseah.ui.res.answer_ok
import app.fortyseah.ui.res.answer_waiting
import app.fortyseah.ui.res.entry_last_night
import app.fortyseah.ui.res.entry_today
import app.fortyseah.ui.res.kavua_day_and_night
import app.fortyseah.ui.res.kavua_dilug_hachodesh
import app.fortyseah.ui.res.kavua_dilug_haflagah
import app.fortyseah.ui.res.kavua_dilug_haflagah_onahs
import app.fortyseah.ui.res.kavua_hachodesh
import app.fortyseah.ui.res.kavua_haflagah
import app.fortyseah.ui.res.kavua_haflagah_onahs
import app.fortyseah.ui.res.kavua_line
import app.fortyseah.ui.res.kavua_rosh_chodesh
import app.fortyseah.ui.res.kavua_sirug
import app.fortyseah.ui.res.kavua_weekday
import app.fortyseah.ui.res.motzei_yom_tov
import app.fortyseah.ui.res.onah_bedikah_alone
import app.fortyseah.ui.res.onah_when_day
import app.fortyseah.ui.res.option_lechumra
import app.fortyseah.ui.res.shailah_kind_bedikah
import app.fortyseah.ui.res.shailah_kind_other
import app.fortyseah.ui.res.shailah_kind_spotting
import app.fortyseah.ui.res.slot_after_onah
import app.fortyseah.ui.res.slot_before_mikvah
import app.fortyseah.ui.res.slot_before_sunset
import app.fortyseah.ui.res.slot_in_onah
import app.fortyseah.ui.res.slot_morning
import app.fortyseah.ui.res.status_after_nightfall
import app.fortyseah.ui.res.status_awaiting_hefsek
import app.fortyseah.ui.res.status_bedikah_best_on
import app.fortyseah.ui.res.status_bedikah_counted_as_missed
import app.fortyseah.ui.res.status_bedikah_first
import app.fortyseah.ui.res.status_bedikah_missing
import app.fortyseah.ui.res.status_bedikah_missing_asked
import app.fortyseah.ui.res.status_bedikah_needed
import app.fortyseah.ui.res.status_bedikah_not_in_time
import app.fortyseah.ui.res.status_before_mikvah
import app.fortyseah.ui.res.status_check_before_mikvah
import app.fortyseah.ui.res.status_day_of_seven
import app.fortyseah.ui.res.status_day_onah
import app.fortyseah.ui.res.status_earliest_hefsek
import app.fortyseah.ui.res.status_for_rav
import app.fortyseah.ui.res.status_hefsek_by
import app.fortyseah.ui.res.status_hefsek_today
import app.fortyseah.ui.res.status_kavua_suggested
import app.fortyseah.ui.res.status_mikvah_entered
import app.fortyseah.ui.res.status_mikvah_night
import app.fortyseah.ui.res.status_mikvah_tonight
import app.fortyseah.ui.res.status_next_hefsek
import app.fortyseah.ui.res.status_next_onah
import app.fortyseah.ui.res.status_next_onah_today
import app.fortyseah.ui.res.status_next_onah_tonight
import app.fortyseah.ui.res.status_night_onah
import app.fortyseah.ui.res.status_onah_times
import app.fortyseah.ui.res.status_onah_times_reason
import app.fortyseah.ui.res.status_prepare_after_shabbos
import app.fortyseah.ui.res.status_prepare_after_yomtov
import app.fortyseah.ui.res.status_prepare_second_night
import app.fortyseah.ui.res.status_prepare_shabbos
import app.fortyseah.ui.res.status_prepare_yomtov
import app.fortyseah.ui.res.status_separated_day
import app.fortyseah.ui.res.status_seven_days_begin
import app.fortyseah.ui.res.status_shailah_pending
import app.fortyseah.ui.res.status_vestos_paused_birth
import app.fortyseah.ui.res.status_vestos_paused_pregnancy
import app.fortyseah.ui.res.type_bedikah
import app.fortyseah.ui.res.type_birth
import app.fortyseah.ui.res.type_hefsek
import app.fortyseah.ui.res.type_mikvah
import app.fortyseah.ui.res.type_miscarriage
import app.fortyseah.ui.res.type_missed_bedikah
import app.fortyseah.ui.res.type_pregnancy
import app.fortyseah.ui.res.type_shailah
import app.fortyseah.ui.res.type_sighting
import app.fortyseah.ui.res.type_stopped_nursing
import app.fortyseah.ui.res.why_bedikah_onah
import app.fortyseah.ui.res.why_earlier_entry
import app.fortyseah.ui.res.why_haflagah
import app.fortyseah.ui.res.why_haflagah_onahs
import app.fortyseah.ui.res.why_kavua
import app.fortyseah.ui.res.why_kavua_date
import app.fortyseah.ui.res.why_kavua_date_findings
import app.fortyseah.ui.res.why_kavua_interval
import app.fortyseah.ui.res.why_kavua_interval_findings
import app.fortyseah.ui.res.why_kavua_interval_onahs
import app.fortyseah.ui.res.why_kavua_interval_onahs_findings
import app.fortyseah.ui.res.why_onah_beinonis
import app.fortyseah.ui.res.why_or_zarua
import app.fortyseah.ui.res.why_yom_hachodesh
import app.fortyseah.ui.res.why_yom_hachodesh_carried
import app.fortyseah.ui.res.why_yom_hachodesh_moved
import app.fortyseah.ui.res.yomtov
import app.fortyseah.ui.settings.textNamed
import app.fortyseah.zmanim.Onah
import app.fortyseah.zmanim.ui.place.placeLabel
import app.fortyseah.zmanim.ui.res.shabbos
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant
import app.fortyseah.design.res.Res as DesignRes
import app.fortyseah.zmanim.ui.res.Res as ZmanimRes

@Composable
fun typeName(type: EntryType): String = stringResource(typeNameResource(type))

fun typeNameResource(type: EntryType): StringResource =
    when (type) {
        EntryType.SIGHTING -> Res.string.type_sighting
        EntryType.HEFSEK -> Res.string.type_hefsek
        EntryType.MIKVAH -> Res.string.type_mikvah
        EntryType.SHAILAH -> Res.string.type_shailah
        EntryType.BEDIKAH -> Res.string.type_bedikah
        EntryType.PREGNANCY -> Res.string.type_pregnancy
        EntryType.BIRTH -> Res.string.type_birth
        EntryType.MISCARRIAGE -> Res.string.type_miscarriage
        EntryType.STOPPED_NURSING -> Res.string.type_stopped_nursing
        EntryType.MISSED_BEDIKAH -> Res.string.type_missed_bedikah
    }

/** What a shailah is about: "Spotting". */
@Composable
fun kindName(kind: ShailahKind): String =
    stringResource(
        when (kind) {
            ShailahKind.SPOTTING -> Res.string.shailah_kind_spotting
            ShailahKind.BEDIKAH -> Res.string.shailah_kind_bedikah
            ShailahKind.OTHER -> Res.string.shailah_kind_other
        },
    )

/** A bedikah's name: "Morning", "Before sunset", "After onah" or "Before the mikvah". */
@Composable
fun slotName(slot: BedikahSlot): String =
    stringResource(
        when (slot) {
            BedikahSlot.AfterOnah -> Res.string.slot_after_onah
            BedikahSlot.BeforeMikvah -> Res.string.slot_before_mikvah
            BedikahTime.BEFORE_SUNSET.slot -> Res.string.slot_before_sunset
            is BedikahSlot.OfDay -> Res.string.slot_morning
        },
    )

/** The name of the bedikah a tick is for: its slot's, or "During onah". */
@Composable
fun slotName(tick: BedikahTick): String =
    if (tick.inOnah) stringResource(Res.string.slot_in_onah) else slotName(tick.slot)

/** A shailah's answer as a choice: "Ask rav", "OK" or "Niddah". */
@Composable
fun answerName(outcome: ShailahOutcome): String =
    stringResource(
        when (outcome) {
            ShailahOutcome.PENDING -> Res.string.answer_ask_rav
            ShailahOutcome.CONTINUE -> Res.string.answer_ok
            ShailahOutcome.NIDDAH -> Res.string.answer_niddah
        },
    )

/** A shailah's state on a line of its own: "Waiting for the rav’s answer", "OK" or "Niddah". */
@Composable
fun answerState(outcome: ShailahOutcome): String =
    if (outcome == ShailahOutcome.PENDING) stringResource(Res.string.answer_waiting) else answerName(outcome)

/** What a shailah is about, with its answer or that it [waits] for one: "Bedikah · Niddah". Null for any other entry. */
@Composable
internal fun shailahState(
    entry: StoredEntry,
    waits: Boolean,
): String? {
    if (entry.type != EntryType.SHAILAH) return null
    val outcome = entry.shailahOutcome
    return listOfNotNull(
        entry.shailahKind?.let { kindName(it) },
        if (waits || outcome != ShailahOutcome.PENDING) answerState(outcome) else null,
    ).takeIf { it.isNotEmpty() }?.let { dateLineText(it) }
}

/**
 * [text] with the city its time or day is for: "4:29 PM · Brooklyn, NY", or its coordinates when it has no name and is
 * not the [current] place. On screen only, never in a notification.
 */
@Composable
fun textInPlace(
    text: String,
    place: Place,
    current: Place? = null,
): String = dateLineText(text, placeLabel(place, current))

/** When an [entry] of [day] is: its date and time, a mikvah's night, or its day alone where it has no time to show. */
@Composable
fun entryDateText(
    entry: StoredEntry,
    day: LocalDate,
): String =
    when {
        entry.type.hasTime -> dateTimeText(entry.at, entry.place.timeZone)
        entry.type == EntryType.MIKVAH -> nightDateText(day)
        else -> shortDateText(day)
    }

/** Whether [this] line says a time, a day or a night, which depends on the city. */
private val StatusLine.namesCity: Boolean
    get() =
        when (this) {
            is StatusLine.EarliestHefsek,
            StatusLine.HefsekToday,
            is StatusLine.NextHefsek,
            is StatusLine.HefsekBy,
            StatusLine.SevenDaysBegin,
            is StatusLine.MikvahNight,
            StatusLine.MikvahTonight,
            is StatusLine.AfterNightfall,
            is StatusLine.MikvahEntered,
            is StatusLine.OnahTimes,
            is StatusLine.NextOnahToday,
            is StatusLine.NextOnah,
            is StatusLine.PrepareMikvah,
            -> true

            is StatusLine.Separated,
            StatusLine.AwaitingHefsek,
            is StatusLine.DayOfSeven,
            StatusLine.BeforeMikvah,
            is StatusLine.OnahNow,
            is StatusLine.ShailahPending,
            is StatusLine.PredictionsPaused,
            StatusLine.BedikahNeeded,
            StatusLine.BedikahFirst,
            is StatusLine.BedikahBestOn,
            is StatusLine.BedikahMissing,
            StatusLine.KavuaSuggested,
            is StatusLine.Cautioned,
            -> false
        }

/** One status line in the user's language, its times worked out for [place]. On screen only: it may name a city. */
@Composable
fun statusText(
    line: StatusLine,
    place: Place,
): String {
    val text = statusText(line, place.timeZone)
    return if (line.namesCity) textInPlace(text, place, current = place) else text
}

/** A status line on Today, which names no city: with location on she is there, with it off a line under it says. */
@Composable
fun statusText(
    line: StatusLine,
    tz: TimeZone,
): String =
    when (line) {
        is StatusLine.Separated -> {
            stringResource(Res.string.status_separated_day, line.day.toString())
        }

        is StatusLine.EarliestHefsek -> {
            stringResource(Res.string.status_earliest_hefsek, shortDateText(line.date))
        }

        StatusLine.AwaitingHefsek -> {
            stringResource(Res.string.status_awaiting_hefsek)
        }

        is StatusLine.NextHefsek -> {
            stringResource(Res.string.status_next_hefsek, shortDateText(line.date), timeText(line.deadline, tz))
        }

        StatusLine.HefsekToday -> {
            stringResource(Res.string.status_hefsek_today)
        }

        is StatusLine.HefsekBy -> {
            stringResource(Res.string.status_hefsek_by, timeText(line.deadline, tz))
        }

        StatusLine.SevenDaysBegin -> {
            stringResource(Res.string.status_seven_days_begin)
        }

        is StatusLine.DayOfSeven -> {
            stringResource(Res.string.status_day_of_seven, line.day.toString())
        }

        is StatusLine.MikvahNight -> {
            stringResource(Res.string.status_mikvah_night, shortDateText(line.date))
        }

        StatusLine.MikvahTonight -> {
            stringResource(Res.string.status_mikvah_tonight)
        }

        is StatusLine.AfterNightfall -> {
            stringResource(Res.string.status_after_nightfall, timeText(line.at, tz))
        }

        is StatusLine.MikvahEntered -> {
            stringResource(Res.string.status_mikvah_entered, timeText(line.at, tz))
        }

        StatusLine.BeforeMikvah -> {
            stringResource(Res.string.status_before_mikvah)
        }

        is StatusLine.OnahNow -> {
            onahName(line.onah)
        }

        is StatusLine.OnahTimes -> {
            val start = timeText(line.start, tz)
            val end = timeText(line.end, tz)
            val reason = line.reason
            if (reason == null) {
                stringResource(Res.string.status_onah_times, start, end)
            } else {
                stringResource(Res.string.status_onah_times_reason, start, end, stringResource(reason.text))
            }
        }

        is StatusLine.NextOnahToday -> {
            stringResource(
                if (line.onah == Onah.NIGHT) Res.string.status_next_onah_tonight else Res.string.status_next_onah_today,
                timeText(line.start, tz),
            )
        }

        is StatusLine.NextOnah -> {
            stringResource(Res.string.status_next_onah, onahOf(line.date, line.onah))
        }

        is StatusLine.ShailahPending -> {
            stringResource(Res.string.status_shailah_pending, dayMonthText(line.date))
        }

        is StatusLine.PredictionsPaused -> {
            stringResource(
                if (line.by == EntryType.PREGNANCY) {
                    Res.string.status_vestos_paused_pregnancy
                } else {
                    Res.string.status_vestos_paused_birth
                },
            )
        }

        StatusLine.BedikahNeeded -> {
            stringResource(Res.string.status_bedikah_needed)
        }

        StatusLine.BedikahFirst -> {
            stringResource(Res.string.status_bedikah_first)
        }

        is StatusLine.BedikahBestOn -> {
            stringResource(Res.string.status_bedikah_best_on, shortDateText(line.date))
        }

        StatusLine.KavuaSuggested -> {
            stringResource(Res.string.status_kavua_suggested)
        }

        is StatusLine.PrepareMikvah -> {
            val p = line.preparation
            stringResource(
                when {
                    p.thatNight -> Res.string.status_prepare_second_night
                    p.after && p.yomTov -> Res.string.status_prepare_after_yomtov
                    p.after -> Res.string.status_prepare_after_shabbos
                    p.yomTov -> Res.string.status_prepare_yomtov
                    else -> Res.string.status_prepare_shabbos
                },
            )
        }

        is StatusLine.BedikahMissing -> {
            val missing = line.missing
            val text =
                when {
                    missing.countedAsMissed -> Res.string.status_bedikah_counted_as_missed
                    missing.recorded -> Res.string.status_bedikah_not_in_time
                    missing.asked -> Res.string.status_bedikah_missing_asked
                    else -> Res.string.status_bedikah_missing
                }
            val said = stringResource(text, missing.day)
            when {
                missing.checkFirst -> stringResource(Res.string.status_check_before_mikvah, said)
                missing.forRav -> stringResource(Res.string.status_for_rav, said)
                else -> said
            }
        }

        is StatusLine.Cautioned -> {
            stringResource(line.caution.text)
        }
    }

/** A kavua pattern in words: its onah and what repeats, such as "Day onah · every 28 days". */
@Composable
fun kavuaText(pattern: KavuaPattern): String {
    val step = if (pattern.step > 0) "+${pattern.step}" else "${pattern.step}"
    val inTurn = pattern.kind == KavuaKind.EQUAL_ONAHS
    val what =
        when (pattern.kind) {
            KavuaKind.HAFLAGAH, KavuaKind.EQUAL_ONAHS -> {
                stringResource(
                    if (pattern.inOnahs || inTurn) Res.string.kavua_haflagah_onahs else Res.string.kavua_haflagah,
                    pattern.value.toString(),
                )
            }

            KavuaKind.YOM_HACHODESH -> {
                stringResource(Res.string.kavua_hachodesh, pattern.value.toString())
            }

            KavuaKind.ROSH_CHODESH -> {
                stringResource(Res.string.kavua_rosh_chodesh)
            }

            KavuaKind.DAY_OF_WEEK -> {
                stringResource(Res.string.kavua_weekday, pattern.value.toString())
            }

            KavuaKind.SIRUG -> {
                stringResource(Res.string.kavua_sirug, pattern.value.toString())
            }

            KavuaKind.DILUG_HAFLAGAH -> {
                stringResource(
                    if (pattern.inOnahs) Res.string.kavua_dilug_haflagah_onahs else Res.string.kavua_dilug_haflagah,
                    pattern.value.toString(),
                    step,
                )
            }

            KavuaKind.DILUG_YOM_HACHODESH -> {
                stringResource(Res.string.kavua_dilug_hachodesh, pattern.value.toString(), step)
            }
        }
    val onah = if (inTurn) stringResource(Res.string.kavua_day_and_night) else onahName(pattern.onah)
    return stringResource(Res.string.kavua_line, onah, what)
}

@Composable
fun onahName(onah: Onah): String =
    stringResource(if (onah == Onah.NIGHT) Res.string.status_night_onah else Res.string.status_day_onah)

/** An onah's name on the day card and in Today's Why. */
@Composable
fun onahName(onah: OnahDetail): String {
    val name = onahName(onah.onah)
    if (!onah.bedikahAlone) return name
    return stringResource(Res.string.kavua_line, name, stringResource(Res.string.onah_bedikah_alone))
}

/** How much a vest kavua that is not one in full asks for, on a line of its own; null for one in full. */
@Composable
fun askedOnly(pattern: KavuaPattern): String? =
    when {
        pattern.bedikahAlone -> stringResource(Res.string.onah_bedikah_alone).replaceFirstChar { it.titlecase() }
        pattern.lechumra -> stringResource(Res.string.option_lechumra)
        else -> null
    }

/** An onah's times and reasons for Today's Why, which names no city either. */
@Composable
fun onahText(
    onah: OnahDetail,
    tz: TimeZone,
): String = listOf(onahTimes(onah, tz), onahReasons(onah)).filter { it.isNotEmpty() }.joinToString("\n")

/** An onah's start and end on the day card, with its city. */
@Composable
fun onahTimes(
    onah: OnahDetail,
    place: Place,
): String = textInPlace(onahTimes(onah, place.timeZone), place, current = place)

@Composable
private fun onahTimes(
    onah: OnahDetail,
    tz: TimeZone,
): String = stringResource(Res.string.status_onah_times, onahTime(onah.start, onah, tz), onahTime(onah.end, onah, tz))

/** Every reason for an onah, one to a line. */
@Composable
fun onahReasons(onah: OnahDetail): String = onah.why.map { whyText(it) }.joinToString("\n")

/**
 * One end of an onah. A night onah crosses midnight, so both ends carry their weekday ("Thu 4:29 PM to
 * Fri 7:16 AM"); otherwise last night's onah and tonight's would read the same on the day card.
 */
@Composable
private fun onahTime(
    at: Instant,
    onah: OnahDetail,
    tz: TimeZone,
): String {
    val crossesMidnight = onah.start.toLocalDateTime(tz).date != onah.end.toLocalDateTime(tz).date
    if (!crossesMidnight) return timeText(at, tz)
    return weekdayTimeText(at, tz)
}

@Composable
private fun date(d: LocalDate?): String = d?.let { shortDateText(it) } ?: stringResource(Res.string.why_earlier_entry)

@Composable
private fun whyText(line: WhyLine): String =
    when (line) {
        is WhyLine.OnahBeinonis -> {
            stringResource(Res.string.why_onah_beinonis, line.day.toString(), date(line.from))
        }

        is WhyLine.Haflagah -> {
            stringResource(
                if (line.inOnahs) Res.string.why_haflagah_onahs else Res.string.why_haflagah,
                line.interval.toString(),
                date(line.from),
            )
        }

        is WhyLine.YomHachodesh -> {
            stringResource(
                when {
                    line.carried -> Res.string.why_yom_hachodesh_carried
                    line.moved -> Res.string.why_yom_hachodesh_moved
                    else -> Res.string.why_yom_hachodesh
                },
                date(line.from),
            )
        }

        is WhyLine.OfKavua -> {
            val text = kavuaWhy(line)
            askedOnly(line.pattern)?.let { stringResource(Res.string.kavua_line, text, it) } ?: text
        }

        is WhyLine.OrZarua -> {
            stringResource(Res.string.why_or_zarua, whyText(line.of))
        }

        is WhyLine.BedikahOnah -> {
            stringResource(Res.string.why_bedikah_onah, whyText(line.of))
        }
    }

/** The why of a vest kavua's own onah, before what [askedOnly] adds. */
@Composable
private fun kavuaWhy(line: WhyLine.OfKavua): String {
    val p = line.pattern
    return when (line) {
        is WhyLine.Kavua -> {
            stringResource(Res.string.why_kavua, kavuaText(p))
        }

        is WhyLine.KavuaInterval -> {
            val text =
                when {
                    p.fromFindings && p.inOnahs -> Res.string.why_kavua_interval_onahs_findings
                    p.fromFindings -> Res.string.why_kavua_interval_findings
                    p.inOnahs -> Res.string.why_kavua_interval_onahs
                    else -> Res.string.why_kavua_interval
                }
            stringResource(text, "${line.interval}", "${p.sightingIds.size}")
        }

        is WhyLine.KavuaDate -> {
            val text = if (p.fromFindings) Res.string.why_kavua_date_findings else Res.string.why_kavua_date
            stringResource(text, "${p.value}", "${p.sightingIds.size}")
        }
    }
}

/** Each caution's line on Today: `status_caution_<name>`. */
internal val Caution.text: StringResource get() = textNamed("status_caution_${name.lowercase()}")

/** Each rule's short name on Today: `reason_<name>`. */
internal val OnahReason.text: StringResource get() = textNamed("reason_${name.lowercase()}")

/** What people call the day, for Today's date line. */
@Composable
fun dayNameText(name: DayName): String =
    when (name) {
        is DayName.Weekday -> weekdayText(name.day)
        DayName.Shabbos -> stringResource(ZmanimRes.string.shabbos)
        DayName.YomTov -> stringResource(Res.string.yomtov)
        DayName.MotzeiShabbos -> stringResource(DesignRes.string.motzei_shabbos)
        DayName.MotzeiYomTov -> stringResource(Res.string.motzei_yom_tov)
    }

/** What she calls a mikvah's [night] by [nights], Tonight or Last night; null for any other. */
@Composable
fun nightName(
    night: LocalDate,
    nights: MikvahNights,
): String? =
    when (night) {
        nights.tonight -> stringResource(DesignRes.string.tonight)
        nights.lastNight -> stringResource(Res.string.entry_last_night)
        else -> null
    }

/** An onah of a [day] already in words: "Wednesday night", "Sun, Nov 29 daytime". */
@Composable
fun onahWhen(
    day: String,
    onah: Onah,
): String = stringResource(if (onah == Onah.NIGHT) DesignRes.string.night_of else Res.string.onah_when_day, day)

/** An onah of [date] as people call it: "Wednesday night", and the night after Shabbos "Motzei Shabbos". */
@Composable
fun onahOf(
    date: LocalDate,
    onah: Onah,
): String = if (onah == Onah.NIGHT) nightText(date) else onahWhen(weekdayText(date.dayOfWeek), onah)

/**
 * A day the entry screen asks about, or by [nights] a mikvah's night: its name, and the date to stand under it, whose
 * weekday is left out where the name has it. "Today" is only the day an entry [madeNow] is of.
 */
@Composable
fun askedDayLines(
    date: LocalDate,
    nights: MikvahNights?,
    madeNow: LocalDate,
): Pair<String, String> {
    val near =
        when {
            nights != null -> nightName(date, nights)
            date == madeNow -> stringResource(Res.string.entry_today)
            else -> null
        }
    if (near != null) return near to shortDateText(date)
    val name = if (nights == null) weekdayText(date.dayOfWeek) else onahOf(date, Onah.NIGHT)
    return name to dayMonthText(date)
}

/** A mikvah's [night] by its [nightName] with its date; null for a night with no name. */
@Composable
fun nightText(
    night: LocalDate,
    nights: MikvahNights,
): String? = nightName(night, nights)?.let { stringResource(DesignRes.string.two_parts, it, shortDateText(night)) }
