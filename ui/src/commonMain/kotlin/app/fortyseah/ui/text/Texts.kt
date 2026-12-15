package app.fortyseah.ui.text

import androidx.compose.runtime.Composable
import app.fortyseah.data.BedikahSlot
import app.fortyseah.data.ShailahKind
import app.fortyseah.engine.rules.EntryType
import app.fortyseah.engine.rules.KavuaKind
import app.fortyseah.engine.rules.KavuaPattern
import app.fortyseah.engine.rules.ShailahOutcome
import app.fortyseah.engine.time.Onah
import app.fortyseah.ui.model.OnahReason
import app.fortyseah.ui.model.SUNSET_SLOT
import app.fortyseah.ui.model.StatusLine
import app.fortyseah.ui.res.Res
import app.fortyseah.ui.res.answer_ask_rav
import app.fortyseah.ui.res.answer_niddah
import app.fortyseah.ui.res.answer_ok
import app.fortyseah.ui.res.kavua_dilug_hachodesh
import app.fortyseah.ui.res.kavua_dilug_haflagah
import app.fortyseah.ui.res.kavua_dilug_haflagah_onahs
import app.fortyseah.ui.res.kavua_hachodesh
import app.fortyseah.ui.res.kavua_haflagah
import app.fortyseah.ui.res.kavua_haflagah_onahs
import app.fortyseah.ui.res.kavua_line
import app.fortyseah.ui.res.kavua_sirug
import app.fortyseah.ui.res.kavua_weekday
import app.fortyseah.ui.res.onah_when_day
import app.fortyseah.ui.res.onah_when_night
import app.fortyseah.ui.res.reason_bedikah_onah
import app.fortyseah.ui.res.reason_haflagah
import app.fortyseah.ui.res.reason_onah_beinonis
import app.fortyseah.ui.res.reason_or_zarua
import app.fortyseah.ui.res.reason_veses_kavua
import app.fortyseah.ui.res.reason_yom_hachodesh
import app.fortyseah.ui.res.shailah_kind_bedikah
import app.fortyseah.ui.res.shailah_kind_other
import app.fortyseah.ui.res.shailah_kind_stain
import app.fortyseah.ui.res.shailah_pending
import app.fortyseah.ui.res.slot_after_onah
import app.fortyseah.ui.res.slot_afternoon
import app.fortyseah.ui.res.slot_morning
import app.fortyseah.ui.res.status_after_nightfall
import app.fortyseah.ui.res.status_bedikah_missing
import app.fortyseah.ui.res.status_bedikah_needed
import app.fortyseah.ui.res.status_before_mikvah
import app.fortyseah.ui.res.status_day_of_seven
import app.fortyseah.ui.res.status_day_onah
import app.fortyseah.ui.res.status_earliest_hefsek
import app.fortyseah.ui.res.status_hefsek_by
import app.fortyseah.ui.res.status_hefsek_today
import app.fortyseah.ui.res.status_kavua_suggested
import app.fortyseah.ui.res.status_mikvah_night
import app.fortyseah.ui.res.status_mikvah_tonight
import app.fortyseah.ui.res.status_next_onah
import app.fortyseah.ui.res.status_next_onah_today
import app.fortyseah.ui.res.status_next_onah_tonight
import app.fortyseah.ui.res.status_night_onah
import app.fortyseah.ui.res.status_onah_times
import app.fortyseah.ui.res.status_onah_times_reason
import app.fortyseah.ui.res.status_predictions_paused
import app.fortyseah.ui.res.status_prepare_after_shabbos
import app.fortyseah.ui.res.status_prepare_after_yomtov
import app.fortyseah.ui.res.status_prepare_shabbos
import app.fortyseah.ui.res.status_prepare_yomtov
import app.fortyseah.ui.res.status_separated_day
import app.fortyseah.ui.res.status_seven_days_begin
import app.fortyseah.ui.res.status_shailah_pending
import app.fortyseah.ui.res.type_bedikah
import app.fortyseah.ui.res.type_birth
import app.fortyseah.ui.res.type_hefsek
import app.fortyseah.ui.res.type_mikvah
import app.fortyseah.ui.res.type_miscarriage
import app.fortyseah.ui.res.type_pregnancy
import app.fortyseah.ui.res.type_shailah
import app.fortyseah.ui.res.type_sighting
import app.fortyseah.ui.res.type_stopped_nursing
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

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
    }

/** What a shailah is about: "Stain". */
@Composable
fun kindName(kind: ShailahKind): String =
    stringResource(
        when (kind) {
            ShailahKind.STAIN -> Res.string.shailah_kind_stain
            ShailahKind.BEDIKAH -> Res.string.shailah_kind_bedikah
            ShailahKind.OTHER -> Res.string.shailah_kind_other
        },
    )

/** A bedikah's name: "Morning", "Afternoon" or "After onah". */
@Composable
fun slotName(slot: BedikahSlot): String =
    when {
        slot !is BedikahSlot.OfDay -> stringResource(Res.string.slot_after_onah)
        slot.number == SUNSET_SLOT -> stringResource(Res.string.slot_afternoon)
        else -> stringResource(Res.string.slot_morning)
    }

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

/** A shailah's state in a line about it: "pending", "OK" or "Niddah". */
@Composable
fun answerState(outcome: ShailahOutcome): String =
    if (outcome == ShailahOutcome.PENDING) stringResource(Res.string.shailah_pending) else answerName(outcome)

@Composable
private fun reasonText(reason: OnahReason): String =
    stringResource(
        when (reason) {
            OnahReason.ONAH_BEINONIS -> Res.string.reason_onah_beinonis
            OnahReason.HAFLAGAH -> Res.string.reason_haflagah
            OnahReason.YOM_HACHODESH -> Res.string.reason_yom_hachodesh
            OnahReason.VESES_KAVUA -> Res.string.reason_veses_kavua
            OnahReason.OR_ZARUA -> Res.string.reason_or_zarua
            OnahReason.BEDIKAH_ONAH -> Res.string.reason_bedikah_onah
        },
    )

/** One status line in the user's language. */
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
            stringResource(Res.string.status_mikvah_night, shortDateText(line.night, tz))
        }

        StatusLine.MikvahTonight -> {
            stringResource(Res.string.status_mikvah_tonight)
        }

        is StatusLine.AfterNightfall -> {
            stringResource(Res.string.status_after_nightfall, timeText(line.at, tz))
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
            if (line.reason == null) {
                stringResource(Res.string.status_onah_times, start, end)
            } else {
                stringResource(Res.string.status_onah_times_reason, start, end, reasonText(line.reason))
            }
        }

        is StatusLine.NextOnahToday -> {
            stringResource(
                if (line.onah == Onah.NIGHT) Res.string.status_next_onah_tonight else Res.string.status_next_onah_today,
                timeText(line.start, tz),
            )
        }

        is StatusLine.NextOnah -> {
            val weekday = weekdayText(line.date.dayOfWeek)
            val whenText =
                stringResource(
                    if (line.onah == Onah.NIGHT) Res.string.onah_when_night else Res.string.onah_when_day,
                    weekday,
                )
            stringResource(Res.string.status_next_onah, whenText)
        }

        StatusLine.ShailahPending -> {
            stringResource(Res.string.status_shailah_pending)
        }

        StatusLine.PredictionsPaused -> {
            stringResource(Res.string.status_predictions_paused)
        }

        StatusLine.BedikahNeeded -> {
            stringResource(Res.string.status_bedikah_needed)
        }

        StatusLine.KavuaSuggested -> {
            stringResource(Res.string.status_kavua_suggested)
        }

        is StatusLine.PrepareMikvah -> {
            val p = line.preparation
            stringResource(
                when {
                    p.after && p.yomTov -> Res.string.status_prepare_after_yomtov
                    p.after -> Res.string.status_prepare_after_shabbos
                    p.yomTov -> Res.string.status_prepare_yomtov
                    else -> Res.string.status_prepare_shabbos
                },
            )
        }

        is StatusLine.BedikahMissing -> {
            stringResource(Res.string.status_bedikah_missing, line.day)
        }

        is StatusLine.Cautioned -> {
            stringResource(line.caution.text)
        }
    }

/** A kavua pattern in words: its onah and what repeats, such as "Day onah · every 28 days". */
@Composable
fun kavuaText(pattern: KavuaPattern): String {
    val step = if (pattern.step > 0) "+${pattern.step}" else "${pattern.step}"
    val what =
        when (pattern.kind) {
            KavuaKind.HAFLAGAH -> {
                stringResource(
                    if (pattern.inOnahs) Res.string.kavua_haflagah_onahs else Res.string.kavua_haflagah,
                    pattern.value.toString(),
                )
            }

            KavuaKind.YOM_HACHODESH -> {
                stringResource(Res.string.kavua_hachodesh, pattern.value.toString())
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
    return stringResource(Res.string.kavua_line, onahName(pattern.onah), what)
}

@Composable
fun onahName(onah: Onah): String =
    stringResource(if (onah == Onah.NIGHT) Res.string.status_night_onah else Res.string.status_day_onah)
